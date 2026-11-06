package com.supermercado.backend.service;

import com.supermercado.backend.dao.ProductoDao;
import com.supermercado.backend.dto.CrearProductoRequest;
import com.supermercado.backend.model.Producto;
import org.springframework.stereotype.Service;

import java.sql.SQLException;
import java.util.List;

@Service
public class ProductoService {
    private final ProductoDao productoDao;

    public ProductoService(ProductoDao productoDao) {
        this.productoDao = productoDao;
    }

    public List<Producto> listar() throws SQLException {
        return productoDao.listar();
    }

    public Producto crear(CrearProductoRequest datos) throws SQLException {
        var producto = new Producto(null, datos.nombre(), datos.marca(), datos.contenido(),
                datos.unidadMedida(), datos.unidadesPack(), datos.ean());
        return productoDao.crear(producto);
    }
}
