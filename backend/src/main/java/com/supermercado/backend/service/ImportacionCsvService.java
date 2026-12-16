package com.supermercado.backend.service;

import com.supermercado.backend.dao.ArchivoCsvDao;
import com.supermercado.backend.dao.ImportacionCsvDao;
import com.supermercado.backend.dto.CsvDatos.*;
import com.supermercado.backend.dto.*;
import com.supermercado.backend.exception.*;
import com.supermercado.backend.validation.ReglasCatalogo;
import jakarta.validation.Validator;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.*;

@Service
public class ImportacionCsvService {
    private final ArchivoCsvDao archivos;
    private final ImportacionCsvDao datos;
    private final Validator validador;
    public ImportacionCsvService(ArchivoCsvDao archivos,ImportacionCsvDao datos,Validator validador) {
        this.archivos=archivos; this.datos=datos; this.validador=validador;
    }
    // Exclusivo del arranque. Las cargas del administrador siguen exigiendo revisión y huella.
    public void importarInicial(String nombre, InputStream entrada) throws SQLException {
        var lote = validar(archivos.leer(nombre, entrada));
        if (lote.numeroErrores() > 0) {
            throw new IllegalStateException("Lote inicial inválido " + nombre + ", registro " + lote.errores().getFirst().registro());
        }
        datos.importar(lote, "sistema-inicial");
    }

    public byte[] plantilla() { return archivos.plantilla(); }
    public Revision revisar(MultipartFile archivo) throws SQLException {
        var lote=validar(leer(archivo));
        if (lote.numeroErrores()>0) return new Revision(false,lote.sha256(),lote.filas(),0,0,0,false,List.of(),lote.errores(),lote.numeroErrores()>50);
        return datos.revisar(lote);
    }
    public Recibo importar(MultipartFile archivo,String sha256,String usuario) throws SQLException {
        var leido=leer(archivo);
        if (sha256 == null || !sha256.matches("[a-f0-9]{64}") || !leido.sha256().equals(sha256)) throw new CsvException(400,"El archivo no coincide con la revisión. Revísalo de nuevo.");
        var lote=validar(leido);
        if (lote.numeroErrores()>0) throw new CsvException(400,"Corrige el archivo antes de importar. No se ha guardado ninguna fila.",lote.errores(),lote.numeroErrores()>50);
        return datos.importar(lote,usuario);
    }
    private Archivo leer(MultipartFile archivo) {
        if (archivo.getSize()>ArchivoCsvDao.MAX_BYTES) throw new CsvException(413,"El archivo supera el límite de 1 MiB.");
        try (var entrada=archivo.getInputStream()) { return archivos.leer(archivo.getOriginalFilename(),entrada); }
        catch (IOException ex) { throw new CsvException(400,"No se pudo leer el archivo seleccionado."); }
    }
    public Lote validar(Archivo archivo) {
        var errores=new Detalles(); var filas=new ArrayList<Fila>();
        for (var registro : archivo.registros()) {
            var c=registro.campos(); int numero=registro.numero(); int antes=errores.total();
            BigDecimal contenido=decimal(c.get("contenido"),numero,"contenido",errores);
            Long pack=entero(c.get("unidades_pack"),numero,"unidades_pack",errores);
            BigDecimal importe=decimal(c.get("precio"),numero,"precio",errores);
            Long multiplo=entero(c.get("multiplo_compra"),numero,"multiplo_compra",errores);
            LocalDate fecha=null;
            try {
                String texto=c.get("fecha_consulta");
                if (!texto.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")) throw new DateTimeParseException("Formato incorrecto",texto,0);
                fecha=LocalDate.parse(texto); ReglasCatalogo.validarFecha(fecha);
            } catch (DateTimeParseException | GestionException ex) { errores.agregar(numero,"fecha_consulta","Usa AAAA-MM-DD, desde el año 1000 hasta hoy en Europe/Madrid."); }
            var producto=new ProductoGestionRequest(c.get("nombre"),c.get("marca"),contenido,c.get("unidad_medida"),pack,c.get("ean"),c.get("imagen_url"),null,c.get("categoria"));
            for (var error : validador.validate(producto)) errores.agregar(numero,cabecera(error.getPropertyPath().toString()),error.getMessage());
            // La tienda se resolverá por nombre en MySQL; validar el resto con los mismos DTO del CRUD.
            var precio=new PrecioGestionRequest(null,importe,fecha,c.get("codigo_postal"),c.get("fuente_url"),multiplo,null);
            for (String campo : List.of("precio","fechaConsulta","codigoPostal","fuenteUrl","multiploCompra")) {
                for (var error : validador.validateProperty(precio,campo)) errores.agregar(numero,cabecera(campo),error.getMessage());
            }
            String tienda=c.get("supermercado");
            if (tienda.isBlank() || tienda.length()>100) errores.agregar(numero,"supermercado","Indica una tienda existente (hasta 100 caracteres).");
            if (errores.total()==antes) filas.add(new Fila(numero,producto,tienda,precio));
        }
        return new Lote(archivo.sha256(),archivo.registros().size(),List.copyOf(filas),errores.lista(),errores.total());
    }
    private BigDecimal decimal(String texto,int fila,String campo,Detalles errores) {
        try {
            if (texto.length()>32 || !texto.matches("[0-9]+(?:[.,][0-9]+)?")) throw new NumberFormatException();
            return new BigDecimal(texto.replace(',','.'));
        } catch (NumberFormatException ex) { errores.agregar(fila,campo,"Indica un número sin moneda ni separadores de miles."); return null; }
    }
    private Long entero(String texto,int fila,String campo,Detalles errores) {
        try {
            if (!texto.matches("[0-9]+")) throw new NumberFormatException();
            return Long.parseLong(texto);
        } catch (NumberFormatException ex) { errores.agregar(fila,campo,"Indica un número entero dentro de límite."); return null; }
    }
    private String cabecera(String campo) {
        return switch(campo) {
            case "unidadMedida" -> "unidad_medida"; case "unidadesPack" -> "unidades_pack";
            case "imagenUrl" -> "imagen_url"; case "fechaConsulta" -> "fecha_consulta";
            case "codigoPostal" -> "codigo_postal"; case "fuenteUrl" -> "fuente_url";
            case "multiploCompra" -> "multiplo_compra"; default -> campo;
        };
    }
}
