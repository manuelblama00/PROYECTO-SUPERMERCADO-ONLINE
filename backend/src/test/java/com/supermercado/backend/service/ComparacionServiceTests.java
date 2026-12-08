package com.supermercado.backend.service;

import com.supermercado.backend.dao.ComparacionDao;
import com.supermercado.backend.dto.ComparacionRequest;
import com.supermercado.backend.dto.ProductoCestaRequest;
import com.supermercado.backend.exception.ComparacionException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ComparacionServiceTests {
    private static final LocalDate FECHA = LocalDate.of(2026, 12, 8);
    private ComparacionDao dao;
    private ComparacionService servicio;

    @BeforeEach
    void preparar() {
        dao = mock(ComparacionDao.class);
        servicio = new ComparacionService(dao,
                Clock.fixed(Instant.parse("2026-12-07T23:30:00Z"), ZoneId.of("Europe/Madrid")));
    }

    @Test
    void calculaLaMuestraYRespetaElMultiploDeCompra() throws SQLException {
        cargarMuestra();
        var resultados = servicio.comparar(cesta("12.00", 1));
        assertEquals(List.of("Mercadona", "DIA", "El Corte Inglés"),
                resultados.stream().map(r -> r.supermercado()).toList());
        assertEquals(new BigDecimal("11.62"), resultados.get(0).total());
        assertFalse(resultados.get(0).superaPresupuesto());
        assertEquals(new BigDecimal("13.10"), resultados.get(1).total());
        assertTrue(resultados.get(1).superaPresupuesto());
        var eci = resultados.get(2);
        assertNull(eci.total());
        assertNull(eci.superaPresupuesto());
        assertTrue(eci.productosSinPrecio().isEmpty());
        assertEquals(103L, eci.incidencias().getFirst().productoId());
        assertEquals("MULTIPLO_COMPRA", eci.incidencias().getFirst().codigo());
        assertEquals(6, eci.observaciones().getLast().multiploCompra());
        verify(dao).cargar(List.of(101L, 102L, 103L), "41010", FECHA);
    }

    @Test
    void seisBotellasPermitenCompararLasTresTiendas() throws SQLException {
        cargarMuestra();
        var resultados = servicio.comparar(cesta("30.00", 6));
        assertEquals(List.of(new BigDecimal("15.47"), new BigDecimal("16.75"), new BigDecimal("21.01")),
                resultados.stream().map(r -> r.total()).toList());
        assertTrue(resultados.stream().allMatch(r -> r.incidencias().isEmpty()));
    }

    @Test
    void distinguePresupuestoIgualYUnCentimoInferior() throws SQLException {
        cargarMuestra();
        assertFalse(servicio.comparar(cesta("11.62", 1)).getFirst().superaPresupuesto());
        assertTrue(servicio.comparar(cesta("11.61", 1)).getFirst().superaPresupuesto());
    }

    @Test
    void unPrecioAusenteDejaLaTiendaIncompleta() throws SQLException {
        when(dao.cargar(anyList(), anyString(), any())).thenReturn(new ComparacionDao.Datos(
                Set.of(101L, 102L, 103L), List.of(new ComparacionDao.Tienda(1, "Mercadona")),
                List.of(precio(101, 1, "2.95", 1), precio(102, 1, "3.95", 1))));
        var resultado = servicio.comparar(cesta("12.00", 1)).getFirst();
        assertNull(resultado.total());
        assertNull(resultado.superaPresupuesto());
        assertEquals(List.of(103L), resultado.productosSinPrecio());
        assertTrue(resultado.incidencias().isEmpty());
    }

    @Test
    void detectaTodosLosProductosInexistentes() throws SQLException {
        when(dao.cargar(anyList(), anyString(), any())).thenReturn(new ComparacionDao.Datos(
                Set.of(101L), List.of(), List.of()));
        var error = assertThrows(ComparacionException.class, () -> servicio.comparar(cesta("12.00", 1)));
        assertEquals(404, error.getEstado());
        assertTrue(error.getMessage().contains("102"));
        assertTrue(error.getMessage().contains("103"));
    }

    @Test
    void rechazaRepetidosAntesDeConsultarLaBase() {
        var cesta = new ComparacionRequest(new BigDecimal("10.00"), "41010",
                List.of(new ProductoCestaRequest(101L, 1L), new ProductoCestaRequest(101L, 2L)));
        assertEquals(400, assertThrows(ComparacionException.class, () -> servicio.comparar(cesta)).getEstado());
        verifyNoInteractions(dao);
    }

    @Test
    void devuelveListaVaciaSiNoHayTiendas() throws SQLException {
        when(dao.cargar(anyList(), anyString(), any())).thenReturn(new ComparacionDao.Datos(
                Set.of(101L, 102L, 103L), List.of(), List.of()));
        assertTrue(servicio.comparar(cesta("12.00", 1)).isEmpty());
    }

    @Test
    void conservaExactitudDecimalYOrdenaEmpatesPorNombre() throws SQLException {
        when(dao.cargar(anyList(), anyString(), any())).thenReturn(new ComparacionDao.Datos(
                Set.of(101L, 102L), List.of(new ComparacionDao.Tienda(2, "B"), new ComparacionDao.Tienda(1, "A")),
                List.of(precio(101, 1, "0.10", 1), precio(102, 1, "0.20", 1),
                        precio(101, 2, "0.10", 1), precio(102, 2, "0.20", 1))));
        var resultados = servicio.comparar(new ComparacionRequest(new BigDecimal("0.50"), "41010",
                List.of(new ProductoCestaRequest(101L, 3L), new ProductoCestaRequest(102L, 1L))));
        assertEquals(List.of("A", "B"), resultados.stream().map(r -> r.supermercado()).toList());
        assertTrue(resultados.stream().allMatch(r -> new BigDecimal("0.50").equals(r.total())));
        assertTrue(resultados.stream().noneMatch(r -> r.superaPresupuesto()));
    }

    @Test
    void propagaElFalloSqlParaElManejadorDeLaApi() throws SQLException {
        when(dao.cargar(anyList(), anyString(), any())).thenThrow(new SQLException("Fallo de prueba"));
        assertThrows(SQLException.class, () -> servicio.comparar(cesta("12.00", 1)));
    }

    private void cargarMuestra() throws SQLException {
        when(dao.cargar(anyList(), anyString(), any())).thenReturn(new ComparacionDao.Datos(
                Set.of(101L, 102L, 103L),
                List.of(new ComparacionDao.Tienda(1, "Mercadona"), new ComparacionDao.Tienda(2, "DIA"),
                        new ComparacionDao.Tienda(3, "El Corte Inglés")),
                List.of(precio(101, 1, "2.95", 1), precio(102, 1, "3.95", 1), precio(103, 1, "0.77", 1),
                        precio(101, 2, "3.99", 1), precio(102, 2, "4.19", 1), precio(103, 2, "0.73", 1),
                        precio(101, 3, "4.09", 1), precio(102, 3, "6.15", 1), precio(103, 3, "0.77", 6))));
    }

    private ComparacionRequest cesta(String presupuesto, long agua) {
        return new ComparacionRequest(new BigDecimal(presupuesto), "41010",
                List.of(new ProductoCestaRequest(101L, 1L), new ProductoCestaRequest(102L, 2L),
                        new ProductoCestaRequest(103L, agua)));
    }

    private ComparacionDao.Precio precio(long producto, long tienda, String importe, int multiplo) {
        return new ComparacionDao.Precio(producto, tienda, new BigDecimal(importe),
                LocalDate.of(2026, 11, 6), "https://example.com/producto", multiplo);
    }
}
