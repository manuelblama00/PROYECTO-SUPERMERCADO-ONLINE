package com.supermercado.backend.controller;

import com.supermercado.backend.service.AsistenteAhorroService;
import com.supermercado.backend.dto.AhorroResponse;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
class AsistenteAhorroControllerTests {
    private AsistenteAhorroService servicio;
    private MockMvc mvc;
    private static final String VALIDO = "{\"cesta\":{\"presupuesto\":10,\"codigoPostal\":\"41010\",\"productos\":[{\"productoId\":1,\"cantidad\":2}]},\"imprescindibles\":[],\"consentimiento\":true}";
    @BeforeEach void preparar() {
        servicio=mock(AsistenteAhorroService.class);
        var validador=new LocalValidatorFactoryBean(); validador.afterPropertiesSet();
        mvc=MockMvcBuilders.standaloneSetup(new AsistenteAhorroController(servicio)).setControllerAdvice(new ApiExceptionHandler()).setValidator(validador).build();
    }
    @Test void aceptaContrato() throws Exception {
        when(servicio.sugerir(any())).thenReturn(new AhorroResponse("Sin reducción",null));
        mvc.perform(post("/api/asistente/ahorro").contentType("application/json").content(VALIDO))
                .andExpect(status().isOk()).andExpect(jsonPath("$.mensaje").value("Sin reducción")); verify(servicio).sugerir(any());
    }
    @ParameterizedTest @ValueSource(strings={"false","null"})
    void exigeConsentimiento(String valor) throws Exception { rechazar(VALIDO.replace("true",valor)); }
    @Test void validaCestaAnidadaEImprescindibles() throws Exception {
        rechazar(VALIDO.replace("\"cesta\":{", "\"cesta\":null,\"ignorado\":{"));
        rechazar(VALIDO.replace("\"cantidad\":2","\"cantidad\":1.5"));
        rechazar(VALIDO.replace("\"presupuesto\":10","\"presupuesto\":0"));
        rechazar(VALIDO.replace("41010","00000")); rechazar(VALIDO.replace("\"imprescindibles\":[]","\"imprescindibles\":[null]"));
        rechazar(VALIDO.replace("\"imprescindibles\":[]","\"imprescindibles\":null"));
        rechazar(VALIDO.replace("\"imprescindibles\":[]","\"imprescindibles\":[1.5]"));
    }
    private void rechazar(String cuerpo) throws Exception {
        mvc.perform(post("/api/asistente/ahorro").contentType("application/json").content(cuerpo)).andExpect(status().isBadRequest());
        verifyNoInteractions(servicio);
    }
}
