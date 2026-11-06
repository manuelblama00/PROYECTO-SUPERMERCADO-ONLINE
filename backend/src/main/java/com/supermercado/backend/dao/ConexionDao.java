package com.supermercado.backend.dao;

import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.SQLException;

@Repository
public class ConexionDao {
    private final DataSource dataSource;

    public ConexionDao(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public boolean comprobarConexion() throws SQLException {
        try (var conexion = dataSource.getConnection();
             var consulta = conexion.prepareStatement("SELECT 1");
             var resultado = consulta.executeQuery()) {
            return resultado.next() && resultado.getInt(1) == 1;
        }
    }
}
