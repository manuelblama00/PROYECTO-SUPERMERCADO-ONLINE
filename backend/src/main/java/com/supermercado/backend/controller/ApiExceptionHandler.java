package com.supermercado.backend.controller;

import com.supermercado.backend.exception.GeolocalizacionException;
import com.supermercado.backend.exception.ComparacionException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.http.converter.HttpMessageNotReadableException;

import java.sql.SQLException;
import java.util.Map;

@RestControllerAdvice
public class ApiExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(com.supermercado.backend.exception.GestionException.class)
    public ResponseEntity<Map<String,String>> gestionarGestion(com.supermercado.backend.exception.GestionException ex) {
        return ResponseEntity.status(ex.getEstado()).body(Map.of("mensaje",ex.getMessage()));
    }

    @ExceptionHandler(com.supermercado.backend.exception.CsvException.class)
    public ResponseEntity<Map<String,Object>> gestionarCsv(com.supermercado.backend.exception.CsvException ex) {
        return ResponseEntity.status(ex.getEstado()).body(Map.of("mensaje",ex.getMessage(),"errores",ex.getErrores(),"erroresTruncados",ex.isTruncados()));
    }
    @ExceptionHandler(org.springframework.web.multipart.MaxUploadSizeExceededException.class)
    public ResponseEntity<Map<String,String>> gestionarTamanoCsv() {
        return ResponseEntity.status(413).body(Map.of("mensaje","El archivo supera 1 MiB o la petición supera 2 MiB."));
    }
    @ExceptionHandler(org.springframework.web.multipart.MultipartException.class)
    public ResponseEntity<Map<String,String>> gestionarMultipartCsv() {
        return ResponseEntity.badRequest().body(Map.of("mensaje","No se pudo leer la carga. Selecciona de nuevo un archivo CSV válido."));
    }

    @ExceptionHandler(SQLException.class)
    public ResponseEntity<Map<String, String>> gestionarErrorSql(SQLException excepcion) {
        if (excepcion.getErrorCode() == 1062) {
            return ResponseEntity.status(409).body(Map.of("mensaje", "Ya existe un producto con esa identidad o EAN, o una observación con esa tienda, fecha y zona."));
        }
        if (excepcion.getErrorCode() == 1451 || excepcion.getErrorCode() == 1452) {
            return ResponseEntity.status(409).body(Map.of("mensaje", "El registro tiene relaciones que impiden esta operación. Actualiza los datos."));
        }
        log.error("Error de acceso a datos (SQLState: {}, código: {})",
                excepcion.getSQLState(), excepcion.getErrorCode());
        return ResponseEntity.status(503).body(Map.of(
                "mensaje", "No se pudo acceder a los datos. Inténtalo de nuevo más tarde."));
    }

    // Errores previstos de la búsqueda de supermercados: el estado y el mensaje ya vienen decididos.
    @ExceptionHandler(GeolocalizacionException.class)
    public ResponseEntity<Map<String, String>> gestionarGeolocalizacion(GeolocalizacionException excepcion) {
        return ResponseEntity.status(excepcion.getEstado()).body(Map.of("mensaje", excepcion.getMessage()));
    }

    @ExceptionHandler(ComparacionException.class)
    public ResponseEntity<Map<String, String>> gestionarComparacion(ComparacionException excepcion) {
        return ResponseEntity.status(excepcion.getEstado()).body(Map.of("mensaje", excepcion.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> gestionarValidacion(MethodArgumentNotValidException excepcion) {
        var errores = excepcion.getBindingResult().getFieldErrors().stream()
                .map(error -> Map.of("campo", error.getField(),
                        "mensaje", error.getDefaultMessage() == null ? "Valor incorrecto" : error.getDefaultMessage()))
                .toList();
        return ResponseEntity.badRequest().body(Map.of("mensaje", "Revisa los datos enviados.", "errores", errores));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, String>> gestionarJsonIncorrecto() {
        return ResponseEntity.badRequest().body(Map.of("mensaje", "El cuerpo JSON o los tipos de datos no son válidos."));
    }
}
