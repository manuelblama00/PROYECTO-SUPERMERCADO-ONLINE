package com.supermercado.backend.controller;

import com.supermercado.backend.config.SeguridadConfig;
import org.springframework.security.core.Authentication;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/gestion")
public class SesionController {
    private final SeguridadConfig seguridad;
    public SesionController(SeguridadConfig seguridad) { this.seguridad = seguridad; }
    @GetMapping("/sesion")
    public Map<String, Object> sesion(Authentication auth) {
        boolean admin = auth != null && !(auth instanceof AnonymousAuthenticationToken)
                && auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        return Map.of("disponible", seguridad.disponible(), "autenticado", admin,
                "usuario", admin ? auth.getName() : "");
    }
    @GetMapping("/csrf")
    public Map<String, String> csrf(CsrfToken token) {
        return Map.of("token", token.getToken(), "headerName", token.getHeaderName());
    }
}
