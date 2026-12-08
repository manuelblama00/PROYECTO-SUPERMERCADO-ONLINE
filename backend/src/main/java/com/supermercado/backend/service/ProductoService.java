package com.supermercado.backend.service;

import com.supermercado.backend.dao.ProductoDao;
import com.supermercado.backend.dto.PrecioProductoResponse;
import com.supermercado.backend.model.Producto;
import org.springframework.stereotype.Service;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

@Service
public class ProductoService {
    private final ProductoDao productoDao;

    public ProductoService(ProductoDao productoDao) {
        this.productoDao = productoDao;
    }

    public List<Producto> listar() throws SQLException {
        return productoDao.listar();
    }

    public Optional<List<PrecioProductoResponse>> listarPrecios(long productoId) throws SQLException {
        return productoDao.listarPrecios(productoId);
    }

}
