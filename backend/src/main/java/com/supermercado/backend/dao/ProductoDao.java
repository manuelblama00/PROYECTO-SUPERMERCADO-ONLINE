package com.supermercado.backend.dao;

import com.supermercado.backend.dto.PrecioProductoResponse;
import com.supermercado.backend.model.Producto;
import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class ProductoDao {
    private final DataSource dataSource;

    public ProductoDao(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public List<Producto> listar() throws SQLException {
        var productos = new ArrayList<Producto>();
        String sql = "SELECT id, nombre, marca, contenido, unidad_medida, unidades_pack, ean, imagen_url "
                + "FROM producto ORDER BY id";
        try (var conexion = dataSource.getConnection();
             var consulta = conexion.prepareStatement(sql);
             var resultado = consulta.executeQuery()) {
            while (resultado.next()) {
                productos.add(new Producto(
                        resultado.getLong("id"),
                        resultado.getString("nombre"),
                        resultado.getString("marca"),
                        resultado.getBigDecimal("contenido"),
                        resultado.getString("unidad_medida"),
                        resultado.getInt("unidades_pack"),
                        resultado.getString("ean"),
                        resultado.getString("imagen_url")));
            }
        }
        return productos;
    }

    public Optional<List<PrecioProductoResponse>> listarPrecios(long productoId) throws SQLException {
        String sql = """
                SELECT pp.id AS observacion_id, t.nombre AS supermercado, pp.precio, pp.fecha_consulta
                FROM producto p
                LEFT JOIN precio_producto pp ON pp.producto_id = p.id
                LEFT JOIN tienda t ON t.id = pp.tienda_id
                WHERE p.id = ?
                ORDER BY pp.precio, t.nombre, pp.fecha_consulta, pp.id
                """;
        try (var conexion = dataSource.getConnection();
             var consulta = conexion.prepareStatement(sql)) {
            consulta.setLong(1, productoId);
            try (var resultado = consulta.executeQuery()) {
                if (!resultado.next()) {
                    return Optional.empty();
                }

                var precios = new ArrayList<PrecioProductoResponse>();
                do {
                    // LEFT JOIN conserva el producto aunque todavía no tenga precios.
                    if (resultado.getObject("observacion_id") != null) {
                        precios.add(new PrecioProductoResponse(
                                resultado.getString("supermercado"),
                                resultado.getBigDecimal("precio"),
                                resultado.getObject("fecha_consulta", LocalDate.class)));
                    }
                } while (resultado.next());
                return Optional.of(precios);
            }
        }
    }

    public Producto crear(Producto producto) throws SQLException {
        String sql = "INSERT INTO producto (nombre, marca, contenido, unidad_medida, unidades_pack, ean, imagen_url) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (var conexion = dataSource.getConnection();
             var consulta = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            consulta.setString(1, producto.nombre());
            consulta.setString(2, producto.marca());
            consulta.setBigDecimal(3, producto.contenido());
            consulta.setString(4, producto.unidadMedida());
            consulta.setInt(5, producto.unidadesPack());
            consulta.setString(6, producto.ean());
            consulta.setString(7, producto.imagenUrl());
            consulta.executeUpdate();
            try (var claves = consulta.getGeneratedKeys()) {
                if (!claves.next()) {
                    throw new SQLException("No se obtuvo el identificador del producto");
                }
                return new Producto(claves.getLong(1), producto.nombre(), producto.marca(),
                        producto.contenido(), producto.unidadMedida(), producto.unidadesPack(),
                        producto.ean(), producto.imagenUrl());
            }
        }
    }
}
