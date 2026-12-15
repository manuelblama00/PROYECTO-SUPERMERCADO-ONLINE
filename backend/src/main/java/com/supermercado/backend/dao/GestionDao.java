package com.supermercado.backend.dao;

import com.supermercado.backend.dto.*;
import com.supermercado.backend.model.Producto;
import com.supermercado.backend.exception.GestionException;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.ObjectMapper;
import javax.sql.DataSource;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;

/** JDBC: todas las mutaciones y su auditoría se confirman con la misma conexión. */
@Repository
public class GestionDao {
    private final DataSource fuente;
    private final ObjectMapper json;
    public GestionDao(DataSource fuente, ObjectMapper json) { this.fuente = fuente; this.json = json; }
    @FunctionalInterface
    private interface Trabajo<T> { T ejecutar(Connection c) throws SQLException; }
    private <T> T transaccion(Trabajo<T> trabajo) throws SQLException {
        try (var c = fuente.getConnection()) {
            c.setAutoCommit(false);
            try {
                T resultado = trabajo.ejecutar(c); c.commit(); return resultado;
            } catch (SQLException | RuntimeException ex) {
                try { c.rollback(); } catch (SQLException fallo) { ex.addSuppressed(fallo); }
                throw ex;
            }
        }
    }
    public Producto producto(long id) throws SQLException {
        try (var c = fuente.getConnection()) { return producto(c, id, false); }
    }
    Producto producto(Connection c, long id, boolean bloquear) throws SQLException {
        try (var q = c.prepareStatement("SELECT * FROM producto WHERE id=?" + (bloquear ? " FOR UPDATE" : ""))) {
            q.setLong(1,id);
            try (var r = q.executeQuery()) {
                if (!r.next()) throw new GestionException(404,"El producto no existe. Actualiza el catálogo.");
                return new Producto(r.getLong("id"),r.getString("nombre"),r.getString("marca"),r.getBigDecimal("contenido"),
                        r.getString("unidad_medida"),r.getInt("unidades_pack"),r.getString("ean"),r.getString("imagen_url"),r.getLong("version"),r.getString("categoria"));
            }
        }
    }
    public Producto guardarProducto(Long id, ProductoGestionRequest d, String usuario) throws SQLException {
        return transaccion(c -> guardarProducto(c,id,d,usuario));
    }
    Producto guardarProducto(Connection c, Long id, ProductoGestionRequest d, String usuario) throws SQLException {
        Producto anterior = id == null ? null : producto(c,id,true);
        if (anterior != null) {
            version(anterior.version(),d.version());
            boolean formato = anterior.contenido().compareTo(d.contenido()) != 0
                    || !anterior.unidadMedida().equals(d.unidadMedida()) || anterior.unidadesPack() != d.unidadesPack();
            if (formato && tienePrecios(c,id)) throw new GestionException(409,"El producto tiene precios. Crea otro producto para cambiar su formato.");
        }
        String sql = id == null
            ? "INSERT INTO producto (nombre,marca,contenido,unidad_medida,unidades_pack,ean,imagen_url,categoria) VALUES (?,?,?,?,?,?,?,?)"
            : "UPDATE producto SET nombre=?,marca=?,contenido=?,unidad_medida=?,unidades_pack=?,ean=?,imagen_url=?,categoria=?,version=version+1 WHERE id=?";
        long identificador = id == null ? 0 : id;
        try (var q = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            q.setString(1,d.nombre()); q.setString(2,d.marca()); q.setBigDecimal(3,d.contenido());
            q.setString(4,d.unidadMedida()); q.setLong(5,d.unidadesPack()); q.setString(6,d.ean()); q.setString(7,d.imagenUrl());
            // Los clientes anteriores omiten la categoría. Solo una selección vacía la retira.
            String categoria = d.categoria();
            if (categoria == null && anterior != null) categoria = anterior.categoria();
            if (categoria != null && categoria.isBlank()) categoria = null;
            if (categoria != null) {
                try (var validar = c.prepareStatement("SELECT nombre FROM categoria WHERE nombre=?")) {
                    validar.setString(1, categoria);
                    try (var filas = validar.executeQuery()) {
                        if (!filas.next() || !categoria.equals(filas.getString(1)))
                            throw new GestionException(400, "Selecciona una categoría válida.");
                    }
                }
            }
            q.setString(8, categoria);
            if (id != null) q.setLong(9,id);
            q.executeUpdate();
            if (id == null) try (var r = q.getGeneratedKeys()) {
                if (!r.next()) throw new SQLException("Falta identificador de producto");
                identificador = r.getLong(1);
            }
        }
        var posterior = producto(c,identificador,false);
        auditar(c,"producto",identificador,id == null ? "CREAR" : "EDITAR",usuario,anterior,posterior);
        return posterior;
    }
    public void eliminarProducto(long id, long version, String usuario) throws SQLException {
        transaccion(c -> {
            var anterior = producto(c,id,true); version(anterior.version(),version);
            if (tienePrecios(c,id)) throw new GestionException(409,"El producto tiene observaciones de precio y no puede eliminarse.");
            try (var q = c.prepareStatement("DELETE FROM producto WHERE id=?")) { q.setLong(1,id); q.executeUpdate(); }
            auditar(c,"producto",id,"ELIMINAR",usuario,anterior,null); return null;
        });
    }
    private boolean tienePrecios(Connection c, long id) throws SQLException {
        try (var q = c.prepareStatement("SELECT 1 FROM precio_producto WHERE producto_id=? LIMIT 1")) {
            q.setLong(1,id); try (var r = q.executeQuery()) { return r.next(); }
        }
    }
    public List<Map<String,Object>> tiendas() throws SQLException {
        try (var c = fuente.getConnection(); var q = c.prepareStatement("SELECT id,nombre FROM tienda ORDER BY nombre"); var r = q.executeQuery()) {
            var lista = new ArrayList<Map<String,Object>>();
            while (r.next()) lista.add(Map.of("id",r.getLong(1),"nombre",r.getString(2)));
            return lista;
        }
    }
    public List<PrecioGestionResponse> precios(long productoId) throws SQLException {
        try (var c = fuente.getConnection()) {
            producto(c,productoId,false);
            try (var q = c.prepareStatement("SELECT pp.*,t.nombre AS supermercado FROM precio_producto pp JOIN tienda t ON t.id=pp.tienda_id WHERE producto_id=? ORDER BY fecha_consulta DESC,t.nombre,pp.id")) {
                q.setLong(1,productoId); try (var r = q.executeQuery()) {
                    var lista = new ArrayList<PrecioGestionResponse>(); while (r.next()) lista.add(leerPrecio(r)); return lista;
                }
            }
        }
    }
    private PrecioGestionResponse precio(Connection c, long id, boolean bloquear) throws SQLException {
        try (var q = c.prepareStatement("SELECT pp.*,t.nombre AS supermercado FROM precio_producto pp JOIN tienda t ON t.id=pp.tienda_id WHERE pp.id=?" + (bloquear ? " FOR UPDATE" : ""))) {
            q.setLong(1,id); try (var r = q.executeQuery()) {
                if (!r.next()) throw new GestionException(404,"La observación de precio no existe."); return leerPrecio(r);
            }
        }
    }
    private PrecioGestionResponse leerPrecio(ResultSet r) throws SQLException {
        return new PrecioGestionResponse(r.getLong("id"),r.getLong("producto_id"),r.getLong("tienda_id"),r.getString("supermercado"),
            r.getBigDecimal("precio"),r.getObject("fecha_consulta",LocalDate.class),r.getString("codigo_postal"),r.getString("fuente_url"),r.getInt("multiplo_compra"),r.getLong("version"));
    }
    public PrecioGestionResponse guardarPrecio(Long id, Long productoId, PrecioGestionRequest d, String usuario) throws SQLException {
        return transaccion(c -> guardarPrecio(c,id,productoId,d,usuario));
    }
    PrecioGestionResponse guardarPrecio(Connection c, Long id, Long productoId, PrecioGestionRequest d, String usuario) throws SQLException {
        // Orden de bloqueo común: primero producto, después observación. Evita carreras con formato y borrado.
        var previo = id == null ? null : precio(c,id,false);
        long pid = previo == null ? productoId : previo.productoId();
        producto(c,pid,true);
        var anterior = id == null ? null : precio(c,id,true);
        if (anterior != null) {
            version(anterior.version(),d.version());
            if (anterior.tiendaId() != d.tiendaId() || !anterior.fechaConsulta().equals(d.fechaConsulta())) {
                throw new GestionException(409,"Tienda y fecha identifican la observación. Crea otra para cambiarlas.");
            }
        }
        // El bloqueo del producto serializa altas de una misma referencia.
        if (id == null) {
            try (var comprobar = c.prepareStatement("SELECT id FROM precio_producto WHERE producto_id=? AND tienda_id=? AND fecha_consulta=? FOR UPDATE")) {
                comprobar.setLong(1, pid);
                comprobar.setLong(2, d.tiendaId());
                comprobar.setObject(3, d.fechaConsulta());
                try (var filas = comprobar.executeQuery()) {
                    if (filas.next()) throw new GestionException(409, "Ya existe ese precio para la tienda y fecha. Edita el precio guardado.");
                }
            }
        }
        try (var q = c.prepareStatement("SELECT id FROM tienda WHERE id=?")) {
            q.setLong(1,d.tiendaId()); try (var r = q.executeQuery()) {
                if (!r.next()) throw new GestionException(404,"La tienda no existe.");
            }
        }
        String sql = id == null
            ? "INSERT INTO precio_producto (precio,fuente_url,multiplo_compra,producto_id,tienda_id,fecha_consulta,codigo_postal) VALUES (?,?,?,?,?,?,?)"
            : "UPDATE precio_producto SET precio=?,fuente_url=?,multiplo_compra=?,version=version+1 WHERE id=?";
        long identificador = id == null ? 0 : id;
        try (var q = c.prepareStatement(sql,Statement.RETURN_GENERATED_KEYS)) {
            q.setBigDecimal(1,d.precio()); q.setString(2,d.fuenteUrl()); q.setLong(3,d.multiploCompra());
            if (id == null) {
                q.setLong(4,pid); q.setLong(5,d.tiendaId()); q.setObject(6,d.fechaConsulta()); q.setString(7,""); // Columna histórica NOT NULL, sin zona en altas nuevas.
            } else q.setLong(4,id);
            q.executeUpdate();
            if (id == null) try (var r = q.getGeneratedKeys()) {
                if (!r.next()) throw new SQLException("Falta identificador de precio"); identificador = r.getLong(1);
            }
        }
        var posterior = precio(c,identificador,false);
        auditar(c,"precio",identificador,id == null ? "CREAR" : "EDITAR",usuario,anterior,posterior);
        return posterior;
    }
    public void eliminarPrecio(long id, long version, String usuario) throws SQLException {
        transaccion(c -> {
            var previo = precio(c,id,false); producto(c,previo.productoId(),true);
            var anterior = precio(c,id,true); version(anterior.version(),version);
            try (var q = c.prepareStatement("DELETE FROM precio_producto WHERE id=?")) { q.setLong(1,id); q.executeUpdate(); }
            auditar(c,"precio",id,"ELIMINAR",usuario,anterior,null); return null;
        });
    }
    private void version(long actual, Long enviada) {
        if (enviada == null || enviada < 0) throw new GestionException(400,"La versión es obligatoria y debe ser un entero no negativo.");
        if (enviada != actual) throw new GestionException(409,"Otro compañero ha cambiado este registro. Actualízalo antes de guardar.");
    }
    void auditar(Connection c,String entidad,long id,String accion,String usuario,Object antes,Object despues) throws SQLException {
        try (var q = c.prepareStatement("INSERT INTO cambio_catalogo (entidad,entidad_id,accion,usuario,anterior,posterior) VALUES (?,?,?,?,?,?)")) {
            q.setString(1,entidad); q.setLong(2,id); q.setString(3,accion); q.setString(4,usuario);
            q.setString(5,antes == null ? null : json.writeValueAsString(antes));
            q.setString(6,despues == null ? null : json.writeValueAsString(despues)); q.executeUpdate();
        }
    }
    public Map<String,Object> cambios(int pagina,int tamano) throws SQLException {
        if (pagina < 0 || pagina > 1000000 || tamano < 1 || tamano > 100) throw new GestionException(400,"Página o tamaño fuera de límite (1 a 100 registros).");
        try (var c = fuente.getConnection(); var q = c.prepareStatement("SELECT * FROM cambio_catalogo ORDER BY id DESC LIMIT ? OFFSET ?")) {
            q.setInt(1,tamano+1); q.setLong(2,(long)pagina*tamano);
            try (var r = q.executeQuery()) {
                var lista = new ArrayList<Map<String,Object>>();
                while (r.next()) {
                    var item = new LinkedHashMap<String,Object>();
                    item.put("id",r.getLong("id")); item.put("entidad",r.getString("entidad")); item.put("entidadId",r.getLong("entidad_id"));
                    item.put("accion",r.getString("accion")); item.put("usuario",r.getString("usuario"));
                    item.put("instante",r.getTimestamp("instante").toInstant().toString());
                    item.put("anterior",r.getString("anterior")); item.put("posterior",r.getString("posterior")); lista.add(item);
                }
                boolean mas = lista.size() > tamano;
                if (mas) lista.removeLast();
                return Map.of("elementos",lista,"pagina",pagina,"tamano",tamano,"hayMas",mas);
            }
        }
    }
}
