package com.supermercado.backend.dao;

import com.supermercado.backend.dto.*;
import com.supermercado.backend.dto.CsvDatos.*;
import com.supermercado.backend.exception.CsvException;
import com.supermercado.backend.model.Producto;
import org.springframework.stereotype.Repository;
import javax.sql.DataSource;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;

/** Revisión sin escrituras y confirmación de un lote completo mediante JDBC. */
@Repository
public class ImportacionCsvDao {
    private final DataSource fuente;
    private final GestionDao gestion;
    public ImportacionCsvDao(DataSource fuente,GestionDao gestion) { this.fuente=fuente; this.gestion=gestion; }
    private static final class Grupo {
        final ProductoGestionRequest datos;
        Producto producto;
        Grupo(ProductoGestionRequest datos,Producto producto) { this.datos=datos; this.producto=producto; }
    }
    private record Alta(Fila fila,Grupo grupo,long tiendaId) {}
    private record ClaveObservacion(String producto,long tiendaId,LocalDate fecha) {}
    private record Plan(Map<String,Grupo> grupos,List<Alta> altas,Revision revision) {}

    public Revision revisar(Lote lote) throws SQLException {
        try (var c=fuente.getConnection()) {
            c.setTransactionIsolation(Connection.TRANSACTION_REPEATABLE_READ); c.setReadOnly(true); c.setAutoCommit(false);
            try {
                var previo=recibo(c,lote.sha256());
                var revision=previo == null ? planificar(c,lote,false).revision() : revisionAnterior(previo);
                c.commit(); return revision;
            } catch (SQLException | RuntimeException ex) { revertir(c,ex); throw ex; }
        }
    }
    public Recibo importar(Lote lote,String usuario) throws SQLException {
        try (var c=fuente.getConnection()) {
            String bloqueo="csv:"+ArchivoCsvDao.huella(c.getCatalog().getBytes(StandardCharsets.UTF_8)).substring(0,56);
            boolean adquirido=false;
            try {
                try (var q=c.prepareStatement("SELECT GET_LOCK(?,0)")) {
                    q.setString(1,bloqueo); try (var r=q.executeQuery()) {
                        if (!r.next() || r.getInt(1)!=1) throw new CsvException(409,"Hay otra importación en curso. Espera y vuelve a revisar el archivo.");
                        adquirido=true;
                    }
                }
                c.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED); c.setAutoCommit(false);
                var anterior=recibo(c,lote.sha256());
                if (anterior != null) { c.commit(); return anterior.repeticion(); }
                var plan=planificar(c,lote,true);
                if (!plan.revision().valido()) throw new CsvException(409,"El archivo tiene conflictos. No se ha guardado ninguna fila.",plan.revision().errores(),plan.revision().erroresTruncados());
                for (var grupo : plan.grupos().values()) {
                    if (grupo.producto == null) grupo.producto=gestion.guardarProducto(c,null,grupo.datos,usuario);
                }
                for (var alta : plan.altas()) {
                    var d=alta.fila().precio();
                    var precio=new PrecioGestionRequest(alta.tiendaId(),d.precio(),d.fechaConsulta(),d.codigoPostal(),d.fuenteUrl(),d.multiploCompra(),null);
                    gestion.guardarPrecio(c,null,alta.grupo().producto.id(),precio,usuario);
                }
                long id;
                try (var q=c.prepareStatement("INSERT INTO importacion_csv (sha256,usuario,filas,productos_creados,precios_creados,filas_sin_cambios) VALUES (?,?,?,?,?,?)",Statement.RETURN_GENERATED_KEYS)) {
                    q.setString(1,lote.sha256()); q.setString(2,usuario); q.setInt(3,lote.filas());
                    q.setInt(4,plan.revision().productosNuevos()); q.setInt(5,plan.revision().preciosNuevos()); q.setInt(6,plan.revision().filasSinCambios()); q.executeUpdate();
                    try (var r=q.getGeneratedKeys()) { if (!r.next()) throw new SQLException("Falta identificador de importación"); id=r.getLong(1); }
                }
                var resultado=recibo(c,lote.sha256());
                gestion.auditar(c,"importacion",id,"IMPORTAR",usuario,null,resultado);
                c.commit(); return resultado;
            } catch (SQLException ex) {
                revertir(c,ex);
                if (ex.getErrorCode()==1062 || ex.getErrorCode()==1213 || ex.getErrorCode()==1205 || ex.getErrorCode()==1452) {
                    throw new CsvException(409,"Los datos han cambiado durante la importación. No se ha guardado el lote. Revisa de nuevo el archivo.");
                }
                throw ex;
            } catch (RuntimeException ex) { revertir(c,ex); throw ex; }
            finally {
                if (adquirido) {
                    try (var q=c.prepareStatement("SELECT RELEASE_LOCK(?)")) { q.setString(1,bloqueo); q.execute(); }
                    catch (SQLException ex) { c.abort(Runnable::run); throw ex; }
                }
            }
        }
    }
    private void revertir(Connection c,Exception ex) {
        try { if (!c.getAutoCommit()) c.rollback(); } catch (SQLException fallo) { ex.addSuppressed(fallo); }
    }
    private Revision revisionAnterior(Recibo r) {
        return new Revision(true,r.sha256(),r.filas(),r.productosCreados(),r.preciosCreados(),r.filasSinCambios(),true,List.of(),List.of(),false);
    }
    private Recibo recibo(Connection c,String sha) throws SQLException {
        try (var q=c.prepareStatement("SELECT * FROM importacion_csv WHERE sha256=?")) {
            q.setString(1,sha); try (var r=q.executeQuery()) {
                if (!r.next()) return null;
                return new Recibo(r.getLong("id"),r.getString("sha256"),r.getInt("version_formato"),r.getString("usuario"),r.getTimestamp("instante").toInstant().toString(),
                    r.getInt("filas"),r.getInt("productos_creados"),r.getInt("precios_creados"),r.getInt("filas_sin_cambios"),false);
            }
        }
    }
    private Plan planificar(Connection c,Lote lote,boolean bloquear) throws SQLException {
        var grupos=new LinkedHashMap<String,Grupo>(); var altas=new ArrayList<Alta>();
        var errores=new Detalles(); var avisos=new Detalles(); var observaciones=new HashMap<ClaveObservacion,Integer>();
        var eanes=new HashMap<String,String>(); var filasEan=new HashMap<String,Integer>();
        var colaciones=colaciones(c);
        var categorias = new HashSet<String>();
        try (var q = c.prepareStatement("SELECT nombre FROM categoria"); var r = q.executeQuery()) {
            while (r.next()) categorias.add(r.getString(1));
        }
        int nuevos=0,omitidos=0;
        for (var fila : lote.validas()) {
            var d=fila.producto();
            if (d.categoria() != null && !d.categoria().isBlank() && !categorias.contains(d.categoria()))
                errores.agregar(fila.registro(),"categoria","La categoría no existe.");
            String clave=claveProducto(c,d,colaciones);
            var grupo=grupos.get(clave);
            if (grupo == null) {
                grupo=new Grupo(d,buscarProducto(c,d,bloquear)); grupos.put(clave,grupo);
                if (grupo.producto == null) nuevos++;
            } else if (grupo.producto == null && (!Objects.equals(d.ean(),grupo.datos.ean()) || !Objects.equals(d.imagenUrl(),grupo.datos.imagenUrl()) || !Objects.equals(d.categoria(),grupo.datos.categoria()))) {
                errores.agregar(fila.registro(),"producto","Las filas de un producto nuevo deben indicar el mismo EAN, imagen y categoría.");
            }
            if (d.ean()!=null) {
                String previa=eanEscribir(eanes,filasEan,d.ean(),clave,fila.registro());
                if (!previa.equals(clave)) errores.agregar(fila.registro(),"ean","El EAN ya aparece con otro producto en el registro "+filasEan.get(d.ean())+".");
                Long propietario=propietarioEan(c,d.ean());
                if (propietario != null && (grupo.producto == null || !propietario.equals(grupo.producto.id()))) {
                    errores.agregar(fila.registro(),"ean","El EAN corresponde a un producto con otra identidad. Corrige el archivo.");
                }
            }
            if (grupo.producto != null) {
                if (d.ean()!=null && grupo.producto.ean()!=null && !d.ean().equals(grupo.producto.ean())) errores.agregar(fila.registro(),"ean","El producto existente tiene otro EAN.");
                if (d.ean()!=null && grupo.producto.ean()==null) avisos.agregar(fila.registro(),"ean","Se conserva el EAN vacío del producto existente. Puedes completarlo en Gestión.");
                if (d.imagenUrl()!=null && !d.imagenUrl().equals(grupo.producto.imagenUrl())) avisos.agregar(fila.registro(),"imagen_url","Se conserva la imagen del producto existente.");
            }
            Long tienda=buscarTienda(c,fila.supermercado());
            if (tienda == null) { errores.agregar(fila.registro(),"supermercado","La tienda indicada no existe. Usa una tienda de Gestión."); continue; }
            var p=fila.precio();
            var identidad=new ClaveObservacion(clave,tienda,p.fechaConsulta());
            Integer duplicada=observaciones.putIfAbsent(identidad,fila.registro());
            if (duplicada != null) { errores.agregar(fila.registro(),"observacion","Observación repetida respecto al registro "+duplicada+"."); continue; }
            int coincidencia=grupo.producto == null ? 0 : observacion(c,grupo.producto.id(),tienda,p,bloquear);
            if (coincidencia==2) errores.agregar(fila.registro(),"precio","Ya existe esta observación con otro precio, fuente o múltiplo. Corrígela en Gestión.");
            else if (coincidencia==1) omitidos++;
            else altas.add(new Alta(fila,grupo,tienda));
        }
        var revision=new Revision(errores.total()==0,lote.sha256(),lote.filas(),nuevos,altas.size(),omitidos,false,avisos.lista(),errores.lista(),errores.truncados());
        return new Plan(grupos,altas,revision);
    }
    private String eanEscribir(Map<String,String> eanes,Map<String,Integer> filas,String ean,String clave,int registro) {
        String previa=eanes.putIfAbsent(ean,clave); filas.putIfAbsent(ean,registro); return previa==null ? clave : previa;
    }
    private String[] colaciones(Connection c) throws SQLException {
        var resultado=new String[2];
        try (var q=c.prepareStatement("SELECT COLUMN_NAME,COLLATION_NAME FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='producto' AND COLUMN_NAME IN ('nombre','marca')"); var r=q.executeQuery()) {
            while (r.next()) {
                String colacion=r.getString(2);
                if (colacion==null || !colacion.matches("[a-zA-Z0-9_]+")) throw new SQLException("Colación no válida");
                resultado[r.getString(1).equals("nombre") ? 0 : 1]=colacion;
            }
        }
        if (resultado[0]==null || resultado[1]==null) throw new SQLException("Falta la estructura de productos");
        return resultado;
    }
    private String claveProducto(Connection c,ProductoGestionRequest d,String[] colaciones) throws SQLException {
        // La equivalencia de mayúsculas/acentos la decide la misma colación que la clave UNIQUE.
        String sql="SELECT HEX(WEIGHT_STRING(CONVERT(? USING utf8mb4) COLLATE "+colaciones[0]+")),HEX(WEIGHT_STRING(CONVERT(? USING utf8mb4) COLLATE "+colaciones[1]+"))";
        try (var q=c.prepareStatement(sql)) {
            q.setString(1,d.nombre()); q.setString(2,d.marca()); try (var r=q.executeQuery()) {
                r.next(); return r.getString(1)+"|"+r.getString(2)+"|"+d.contenido().stripTrailingZeros().toPlainString()+"|"+d.unidadMedida()+"|"+d.unidadesPack();
            }
        }
    }
    private Producto buscarProducto(Connection c,ProductoGestionRequest d,boolean bloquear) throws SQLException {
        try (var q=c.prepareStatement("SELECT id FROM producto WHERE nombre=? AND marca=? AND contenido=? AND unidad_medida=? AND unidades_pack=?"+(bloquear ? " FOR UPDATE" : ""))) {
            q.setString(1,d.nombre()); q.setString(2,d.marca()); q.setBigDecimal(3,d.contenido()); q.setString(4,d.unidadMedida()); q.setLong(5,d.unidadesPack());
            try (var r=q.executeQuery()) { return r.next() ? gestion.producto(c,r.getLong(1),bloquear) : null; }
        }
    }
    private Long propietarioEan(Connection c,String ean) throws SQLException {
        try (var q=c.prepareStatement("SELECT id FROM producto WHERE ean=?")) {
            q.setString(1,ean); try (var r=q.executeQuery()) { return r.next() ? r.getLong(1) : null; }
        }
    }
    private Long buscarTienda(Connection c,String nombre) throws SQLException {
        try (var q=c.prepareStatement("SELECT id FROM tienda WHERE nombre=?")) {
            q.setString(1,nombre); try (var r=q.executeQuery()) { return r.next() ? r.getLong(1) : null; }
        }
    }
    /** 0: nueva; 1: idéntica; 2: conflicto. */
    private int observacion(Connection c,long producto,long tienda,PrecioGestionRequest p,boolean bloquear) throws SQLException {
        try (var q=c.prepareStatement("SELECT precio,fuente_url,multiplo_compra FROM precio_producto WHERE producto_id=? AND tienda_id=? AND fecha_consulta=?"+(bloquear ? " FOR UPDATE" : ""))) {
            q.setLong(1,producto); q.setLong(2,tienda); q.setObject(3,p.fechaConsulta());
            try (var r=q.executeQuery()) {
                if (!r.next()) return 0;
                return r.getBigDecimal(1).compareTo(p.precio())==0 && r.getString(2).equals(p.fuenteUrl()) && r.getLong(3)==p.multiploCompra() ? 1 : 2;
            }
        }
    }
}
