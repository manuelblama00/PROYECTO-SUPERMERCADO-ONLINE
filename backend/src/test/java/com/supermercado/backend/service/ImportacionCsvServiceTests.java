package com.supermercado.backend.service;
import com.supermercado.backend.dao.*;
import com.supermercado.backend.exception.CsvException;
import org.junit.jupiter.api.*;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ImportacionCsvServiceTests {
    private LocalValidatorFactoryBean validador;
    private ImportacionCsvService servicio;
    private ImportacionCsvDao datos;
    private final ArchivoCsvDao archivos=new ArchivoCsvDao();
    @BeforeEach void preparar() {
        validador=new LocalValidatorFactoryBean(); validador.afterPropertiesSet(); datos=mock(ImportacionCsvDao.class);
        servicio=new ImportacionCsvService(archivos,datos,validador);
    }
    @AfterEach void cerrar() { validador.close(); }
    private String fila() { return "Producto;Marca;100,125;g;1;;;Mercadona;1,25;2026-11-06;01001;https://example.com;1\n"; }
    private String texto(String fila) { return String.join(";",ArchivoCsvDao.CABECERAS)+"\n"+fila; }
    private MockMultipartFile archivo(String texto) { return new MockMultipartFile("archivo","datos.csv","text/csv",texto.getBytes(StandardCharsets.UTF_8)); }
    @Test void reutilizaValidacionesDelCrudYConservaDecimalesYCodigos() {
        String contenido=texto(fila()); var lote=servicio.validar(archivos.leer("datos.csv",new ByteArrayInputStream(contenido.getBytes(StandardCharsets.UTF_8))));
        assertEquals(0,lote.numeroErrores()); assertEquals("100.125",lote.validas().getFirst().producto().contenido().toPlainString());
        assertEquals("1.25",lote.validas().getFirst().precio().precio().toPlainString()); assertEquals("01001",lote.validas().getFirst().precio().codigoPostal());
    }
    @Test void variasFilasInvalidasProducenRevisionSinAccesoAMySqlYDetallesLimitados() throws Exception {
        String mala=fila().replace(";1,25;",";-1;").replace(";01001;",";53000;");
        var resultado=servicio.revisar(archivo(texto(mala.repeat(40))));
        assertFalse(resultado.valido()); assertTrue(resultado.erroresTruncados()); assertEquals(50,resultado.errores().size()); verifyNoInteractions(datos);
    }
    @Test void confirmacionRechazaHuellaYValidacionAntesDeEscribir() {
        String contenido=texto(fila());
        assertEquals(400,assertThrows(CsvException.class,() -> servicio.importar(archivo(contenido),"0".repeat(64),"admin-test")).getEstado());
        String mala=texto(fila().replace(";2026-11-06;",";2999-01-01;"));
        String huella=ArchivoCsvDao.huella(mala.getBytes(StandardCharsets.UTF_8));
        assertEquals(400,assertThrows(CsvException.class,() -> servicio.importar(archivo(mala),huella,"admin-test")).getEstado()); verifyNoInteractions(datos);
    }
    @Test void rechazaTiposFraccionariosUrlsPeligrosasYFechasImposibles() throws Exception {
        for (String fila : new String[]{fila().replace(";g;1;",";g;1.5;"),fila().replace("https://example.com","javascript:alert(1)"),
            fila().replace("2026-11-06","2026-02-30"),fila().replace(";1,25;",";1e3;"),fila().replace(";100,125;",";"+"9".repeat(1000)+";")}) {
            assertFalse(servicio.revisar(archivo(texto(fila))).valido());
        }
        verifyNoInteractions(datos);
    }
}
