package com.supermercado.backend.config;

import com.supermercado.backend.controller.SesionController;
import org.junit.jupiter.api.*;
import org.springframework.context.annotation.*;
import org.springframework.core.env.MapPropertySource;
import org.springframework.mock.web.*;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.bind.annotation.*;
import tools.jackson.databind.ObjectMapper;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;

class SeguridadTests {
    private AnnotationConfigWebApplicationContext contexto;
    private MockMvc mvc;
    @Configuration @EnableWebMvc @EnableWebSecurity
    @Import({SeguridadConfig.class,CorsConfig.class,SesionController.class,RutasPrueba.class})
    static class Configuracion {}
    @RestController
    static class RutasPrueba {
        @GetMapping("/api/productos") public Map<String,Object> leer() { return Map.of("ok",true); }
        @PostMapping("/api/comparaciones") public Map<String,Object> comparar() { return Map.of("ok",true); }
        @PostMapping({"/api/asistente/ahorro", "/api/asistente/menu"}) public Map<String,Object> asistente() { return Map.of("ok",true); }
        @PutMapping("/api/productos/1") public Map<String,Object> editar() { return Map.of("ok",true); }
        @GetMapping("/api/gestion/cambios") public Map<String,Object> cambios() { return Map.of("ok",true); }
    }
    @AfterEach void cerrar() { if (contexto != null) contexto.close(); }
    private void preparar(boolean configurada) {
        contexto = new AnnotationConfigWebApplicationContext(); contexto.setServletContext(new MockServletContext());
        contexto.getEnvironment().getPropertySources().addFirst(new MapPropertySource("prueba",Map.of(
            "ADMIN_USER",configurada ? "admin-prueba" : "", "ADMIN_PASSWORD",configurada ? "clave-sintetica" : "")));
        contexto.register(Configuracion.class); contexto.refresh();
        mvc = MockMvcBuilders.webAppContextSetup(contexto).apply(springSecurity()).build();
    }
    @Test void lecturasYComparacionSonPublicasPeroGestionExigeSesionYCsrf() throws Exception {
        preparar(true);
        mvc.perform(get("/api/productos")).andExpect(status().isOk());
        mvc.perform(post("/api/comparaciones").contentType("application/json").content("{}" )).andExpect(status().isOk());
        mvc.perform(get("/api/gestion/cambios")).andExpect(status().isUnauthorized());
        var fichero=new MockMultipartFile("archivo","datos.csv","text/csv",new byte[]{1});
        mvc.perform(multipart("/api/gestion/importaciones/csv/revisar").file(fichero).with(user("lector").roles("LECTOR")).with(csrf())).andExpect(status().isForbidden());
        mvc.perform(multipart("/api/gestion/importaciones/csv").file(fichero).with(user("admin").roles("ADMIN"))).andExpect(status().isForbidden());
        mvc.perform(multipart("/api/gestion/importaciones/csv/revisar").file(fichero).with(csrf())).andExpect(status().isUnauthorized());
        mvc.perform(put("/api/productos/1").with(csrf())).andExpect(status().isUnauthorized());
        mvc.perform(put("/api/productos/1").with(user("prueba").roles("ADMIN"))).andExpect(status().isForbidden());
        mvc.perform(put("/api/productos/1").with(user("prueba").roles("ADMIN")).with(csrf().useInvalidToken())).andExpect(status().isForbidden());
        mvc.perform(put("/api/productos/1").with(user("prueba").roles("LECTOR")).with(csrf())).andExpect(status().isForbidden());
        mvc.perform(put("/api/productos/1").with(user("prueba").roles("ADMIN")).with(csrf())).andExpect(status().isOk());
    }
    @Test void asistentesPublicosExigenCsrfSinAbrirGestion() throws Exception {
        preparar(true);
        for (String ruta : java.util.List.of("/api/asistente/menu", "/api/asistente/ahorro")) {
            mvc.perform(post(ruta)).andExpect(status().isForbidden());
            mvc.perform(post(ruta).with(csrf().useInvalidToken())).andExpect(status().isForbidden());
            mvc.perform(post(ruta).with(csrf())).andExpect(status().isOk());
            mvc.perform(post(ruta).with(user("admin").roles("ADMIN")).with(csrf())).andExpect(status().isOk());
        }
        mvc.perform(post("/api/asistente/otro").with(csrf())).andExpect(status().isUnauthorized());
    }
    @Test void accesoRealRotaSesionYTokenYLaSalidaRevocaElAcceso() throws Exception {
        preparar(true);
        var respuesta = mvc.perform(get("/api/gestion/csrf")).andExpect(status().isOk()).andReturn();
        var sesion = (MockHttpSession) respuesta.getRequest().getSession(false);
        var token = new ObjectMapper().readTree(respuesta.getResponse().getContentAsString()).get("token").asText();
        String idAnterior = sesion.getId();
        mvc.perform(post("/api/gestion/login").session(sesion).param("username","admin-prueba")
                .param("password","clave-sintetica").with(req -> { req.setRequestedSessionId(idAnterior); req.setRequestedSessionIdValid(true); return req; }).header("X-CSRF-TOKEN",token)).andExpect(status().isOk());
        assertNotEquals(idAnterior,sesion.getId());
        mvc.perform(get("/api/gestion/sesion").session(sesion)).andExpect(jsonPath("$.autenticado").value(true));
        mvc.perform(put("/api/productos/1").session(sesion).header("X-CSRF-TOKEN",token)).andExpect(status().isForbidden());
        var nueva = mvc.perform(get("/api/gestion/csrf").session(sesion)).andReturn();
        var tokenNuevo = new ObjectMapper().readTree(nueva.getResponse().getContentAsString()).get("token").asText();
        assertNotEquals(token,tokenNuevo);
        mvc.perform(put("/api/productos/1").session(sesion).header("X-CSRF-TOKEN",tokenNuevo)).andExpect(status().isOk());
        mvc.perform(post("/api/gestion/logout").session(sesion).header("X-CSRF-TOKEN",tokenNuevo)).andExpect(status().isNoContent());
        assertTrue(sesion.isInvalid());
        mvc.perform(get("/api/gestion/cambios")).andExpect(status().isUnauthorized());
    }
    @Test void accesoIncorrectoSinCsrfYConfiguracionAusenteSeCierran() throws Exception {
        preparar(false);
        mvc.perform(get("/api/gestion/sesion")).andExpect(jsonPath("$.disponible").value(false));
        mvc.perform(post("/api/gestion/login").param("username","x").param("password","x")).andExpect(status().isForbidden());
        mvc.perform(post("/api/gestion/login").with(csrf()).param("username","x").param("password","x")).andExpect(status().isServiceUnavailable());
        mvc.perform(get("/api/productos")).andExpect(status().isOk());
    }
    @Test void claveIncorrectaNoIniciaSesion() throws Exception {
        preparar(true);
        mvc.perform(post("/api/gestion/login").with(csrf()).param("username","admin-prueba").param("password","incorrecta")).andExpect(status().isUnauthorized());
    }
    @Test void corsSoloAdmiteElOrigenConfiguradoConCredenciales() throws Exception {
        preparar(true);
        mvc.perform(options("/api/productos/1").header("Origin","http://localhost:5173")
            .header("Access-Control-Request-Method","PUT").header("Access-Control-Request-Headers","X-CSRF-TOKEN,Content-Type,If-Match"))
            .andExpect(status().isOk()).andExpect(header().string("Access-Control-Allow-Credentials","true"))
            .andExpect(header().string("Access-Control-Allow-Origin","http://localhost:5173"));
        mvc.perform(options("/api/productos/1").header("Origin","https://otro.example")
            .header("Access-Control-Request-Method","PUT")).andExpect(status().isForbidden());
    }
}
