package com.supermercado.backend.dao;

import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Repository
public class ComparacionDao {
    private final DataSource dataSource;

    public ComparacionDao(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public record Tienda(long id, String nombre) {
    }

    public record Precio(long productoId, long tiendaId, BigDecimal importe, LocalDate fecha,
                         String fuenteUrl, int multiploCompra) {
    }

    public record Datos(Set<Long> productosExistentes, List<Tienda> tiendas, List<Precio> precios) {
    }

    public Datos cargar(List<Long> ids, LocalDate fecha) throws SQLException {
        // Tres consultas en una misma instantánea, independientemente del tamaño de la cesta.
        try (var conexion = dataSource.getConnection()) {
            conexion.setTransactionIsolation(Connection.TRANSACTION_REPEATABLE_READ);
            conexion.setReadOnly(true);
            conexion.setAutoCommit(false);
            try {
                var productos = productosExistentes(conexion, ids);
                var tiendas = listarTiendas(conexion);
                var precios = ultimosPrecios(conexion, ids, fecha);
                conexion.commit();
                return new Datos(productos, tiendas, precios);
            } catch (SQLException | RuntimeException excepcion) {
                try {
                    conexion.rollback();
                } catch (SQLException falloRollback) {
                    excepcion.addSuppressed(falloRollback);
                }
                throw excepcion;
            }
        }
    }

    private Set<Long> productosExistentes(Connection conexion, List<Long> ids) throws SQLException {
        String sql = "SELECT id FROM producto WHERE id IN (" + marcadores(ids.size()) + ")";
        var existentes = new HashSet<Long>();
        try (var consulta = conexion.prepareStatement(sql)) {
            asignarIds(consulta, ids);
            try (var resultado = consulta.executeQuery()) {
                while (resultado.next()) {
                    existentes.add(resultado.getLong("id"));
                }
            }
        }
        return existentes;
    }

    private List<Tienda> listarTiendas(Connection conexion) throws SQLException {
        var tiendas = new ArrayList<Tienda>();
        try (var consulta = conexion.prepareStatement("SELECT id, nombre FROM tienda ORDER BY nombre, id");
             var resultado = consulta.executeQuery()) {
            while (resultado.next()) {
                tiendas.add(new Tienda(resultado.getLong("id"), resultado.getString("nombre")));
            }
        }
        return tiendas;
    }

    // Se usa también en el catálogo. Ambos parámetros son el mismo día de consulta.
    static final String PRECIO_VIGENTE = """
                pp.fecha_consulta <= ?
                  AND NOT EXISTS (
                      SELECT 1 FROM precio_producto reciente
                      WHERE reciente.producto_id = pp.producto_id
                        AND reciente.tienda_id = pp.tienda_id
                        AND (reciente.fecha_consulta > pp.fecha_consulta
                             OR (reciente.fecha_consulta = pp.fecha_consulta AND reciente.id > pp.id))
                        AND reciente.fecha_consulta <= ?
                  )
                """;

    private List<Precio> ultimosPrecios(Connection conexion, List<Long> ids, LocalDate fecha) throws SQLException {
        // Solo se construyen marcadores; los valores del usuario se asignan con PreparedStatement.
        String sql = """
                SELECT pp.producto_id, pp.tienda_id, pp.precio, pp.fecha_consulta,
                       pp.fuente_url, pp.multiplo_compra
                FROM precio_producto pp
                WHERE pp.producto_id IN (%s)
                  AND %s
                ORDER BY pp.tienda_id, pp.producto_id
                """.formatted(marcadores(ids.size()), PRECIO_VIGENTE);
        var precios = new ArrayList<Precio>();
        try (var consulta = conexion.prepareStatement(sql)) {
            asignarIds(consulta, ids);
            consulta.setObject(ids.size() + 1, fecha);
            consulta.setObject(ids.size() + 2, fecha);
            try (var resultado = consulta.executeQuery()) {
                while (resultado.next()) {
                    precios.add(new Precio(resultado.getLong("producto_id"), resultado.getLong("tienda_id"),
                            resultado.getBigDecimal("precio"), resultado.getObject("fecha_consulta", LocalDate.class),
                            resultado.getString("fuente_url"), resultado.getInt("multiplo_compra")));
                }
            }
        }
        return precios;
    }

    private String marcadores(int cantidad) {
        return String.join(",", Collections.nCopies(cantidad, "?"));
    }

    private void asignarIds(PreparedStatement consulta, List<Long> ids) throws SQLException {
        for (int i = 0; i < ids.size(); i++) {
            consulta.setLong(i + 1, ids.get(i));
        }
    }
}
