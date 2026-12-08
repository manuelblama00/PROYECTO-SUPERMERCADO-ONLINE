package com.supermercado.backend.controller;

import com.supermercado.backend.dto.AhorroRequest;
import com.supermercado.backend.dto.AhorroResponse;
import com.supermercado.backend.service.AsistenteAhorroService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import java.sql.SQLException;

@RestController
@RequestMapping("/api/asistente")
public class AsistenteAhorroController {
    private final AsistenteAhorroService servicio;
    public AsistenteAhorroController(AsistenteAhorroService servicio) { this.servicio = servicio; }
    @PostMapping("/ahorro")
    public AhorroResponse sugerir(@Valid @RequestBody AhorroRequest peticion) throws SQLException {
        return servicio.sugerir(peticion);
    }
}
