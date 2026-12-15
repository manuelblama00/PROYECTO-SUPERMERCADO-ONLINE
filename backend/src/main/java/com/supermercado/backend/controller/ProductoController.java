package com.supermercado.backend.controller;

import com.supermercado.backend.model.Producto;
import com.supermercado.backend.dto.PrecioCatalogo;
import com.supermercado.backend.dto.PrecioProductoResponse;
import com.supermercado.backend.service.ProductoService;
import org.springframework.http.ResponseEntity;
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

    @GetMapping("/precios-actuales")
    public List<PrecioCatalogo> preciosActuales() throws SQLException {
        return productoService.preciosActuales();
    }

    @GetMapping("/categorias")
    public List<String> categorias() throws SQLException {
        return productoService.categorias();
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

}
