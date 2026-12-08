package com.supermercado.backend.controller;
import com.supermercado.backend.service.ImportacionCsvService;
import com.supermercado.backend.dto.CsvDatos.*;
import org.junit.jupiter.api.*;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import java.util.List;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ImportacionCsvControllerTests {
    private ImportacionCsvService servicio;
    private MockMvc mvc;
    @BeforeEach void preparar() {
        servicio=mock(ImportacionCsvService.class);
        mvc=MockMvcBuilders.standaloneSetup(new ImportacionCsvController(servicio)).setControllerAdvice(new ApiExceptionHandler()).build();
    }
    private MockMultipartFile archivo(String campo) { return new MockMultipartFile(campo,"a.csv","text/csv",new byte[]{1}); }
    @Test void rechazaArchivoAusenteMultiplesYCampoDesconocido() throws Exception {
        for (var peticion : List.of(multipart("/api/gestion/importaciones/csv/revisar"),
            multipart("/api/gestion/importaciones/csv/revisar").file(archivo("archivo")).file(archivo("archivo")),
            multipart("/api/gestion/importaciones/csv/revisar").file(archivo("otro")),
            multipart("/api/gestion/importaciones/csv/revisar").file(archivo("archivo")).file(archivo("otro")))) {
            mvc.perform(peticion).andExpect(status().isBadRequest());
        }
        verifyNoInteractions(servicio);
    }
    @Test void confirmacionExigeUnaUnicaHuella() throws Exception {
        mvc.perform(multipart("/api/gestion/importaciones/csv").file(archivo("archivo")).principal(() -> "admin")).andExpect(status().isBadRequest());
        mvc.perform(multipart("/api/gestion/importaciones/csv").file(archivo("archivo")).param("sha256","a","b").principal(() -> "admin")).andExpect(status().isBadRequest());
        verifyNoInteractions(servicio);
    }
    @Test void diferenciaCreacionYReciboAnteriorYObtieneUsuarioDeLaSesion() throws Exception {
        var recibo=new Recibo(1,"a".repeat(64),1,"admin","2026-11-06T12:00:00Z",1,1,1,0,false);
        when(servicio.importar(any(),anyString(),anyString())).thenReturn(recibo,recibo.repeticion());
        for (int estado : new int[]{201,200}) {
            mvc.perform(multipart("/api/gestion/importaciones/csv").file(archivo("archivo")).param("sha256","a".repeat(64)).principal(() -> "admin"))
                .andExpect(status().is(estado)).andExpect(jsonPath("$.id").value(1));
        }
        verify(servicio,times(2)).importar(any(),eq("a".repeat(64)),eq("admin"));
    }
    @Test void revisionInvalidaDevuelveDetallesSinConfirmar() throws Exception {
        when(servicio.revisar(any())).thenReturn(new Revision(false,"a".repeat(64),1,0,0,0,false,List.of(),List.of(new Detalle(1,"precio","No válido")),false));
        mvc.perform(multipart("/api/gestion/importaciones/csv/revisar").file(archivo("archivo")))
            .andExpect(status().isOk()).andExpect(jsonPath("$.valido").value(false)).andExpect(jsonPath("$.errores[0].registro").value(1));
        verify(servicio,never()).importar(any(),anyString(),anyString());
    }
}
