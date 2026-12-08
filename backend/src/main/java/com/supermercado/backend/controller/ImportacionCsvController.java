package com.supermercado.backend.controller;
import com.supermercado.backend.service.ImportacionCsvService;
import com.supermercado.backend.dto.CsvDatos.*;
import com.supermercado.backend.exception.CsvException;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.*;
import java.security.Principal;
import java.sql.SQLException;

@RestController
@RequestMapping("/api/gestion/importaciones/csv")
public class ImportacionCsvController {
    private final ImportacionCsvService servicio;
    public ImportacionCsvController(ImportacionCsvService servicio) { this.servicio=servicio; }
    @GetMapping("/plantilla")
    public ResponseEntity<byte[]> plantilla() {
        return ResponseEntity.ok().contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
            .header("Content-Disposition","attachment; filename=\"plantilla_productos_precios.csv\"").body(servicio.plantilla());
    }
    @PostMapping(value="/revisar",consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    public Revision revisar(MultipartHttpServletRequest peticion) throws SQLException { return servicio.revisar(archivo(peticion)); }
    @PostMapping(consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Recibo> importar(MultipartHttpServletRequest peticion,Principal usuario) throws SQLException {
        String[] huellas=peticion.getParameterValues("sha256");
        if (huellas==null || huellas.length!=1) throw new CsvException(400,"Envía una única huella del archivo revisado.");
        var resultado=servicio.importar(archivo(peticion),huellas[0],usuario.getName());
        return ResponseEntity.status(resultado.repetido() ? 200 : 201).body(resultado);
    }
    private MultipartFile archivo(MultipartHttpServletRequest peticion) {
        var archivos=peticion.getMultiFileMap();
        if (archivos.size()!=1 || !archivos.containsKey("archivo") || archivos.get("archivo").size()!=1) {
            throw new CsvException(400,"Selecciona un solo archivo CSV en el campo archivo.");
        }
        return archivos.get("archivo").getFirst();
    }
}
