package com.supermercado.backend.client;

import com.sun.net.httpserver.HttpServer;
import com.supermercado.backend.exception.GestionException;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import tools.jackson.databind.ObjectMapper;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import static org.junit.jupiter.api.Assertions.*;

class AsistenteIaClientTests {
    private HttpServer servidor;
    private ExecutorService ejecutor;
    private final AtomicInteger llamadas = new AtomicInteger();
    private final AtomicReference<String> recibido = new AtomicReference<>();
    private final AtomicReference<String> autorizacion = new AtomicReference<>();
    private final Reloj reloj = new Reloj();
    private int estado = 200;
    private long demora;
    private String cuerpo = new ObjectMapper().writeValueAsString(Map.of("choices",List.of(Map.of(
            "finish_reason","stop","message",Map.of("content",new ObjectMapper().writeValueAsString(
                    Map.of("cantidades",List.of(),"explicacion","Prueba")))))));
    @BeforeEach void iniciar() throws Exception {
        servidor = HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        ejecutor = Executors.newVirtualThreadPerTaskExecutor(); servidor.setExecutor(ejecutor);
        servidor.createContext("/", intercambio -> {
            llamadas.incrementAndGet(); recibido.set(new String(intercambio.getRequestBody().readAllBytes(),StandardCharsets.UTF_8));
            autorizacion.set(intercambio.getRequestHeaders().getFirst("Authorization"));
            try {
                if (demora > 0) Thread.sleep(demora);
                byte[] bytes = cuerpo.getBytes(StandardCharsets.UTF_8);
                intercambio.sendResponseHeaders(estado,bytes.length); intercambio.getResponseBody().write(bytes);
            } catch (InterruptedException ex) { Thread.currentThread().interrupt(); }
            finally { intercambio.close(); }
        }); servidor.start();
    }
    @AfterEach void cerrar() { servidor.stop(0); ejecutor.shutdownNow(); }
    private AsistenteIaClient cliente() { return cliente(Duration.ofSeconds(2)); }
    private AsistenteIaClient cliente(Duration espera) {
        return new AsistenteIaClient("clave-sintetica",URI.create("http://127.0.0.1:"+servidor.getAddress().getPort()+"/"),espera,reloj);
    }
    @Test void soloModeloGratuitoYJsonConClaveEnCabecera() {
        assertTrue(cliente().proponer(Map.of("productos",List.of())).has("cantidades"));
        var envio = new ObjectMapper().readTree(recibido.get());
        assertEquals("openrouter/free",envio.get("model").asText()); assertEquals(1200,envio.get("max_tokens").asInt());
        assertTrue(envio.get("provider").get("require_parameters").asBoolean());
        assertFalse(envio.get("reasoning").get("enabled").asBoolean());
        assertEquals("json_schema",envio.get("response_format").get("type").asText());
        assertEquals("Bearer clave-sintetica",autorizacion.get()); assertFalse(recibido.get().contains("clave-sintetica"));
        assertEquals(1,llamadas.get());
    }
    @ParameterizedTest @CsvSource({"429,429","401,503","402,503","403,503","500,503","502,503"})
    void traduceErroresSinFiltrarElCuerpoNiReintentar(int externo,int esperado) {
        estado = externo; cuerpo="detalle privado que no debe salir";
        var error=assertThrows(GestionException.class,()->cliente().proponer(Map.of()));
        assertEquals(esperado,error.getEstado()); assertFalse(error.getMessage().contains("detalle privado")); assertEquals(1,llamadas.get());
    }
    @Test void jsonIncorrectoYRespuestaTruncadaSeRechazan() {
        cuerpo="<html>caído</html>";
        assertEquals(502,assertThrows(GestionException.class,()->cliente().proponer(Map.of())).getEstado());
        cuerpo="{\"choices\":[{\"finish_reason\":\"length\",\"message\":{\"content\":\"{}\"}}]}";
        assertEquals(502,assertThrows(GestionException.class,()->cliente().proponer(Map.of())).getEstado());
    }
    @Test void razonamientoQueAgotaLaSalidaTieneUnAvisoEspecifico() {
        cuerpo = new ObjectMapper().writeValueAsString(Map.of("choices",List.of(Map.of(
                "finish_reason","length","message",Map.of())),"usage",Map.of(
                "completion_tokens",1200,"completion_tokens_details",Map.of("reasoning_tokens",1200))));
        var error=assertThrows(GestionException.class,()->cliente().proponer(Map.of()));
        assertEquals(502,error.getEstado()); assertTrue(error.getMessage().contains("agotó el límite"));
        assertEquals(1,llamadas.get());
    }
    @Test void erroresDentroDe200SeTratanComoErroresSinExponerTexto() {
        cuerpo = new ObjectMapper().writeValueAsString(Map.of("error",Map.of("code",429,"message","detalle privado")));
        var error=assertThrows(GestionException.class,()->cliente().proponer(Map.of()));
        assertEquals(429,error.getEstado()); assertFalse(error.getMessage().contains("detalle privado"));
        cuerpo = new ObjectMapper().writeValueAsString(Map.of("choices",List.of(Map.of("error",Map.of("code",503,"message","detalle privado"),
                "finish_reason","error","message",Map.of("content","{}")))));
        error=assertThrows(GestionException.class,()->cliente().proponer(Map.of()));
        assertEquals(503,error.getEstado()); assertFalse(error.getMessage().contains("detalle privado"));
    }
    @Test void respuestaVaciaOConMarkdownNoSeAceptaComoJson() {
        for (String texto:List.of("", "   ", "```json\n{}\n```")) {
            cuerpo = new ObjectMapper().writeValueAsString(Map.of("choices",List.of(Map.of(
                    "finish_reason","stop","message",Map.of("content",texto)))));
            assertEquals(502,assertThrows(GestionException.class,()->cliente().proponer(Map.of())).getEstado());
        }
    }
    @Test void ventanaMovilPorDireccion() {
        var cliente = cliente();
        for (int i=0; i<5; i++) cliente.limitarDireccion("red1");
        cliente.limitarDireccion("red2");
        reloj.avanzar(599);
        assertEquals(429,assertThrows(GestionException.class, () -> cliente.limitarDireccion("red1")).getEstado());
        reloj.avanzar(1);
        cliente.limitarDireccion("red1");
    }

    @Test void claveAusenteNoLlamaANingunServidor() {
        var cliente = new AsistenteIaClient("");
        assertEquals(503,assertThrows(GestionException.class,()->cliente.proponer(Map.of())).getEstado()); assertEquals(0,llamadas.get());
    }
    @Test void contextoExcesivoNoConsumePeticion() {
        assertEquals(400,assertThrows(GestionException.class,()->cliente().proponer(Map.of("nombre","x".repeat(65536)))).getEstado());
        assertEquals(0,llamadas.get());
    }
    @Test void pausaCuotaYDiaNuevoIncluyenLosFallosDelProveedor() {
        var cliente=cliente(); estado=429;
        assertEquals(429,assertThrows(GestionException.class,()->cliente.proponer(Map.of())).getEstado());
        assertEquals(429,assertThrows(GestionException.class,()->cliente.proponer(Map.of())).getEstado()); assertEquals(1,llamadas.get());
        for(int i=1;i<50;i++) { reloj.avanzar(10); assertThrows(GestionException.class,()->cliente.proponer(Map.of())); }
        reloj.avanzar(10); assertEquals(429,assertThrows(GestionException.class,()->cliente.proponer(Map.of())).getEstado());
        assertEquals(50,llamadas.get()); reloj.avanzar(86400); assertThrows(GestionException.class,()->cliente.proponer(Map.of()));
        assertEquals(51,llamadas.get());
    }
    @Test void respuestaExcesivaSeCorta() {
        cuerpo="x".repeat(65537);
        assertEquals(502,assertThrows(GestionException.class,()->cliente().proponer(Map.of())).getEstado());
    }
    @Test void timeoutNoReintentaYLiberaElTurno() {
        demora=1000; var cliente=cliente(Duration.ofMillis(120));
        assertEquals(504,assertThrows(GestionException.class,()->cliente.proponer(Map.of())).getEstado());
        reloj.avanzar(10); demora=0; cuerpo="mal";
        assertEquals(502,assertThrows(GestionException.class,()->cliente.proponer(Map.of())).getEstado());
    }
    @Test void unaSolaPeticionSimultanea() throws Exception {
        demora=500; var cliente=cliente();
        try(var tareas=Executors.newVirtualThreadPerTaskExecutor()) {
            var primera=tareas.submit(()->cliente.proponer(Map.of()));
            long limite=System.nanoTime()+TimeUnit.SECONDS.toNanos(1);
            while(llamadas.get()==0 && System.nanoTime()<limite) Thread.sleep(5);
            assertEquals(1,llamadas.get());
            assertEquals(429,assertThrows(GestionException.class,()->cliente.proponer(Map.of())).getEstado()); primera.get();
        }
        assertEquals(1,llamadas.get());
    }
    static class Reloj extends Clock {
        private Instant ahora=Instant.parse("2026-12-08T10:00:00Z");
        void avanzar(long segundos) { ahora=ahora.plusSeconds(segundos); }
        public ZoneId getZone(){return ZoneOffset.UTC;} public Clock withZone(ZoneId zona){return this;}
        public Instant instant(){return ahora;}
    }
}
