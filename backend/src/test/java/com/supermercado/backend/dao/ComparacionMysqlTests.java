package com.supermercado.backend.dao;

import com.supermercado.backend.dto.ComparacionRequest;
import com.supermercado.backend.dto.ProductoCestaRequest;
import com.supermercado.backend.service.ComparacionService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ScriptUtils;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/** Crea y elimina exclusivamente una base sintética distinta para cada prueba. */
@EnabledIfEnvironmentVariable(named = "COMPARACION_TEST_DB_URL", matches = ".+")
class ComparacionMysqlTests {
    private String esquema;
    private DriverManagerDataSource dataSource;

    @BeforeEach
    void prepararBaseAislada() throws Exception {
        esquema = "super_comparacion_test_" + UUID.randomUUID().toString().replace("-", "");
        dataSource = new DriverManagerDataSource(System.getenv("COMPARACION_TEST_DB_URL") + esquema,
                System.getenv("DB_USER"), System.getenv("DB_PASSWORD"));
        try (var conexion = administracion(); var consulta = conexion.createStatement()) {
            consulta.execute("CREATE DATABASE `" + esquema + "` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
        }
        ejecutarScript("schema.sql");
        ejecutarScript("01_tiendas_y_precios.sql");
        ejecutarScript("02_imagen_producto.sql");
    }

    @AfterEach
    void eliminarSoloLaBaseDePrueba() throws SQLException {
        if (esquema != null && esquema.matches("super_comparacion_test_[a-f0-9]{32}")) {
            try (var conexion = administracion(); var consulta = conexion.createStatement()) {
                consulta.execute("DROP DATABASE IF EXISTS `" + esquema + "`");
            }
        }
    }

    @Test
    void actualizaLaBaseAnteriorYPermiteRepetirLaMigracionSinAlterarPrecios() throws Exception {
        ejecutarScript("03_datos_productos.sql");
        ejecutarScript("04_precios_el_corte_ingles.sql");
        ejecutar("UPDATE precio_producto SET precio = 8.88 WHERE id = 1");
        ejecutarScript("05_condiciones_compra.sql");
        ejecutarScript("05_condiciones_compra.sql");
        assertEquals(20, numero("SELECT COUNT(*) FROM producto"));
        assertEquals(56, numero("SELECT COUNT(*) FROM precio_producto"));
        assertEquals(1, numero("SELECT COUNT(*) FROM precio_producto WHERE multiplo_compra = 6"));
        assertEquals(55, numero("SELECT COUNT(*) FROM precio_producto WHERE multiplo_compra = 1"));
        assertEquals(1, numero("SELECT COUNT(*) FROM precio_producto WHERE id = 1 AND precio = 8.88"));
        assertThrows(SQLException.class, () -> ejecutar("UPDATE precio_producto SET multiplo_compra = 0 WHERE id = 1"));
    }

    @Test
    void seleccionaLaFechaMasRecienteGeneralSinUsarObservacionesFuturas() throws Exception {
        ejecutarScript("05_condiciones_compra.sql");
        insertarProductoYTienda();
        ejecutar("""
                INSERT INTO precio_producto (producto_id, tienda_id, precio, fecha_consulta, codigo_postal, fuente_url)
                VALUES (1,1,1.00,'2026-11-01','41010','https://example.com/antiguo'),
                       (1,1,2.50,'2026-12-01','41010','https://example.com/reciente'),
                       (1,1,0.10,'2026-12-09','41010','https://example.com/futuro'),
                       (1,1,0.20,'2026-12-02','28001','https://example.com/otra-zona')
                """);
        var datos = new ComparacionDao(dataSource).cargar(List.of(1L), LocalDate.of(2026,12,8));
        assertEquals(1, datos.precios().size());
        assertEquals(new BigDecimal("0.20"), datos.precios().getFirst().importe());
        assertEquals(LocalDate.of(2026,12,2), datos.precios().getFirst().fecha());
        assertEquals("https://example.com/otra-zona", datos.precios().getFirst().fuenteUrl());
        ejecutar("INSERT INTO precio_producto (producto_id,tienda_id,precio,fecha_consulta,codigo_postal,fuente_url) VALUES (1,1,1.30,'2026-12-02','','https://example.com/general')");
        var empate = new ComparacionDao(dataSource).cargar(List.of(1L), LocalDate.of(2026,12,8));
        assertEquals(1, empate.precios().size());
        assertEquals(new BigDecimal("1.30"), empate.precios().getFirst().importe());
        var catalogo = new ProductoDao(dataSource).preciosActuales(LocalDate.of(2026,12,8));
        assertEquals(1, catalogo.size());
        assertEquals(empate.precios().getFirst().importe(), catalogo.getFirst().precio());
        assertEquals("https://example.com/general", catalogo.getFirst().fuenteUrl());
        assertEquals(1, catalogo.getFirst().multiploCompra());
    }

    @Test
    void detectaProductosAunqueNoHayaTiendas() throws Exception {
        ejecutarScript("05_condiciones_compra.sql");
        ejecutar("INSERT INTO producto (nombre,marca,contenido,unidad_medida,unidades_pack) VALUES ('Sintético','Prueba',100,'g',1)");
        var datos = new ComparacionDao(dataSource).cargar(List.of(1L,999L), LocalDate.of(2026,12,8));
        assertTrue(datos.productosExistentes().contains(1L));
        assertFalse(datos.productosExistentes().contains(999L));
        assertTrue(datos.tiendas().isEmpty());
        assertTrue(datos.precios().isEmpty());
    }

    @Test
    void calculaLosEjemplosConElCatalogoRealEnUnaBaseDePrueba() throws Exception {
        ejecutarScript("03_datos_productos.sql");
        ejecutarScript("04_precios_el_corte_ingles.sql");
        ejecutarScript("05_condiciones_compra.sql");
        long nocilla = numero("SELECT id FROM producto WHERE marca='Nocilla'");
        long cafe = numero("SELECT id FROM producto WHERE marca='Saimaza'");
        long agua = numero("SELECT id FROM producto WHERE marca='Font Vella'");
        var servicio = new ComparacionService(new ComparacionDao(dataSource));
        var una = servicio.comparar(new ComparacionRequest(new BigDecimal("12.00"), "41010", List.of(
                new ProductoCestaRequest(nocilla,1L), new ProductoCestaRequest(cafe,2L), new ProductoCestaRequest(agua,1L))));
        assertEquals(new BigDecimal("11.62"), una.get(0).total());
        assertEquals(new BigDecimal("13.10"), una.get(1).total());
        assertNull(una.get(2).total());
        assertEquals(agua, una.get(2).incidencias().getFirst().productoId());
        var seis = servicio.comparar(new ComparacionRequest(new BigDecimal("30.00"), "41010", List.of(
                new ProductoCestaRequest(nocilla,1L), new ProductoCestaRequest(cafe,2L), new ProductoCestaRequest(agua,6L))));
        assertEquals(List.of(new BigDecimal("15.47"),new BigDecimal("16.75"),new BigDecimal("21.01")),
                seis.stream().map(r -> r.total()).toList());
    }

    @Test
    void unaSegundaConsultaMantieneLaInstantaneaAunqueOtroClienteActualiceElPrecio() throws Exception {
        ejecutarScript("05_condiciones_compra.sql");
        insertarProductoYTienda();
        ejecutar("INSERT INTO precio_producto (producto_id,tienda_id,precio,fecha_consulta,codigo_postal,fuente_url) VALUES (1,1,2.00,'2026-12-01','41010','https://example.com')");
        var fuenteConActualizacion = new org.springframework.jdbc.datasource.DelegatingDataSource(dataSource) {
            @Override
            public Connection getConnection() throws SQLException {
                var conexion = dataSource.getConnection();
                return (Connection) java.lang.reflect.Proxy.newProxyInstance(Connection.class.getClassLoader(),
                        new Class<?>[]{Connection.class}, (proxy, metodo, argumentos) -> {
                            // La primera lectura de productos ya ha establecido la instantánea.
                            if (metodo.getName().equals("prepareStatement") && argumentos[0].toString().startsWith("SELECT id, nombre FROM tienda")) {
                                ejecutar("UPDATE precio_producto SET precio=99.00 WHERE id=1");
                            }
                            try {
                                return metodo.invoke(conexion, argumentos);
                            } catch (java.lang.reflect.InvocationTargetException error) {
                                throw error.getCause();
                            }
                        });
            }
        };
        var datos = new ComparacionDao(fuenteConActualizacion).cargar(List.of(1L), LocalDate.of(2026,12,8));
        assertEquals(new BigDecimal("2.00"), datos.precios().getFirst().importe());
        assertEquals(1, numero("SELECT COUNT(*) FROM precio_producto WHERE precio=99.00"));
    }

    private void insertarProductoYTienda() throws SQLException {
        ejecutar("INSERT INTO producto (nombre,marca,contenido,unidad_medida,unidades_pack) VALUES ('Sintético','Prueba',100,'g',1)");
        ejecutar("INSERT INTO tienda (nombre) VALUES ('Tienda sintética')");
    }

    private void ejecutarScript(String nombre) throws Exception {
        String sql = Files.readString(Path.of("../database", nombre)).replace("supermercado_inteligente", esquema);
        try (var conexion = dataSource.getConnection()) {
            ScriptUtils.executeSqlScript(conexion, new ByteArrayResource(sql.getBytes(StandardCharsets.UTF_8)));
        }
    }

    private void ejecutar(String sql) throws SQLException {
        try (var conexion = dataSource.getConnection(); var consulta = conexion.createStatement()) {
            consulta.execute(sql);
        }
    }

    private int numero(String sql) throws SQLException {
        try (var conexion = dataSource.getConnection(); var consulta = conexion.createStatement(); var filas = consulta.executeQuery(sql)) {
            assertTrue(filas.next());
            return filas.getInt(1);
        }
    }

    private Connection administracion() throws SQLException {
        return DriverManager.getConnection(System.getenv("COMPARACION_TEST_DB_URL"),
                System.getenv("DB_USER"), System.getenv("DB_PASSWORD"));
    }
}
