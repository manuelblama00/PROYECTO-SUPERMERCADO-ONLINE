package com.supermercado.backend.controller;

import com.supermercado.backend.dao.ConexionDao;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.sql.SQLException;
import java.util.Map;

@RestController
@RequestMapping("/api/estado")
public class EstadoController {
    private final ConexionDao conexionDao;

    public EstadoController(ConexionDao conexionDao) {
        this.conexionDao = conexionDao;
    }

    @GetMapping("/bd")
    public ResponseEntity<Map<String, String>> comprobarBaseDeDatos() {
        try {
            if (conexionDao.comprobarConexion()) {
                return ResponseEntity.ok(Map.of("estado", "OK", "baseDeDatos", "conectada"));
            }
        } catch (SQLException excepcion) {
            // No devolver detalles de conexión ni credenciales al cliente.
        }
        return ResponseEntity.status(503)
                .body(Map.of("estado", "ERROR", "baseDeDatos", "no disponible"));
    }
}
