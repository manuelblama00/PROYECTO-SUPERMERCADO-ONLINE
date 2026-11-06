package com.supermercado.backend.dao;

import com.supermercado.backend.model.Producto;
import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

@Repository
public class ProductoDao {
    private final DataSource dataSource;

    public ProductoDao(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public List<Producto> listar() throws SQLException {
        var productos = new ArrayList<Producto>();
        String sql = "SELECT id, nombre, marca, contenido, unidad_medida, unidades_pack, ean "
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
                        resultado.getString("ean")));
            }
        }
        return productos;
    }

    public Producto crear(Producto producto) throws SQLException {
        String sql = "INSERT INTO producto (nombre, marca, contenido, unidad_medida, unidades_pack, ean) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (var conexion = dataSource.getConnection();
             var consulta = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            consulta.setString(1, producto.nombre());
            consulta.setString(2, producto.marca());
            consulta.setBigDecimal(3, producto.contenido());
            consulta.setString(4, producto.unidadMedida());
            consulta.setInt(5, producto.unidadesPack());
            consulta.setString(6, producto.ean());
            consulta.executeUpdate();
            try (var claves = consulta.getGeneratedKeys()) {
                if (!claves.next()) {
                    throw new SQLException("No se obtuvo el identificador del producto");
                }
                return new Producto(claves.getLong(1), producto.nombre(), producto.marca(),
                        producto.contenido(), producto.unidadMedida(), producto.unidadesPack(), producto.ean());
            }
        }
    }
}
