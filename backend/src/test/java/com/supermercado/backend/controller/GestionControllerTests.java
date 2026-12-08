package com.supermercado.backend.controller;
import com.supermercado.backend.service.GestionService;
import com.supermercado.backend.model.Producto;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import java.math.BigDecimal;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class GestionControllerTests {
    private GestionService servicio;
    private MockMvc mvc;
    private static final String PRODUCTO = "{\"nombre\":\"Prueba\",\"marca\":\"Sintética\",\"contenido\":100,\"unidadMedida\":\"g\",\"unidadesPack\":1,\"imagenUrl\":\"https://example.com/a.png\"}";
    private static final String PRECIO = "{\"tiendaId\":1,\"precio\":2.50,\"fechaConsulta\":\"2026-11-06\",\"codigoPostal\":\"41010\",\"fuenteUrl\":\"https://example.com\",\"multiploCompra\":1}";
    @BeforeEach void preparar() {
        servicio = mock(GestionService.class); var validador = new LocalValidatorFactoryBean(); validador.afterPropertiesSet();
        mvc = MockMvcBuilders.standaloneSetup(new GestionController(servicio)).setControllerAdvice(new ApiExceptionHandler()).setValidator(validador).build();
    }
    @Test void fichaIndividualTieneVersionYETag() throws Exception {
        when(servicio.producto(1)).thenReturn(new Producto(1L,"P","M",BigDecimal.ONE,"g",1,null,null,2));
        mvc.perform(get("/api/productos/1")).andExpect(status().isOk()).andExpect(header().string("ETag","\"2\"")).andExpect(jsonPath("$.version").value(2));
    }
    @ParameterizedTest @ValueSource(strings={"javascript:alert(1)","https://","https://user:clave@example.com/x","file:///etc/passwd","https://example.com/a b"})
    void rechazaImagenesPeligrosasOInvalidas(String url) throws Exception {
        mvc.perform(post("/api/productos").principal(() -> "admin").contentType("application/json").content(PRODUCTO.replace("https://example.com/a.png",url))).andExpect(status().isBadRequest());
        verifyNoInteractions(servicio);
    }
    @ParameterizedTest @ValueSource(strings={"0","1.5","1.0","\"1\"","2147483648"})
    void packsNoSeTruncanNiSuperanElEnteroDeMySql(String n) throws Exception {
        mvc.perform(post("/api/productos").principal(() -> "admin").contentType("application/json").content(PRODUCTO.replace("\"unidadesPack\":1","\"unidadesPack\":"+n))).andExpect(status().isBadRequest());
        verifyNoInteractions(servicio);
    }
    @ParameterizedTest @ValueSource(strings={"0","-1","0.001","1000000","2.555"})
    void precioRespetaLimitesYPrecision(String n) throws Exception {
        mvc.perform(post("/api/productos/1/precios").principal(() -> "admin").contentType("application/json").content(PRECIO.replace("2.50",n))).andExpect(status().isBadRequest());
        verifyNoInteractions(servicio);
    }
    @Test void deleteExigeVersionFuerteValida() throws Exception {
        for (String version : new String[]{"*","1","W/\"1\"","\"-1\"","\"9999999999999999999\""}) {
            mvc.perform(delete("/api/productos/1").principal(() -> "admin").header("If-Match",version)).andExpect(status().isBadRequest());
        }
        mvc.perform(delete("/api/productos/1").principal(() -> "admin")).andExpect(status().isBadRequest());
        verifyNoInteractions(servicio);
        mvc.perform(delete("/api/productos/1").principal(() -> "admin").header("If-Match","\"2\"")).andExpect(status().isNoContent());
        verify(servicio).eliminarProducto(1,2,"admin");
    }
}
