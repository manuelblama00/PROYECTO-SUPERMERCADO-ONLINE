package com.supermercado.backend.controller;

import com.supermercado.backend.dto.ComparacionRequest;
import com.supermercado.backend.dto.ComparacionResponse;
import com.supermercado.backend.exception.ComparacionException;
import com.supermercado.backend.service.ComparacionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ComparacionControllerTests {
    private static final String PRODUCTO = "{\"productoId\":1,\"cantidad\":2}";
    private ComparacionService servicio;
    private MockMvc mvc;

    @BeforeEach
    void preparar() {
        servicio = mock(ComparacionService.class);
        var validador = new LocalValidatorFactoryBean();
        validador.afterPropertiesSet();
        mvc = MockMvcBuilders.standaloneSetup(new ComparacionController(servicio))
                .setControllerAdvice(new ApiExceptionHandler()).setValidator(validador).build();
    }

    @Test
    void comparaSinCodigoPostal() throws Exception {
        when(servicio.comparar(any())).thenReturn(List.of());
        mvc.perform(post("/api/comparaciones").contentType(MediaType.APPLICATION_JSON)
                .content("{\"presupuesto\":12,\"productos\":[" + PRODUCTO + "]}"))
                .andExpect(status().isOk());
    }

    @Test
    void recibeElContratoRealYDevuelveTotales() throws Exception {
        when(servicio.comparar(any())).thenReturn(List.of(new ComparacionResponse(
                "Tienda", new BigDecimal("5.90"), false, List.of(), List.of(), List.of())));
        mvc.perform(post("/api/comparaciones").contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo("12.00", "41010", PRODUCTO)))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].total").value(5.90));
        verify(servicio).comparar(new ComparacionRequest(new BigDecimal("12.00"), "41010",
                List.of(new com.supermercado.backend.dto.ProductoCestaRequest(1L, 2L))));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "1.5", "1.0", "1000", "null", "\"2\"", "true", "9223372036854775808"})
    void rechazaCantidadesInvalidasSinTruncarlas(String cantidad) throws Exception {
        rechazar(cuerpo("12", "41010", "{\"productoId\":1,\"cantidad\":" + cantidad + "}"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "1.5", "null", "\"1\""})
    void rechazaIdentificadoresInvalidos(String id) throws Exception {
        rechazar(cuerpo("12", "41010", "{\"productoId\":" + id + ",\"cantidad\":1}"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "0.001", "10000000", "12.345", "null"})
    void rechazaPresupuestosInvalidos(String presupuesto) throws Exception {
        rechazar(cuerpo(presupuesto, "41010", PRODUCTO));
    }

    @ParameterizedTest
    @ValueSource(strings = {"00000", "53000", "4101", "410100", "abcde"})
    void rechazaCodigosPostalesInvalidos(String codigo) throws Exception {
        rechazar(cuerpo("12", codigo, PRODUCTO));
    }

    @Test
    void rechazaListaVaciaElementosNulosYMasDeCienProductos() throws Exception {
        rechazar(cuerpo("12", "41010", ""));
        rechazar(cuerpo("12", "41010", "null"));
        String productos = IntStream.rangeClosed(1, 101)
                .mapToObj(id -> "{\"productoId\":" + id + ",\"cantidad\":1}")
                .collect(Collectors.joining(","));
        rechazar(cuerpo("12", "41010", productos));
        rechazar("{\"presupuesto\":12,\"codigoPostal\":\"41010\",\"productos\":null}");
    }

    @Test
    void conservaLosEstadosDeProductoInexistenteYRepetido() throws Exception {
        when(servicio.comparar(any())).thenThrow(new ComparacionException(404, "No existe el producto"));
        mvc.perform(post("/api/comparaciones").contentType(MediaType.APPLICATION_JSON)
                .content(cuerpo("12", "41010", PRODUCTO))).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("No existe el producto"));
        doThrow(new ComparacionException(400, "Producto repetido")).when(servicio).comparar(any());
        mvc.perform(post("/api/comparaciones").contentType(MediaType.APPLICATION_JSON)
                .content(cuerpo("12", "41010", PRODUCTO))).andExpect(status().isBadRequest());
    }

    @Test
    void errorSqlDevuelve503SinDetallesInternos() throws Exception {
        when(servicio.comparar(any())).thenThrow(new SQLException("Detalle privado de conexión"));
        mvc.perform(post("/api/comparaciones").contentType(MediaType.APPLICATION_JSON)
                .content(cuerpo("12", "41010", PRODUCTO))).andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.mensaje").value("No se pudo acceder a los datos. Inténtalo de nuevo más tarde."));
    }

    @Test
    void aceptaLosLimitesSuperiores() throws Exception {
        when(servicio.comparar(any())).thenReturn(List.of());
        mvc.perform(post("/api/comparaciones").contentType(MediaType.APPLICATION_JSON)
                .content(cuerpo("9999999.99", "52999", "{\"productoId\":1,\"cantidad\":999}")))
                .andExpect(status().isOk());
    }

    private void rechazar(String json) throws Exception {
        mvc.perform(post("/api/comparaciones").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(servicio);
    }

    private String cuerpo(String presupuesto, String codigo, String productos) {
        return "{\"presupuesto\":" + presupuesto + ",\"codigoPostal\":\"" + codigo + "\",\"productos\":[" + productos + "]}";
    }
}
