package com.supermercado.backend.client;

import com.sun.net.httpserver.HttpServer;
import com.supermercado.backend.exception.GeolocalizacionException;
import com.supermercado.backend.model.Coordenadas;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GeolocalizacionClientTests {
    private static final String VACIO = "{\"elements\":[]}";
    private HttpServer servidor;
    private final AtomicInteger llamadasRespaldo = new AtomicInteger();

    @BeforeEach
    void iniciarServidor() throws IOException {
        servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        servidor.start();
    }

    @AfterEach
    void detenerServidor() {
        servidor.stop(0);
    }

    @Test
    void pruebaRespaldoCuandoElPrincipalDevuelveHtmlConEstado200() {
        var cliente = prepararCliente("<html>Servicio temporalmente no disponible</html>", VACIO);
        assertTrue(cliente.buscarSupermercados(new Coordenadas(37.38, -5.99, "Sevilla"), 3000).isEmpty());
        assertEquals(1, llamadasRespaldo.get());
    }

    @Test
    void pruebaRespaldoCuandoFaltaLaListaDeElementos() {
        var cliente = prepararCliente("{}", VACIO);
        assertTrue(cliente.buscarSupermercados(new Coordenadas(37.38, -5.99, "Sevilla"), 3000).isEmpty());
        assertEquals(1, llamadasRespaldo.get());
    }

    @Test
    void descartaResultadosParcialesYUsaElRespaldo() {
        var cliente = prepararCliente("{\"remark\":\"runtime error: timeout\",\"elements\":[]}", VACIO);
        assertTrue(cliente.buscarSupermercados(new Coordenadas(37.38, -5.99, "Sevilla"), 3000).isEmpty());
        assertEquals(1, llamadasRespaldo.get());
    }

    @Test
    void conservaElResultadoValidoSinConsultarElRespaldo() {
        var cliente = prepararCliente("""
                {"elements":[{"type":"node","id":1,"lat":37.38,"lon":-5.99,
                "tags":{"name":"Mercadona","brand":"Mercadona"}}]}
                """, VACIO);
        assertEquals(1, cliente.buscarSupermercados(new Coordenadas(37.38, -5.99, "Sevilla"), 3000).size());
        assertEquals(0, llamadasRespaldo.get());
    }

    @Test
    void devuelveErrorControladoSiTodosLosServidoresFallan() {
        var cliente = prepararCliente("<html>Error</html>", "respuesta incorrecta");
        var error = assertThrows(GeolocalizacionException.class,
                () -> cliente.buscarSupermercados(new Coordenadas(37.38, -5.99, "Sevilla"), 3000));
        assertEquals(502, error.getEstado());
        assertEquals(1, llamadasRespaldo.get());
    }

    private GeolocalizacionClient prepararCliente(String principal, String respaldo) {
        responderEn("/principal", principal);
        responderEn("/respaldo", respaldo);
        String base = "http://127.0.0.1:" + servidor.getAddress().getPort();
        return new GeolocalizacionClient(base, base + "/principal", base + "/respaldo", 1,
                "Prueba local", "osm", "", base, base);
    }

    private void responderEn(String ruta, String cuerpo) {
        servidor.createContext(ruta, intercambio -> {
            if (ruta.equals("/respaldo")) {
                llamadasRespaldo.incrementAndGet();
            }
            intercambio.getRequestBody().readAllBytes();
            byte[] respuesta = cuerpo.getBytes(StandardCharsets.UTF_8);
            intercambio.sendResponseHeaders(200, respuesta.length);
            try (var salida = intercambio.getResponseBody()) {
                salida.write(respuesta);
            }
            intercambio.close();
        });
    }
}
