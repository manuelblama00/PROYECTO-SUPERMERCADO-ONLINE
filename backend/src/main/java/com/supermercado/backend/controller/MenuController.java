package com.supermercado.backend.controller;

import com.supermercado.backend.dto.MenuRequest;
import com.supermercado.backend.service.MenuService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import java.sql.SQLException;

@RestController
public class MenuController {
    private final MenuService servicio;

    public MenuController(MenuService servicio) { this.servicio = servicio; }

    @PostMapping("/api/asistente/menu")
    public MenuService.Semana generar(@Valid @RequestBody MenuRequest datos) throws SQLException {
        return servicio.generar(datos);
    }
}
