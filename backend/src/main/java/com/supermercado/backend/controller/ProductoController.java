package com.supermercado.backend.controller;

import com.supermercado.backend.model.Producto;
import com.supermercado.backend.dto.CrearProductoRequest;
import com.supermercado.backend.dto.PrecioProductoResponse;
import com.supermercado.backend.service.ProductoService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.sql.SQLException;
import java.util.List;

@RestController
@RequestMapping("/api/productos")
public class ProductoController {
    private final ProductoService productoService;

    public ProductoController(ProductoService productoService) {
        this.productoService = productoService;
    }

    @GetMapping
    public List<Producto> listar() throws SQLException {
        return productoService.listar();
    }

    @GetMapping("/{id}/precios")
    public ResponseEntity<List<PrecioProductoResponse>> listarPrecios(@PathVariable("id") long id)
            throws SQLException {
        return ResponseEntity.of(productoService.listarPrecios(id));
    }

    @PostMapping
    public ResponseEntity<Producto> crear(@Valid @RequestBody CrearProductoRequest datos) throws SQLException {
        return ResponseEntity.status(201).body(productoService.crear(datos));
    }
}
