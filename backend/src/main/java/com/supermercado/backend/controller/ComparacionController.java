package com.supermercado.backend.controller;

import com.supermercado.backend.dto.ComparacionRequest;
import com.supermercado.backend.dto.ComparacionResponse;
import com.supermercado.backend.service.ComparacionService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.sql.SQLException;
import java.util.List;

@RestController
@RequestMapping("/api/comparaciones")
public class ComparacionController {
    private final ComparacionService servicio;

    public ComparacionController(ComparacionService servicio) {
        this.servicio = servicio;
    }

    @PostMapping
    public List<ComparacionResponse> comparar(@Valid @RequestBody ComparacionRequest cesta) throws SQLException {
        return servicio.comparar(cesta);
    }
}
