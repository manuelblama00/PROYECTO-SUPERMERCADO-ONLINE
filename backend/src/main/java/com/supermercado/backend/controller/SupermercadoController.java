package com.supermercado.backend.controller;

import com.supermercado.backend.dto.SupermercadosCercanosResponse;
import com.supermercado.backend.service.SupermercadoService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/supermercados")
public class SupermercadoController {
    private final SupermercadoService supermercadoService;

    public SupermercadoController(SupermercadoService supermercadoService) {
        this.supermercadoService = supermercadoService;
    }

    // Los dos parámetros son opcionales a nivel de Spring para que sea el servicio quien
    // valide y responda con un mensaje claro (400) en lugar de una respuesta vacía.
    @GetMapping("/cercanos")
    public SupermercadosCercanosResponse buscarCercanos(
            @RequestParam(name = "codigoPostal", required = false) String codigoPostal,
            @RequestParam(name = "radio", required = false) Integer radio) {
        return supermercadoService.buscarCercanos(codigoPostal, radio);
    }
}
