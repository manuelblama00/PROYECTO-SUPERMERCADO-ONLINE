package com.supermercado.backend.dao;

import com.supermercado.backend.config.CatalogoInicializador;
import com.supermercado.backend.dto.*;
import com.supermercado.backend.exception.CsvException;
import com.supermercado.backend.service.ImportacionCsvService;
import com.supermercado.backend.service.MenuService;
import com.supermercado.backend.service.ComparacionService;
import com.supermercado.backend.client.AsistenteIaClient;
import static org.mockito.Mockito.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.jdbc.datasource.*;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import tools.jackson.databind.json.JsonMapper;
import javax.sql.DataSource;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named="COMPARACION_TEST_DB_URL",matches=".+")
class ImportacionCsvMysqlTests {
    private String esquema;
    private DriverManagerDataSource fuente;
    private GestionDao gestion;
    private ImportacionCsvService servicio;
    private LocalValidatorFactoryBean validador;
    @BeforeEach void preparar() throws Exception {
        esquema="super_csv_test_"+UUID.randomUUID().toString().replace("-","");
        try (var c=admin();var q=c.createStatement()) { q.execute("CREATE DATABASE `"+esquema+"` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci"); }
        fuente=new DriverManagerDataSource(System.getenv("COMPARACION_TEST_DB_URL")+esquema,System.getenv("DB_USER"),System.getenv("DB_PASSWORD"));
        // Las pruebas del importador parten de los SQL antiguos, sin lotes precargados.
        new CatalogoInicializador(fuente, mock(ImportacionCsvService.class)).inicializar();
        gestion=new GestionDao(fuente,JsonMapper.builder().build());
        validador=new LocalValidatorFactoryBean(); validador.afterPropertiesSet(); servicio=servicio(fuente);
    }
    private ImportacionCsvService servicio(DataSource ds) { return new ImportacionCsvService(new ArchivoCsvDao(),new ImportacionCsvDao(ds,gestion),validador); }
    @AfterEach void cerrar() throws Exception {
        if (validador!=null) validador.close();
        if (esquema!=null && esquema.matches("super_csv_test_[a-f0-9]{32}")) {
            try (var c=admin();var q=c.createStatement()) { q.execute("DROP DATABASE IF EXISTS `"+esquema+"`"); }
        }
    }
    private String fila(String nombre,String tienda,String precio,String fecha) {
        return nombre+";Marca CSV;100;g;1;;;"+tienda+";"+precio+";"+fecha+";41010;https://example.com/precio;1\n";
    }
    private String csv(String... filas) { return String.join(";",ArchivoCsvDao.CABECERAS)+"\n"+String.join("",filas); }
    private MockMultipartFile archivo(String s) { return new MockMultipartFile("archivo","datos.csv","text/csv",s.getBytes(StandardCharsets.UTF_8)); }
    private com.supermercado.backend.dto.CsvDatos.Recibo importar(String s) throws Exception { return servicio.importar(archivo(s),ArchivoCsvDao.huella(s.getBytes(StandardCharsets.UTF_8)),"admin-test"); }
    @Test void completaMuestraYReiniciaSinPerderCambios() throws Exception {
        // Simular el estado de la versión anterior, sin la marca de los seis CSV.
        sql("DELETE FROM inicializacion_catalogo WHERE operacion='catalogo_csv_v1'");
        sql("UPDATE precio_producto SET precio=8.88 WHERE id=1");
        var arranque = new CatalogoInicializador(fuente, servicio);
        arranque.inicializar();
        assertEquals(200, numero("SELECT COUNT(*) FROM producto"));
        assertEquals(596, numero("SELECT COUNT(*) FROM precio_producto"));
        assertEquals(1, numero("SELECT COUNT(*) FROM precio_producto WHERE id=1 AND precio=8.88"));
        assertEquals(6, numero("SELECT COUNT(*) FROM importacion_csv"));
        sql("UPDATE precio_producto SET precio=7.77 ORDER BY id DESC LIMIT 1");
        sql("DELETE FROM inicializacion_catalogo WHERE operacion='catalogo_csv_v1'");
        arranque.inicializar();
        arranque.inicializar();
        assertEquals(6, numero("SELECT COUNT(*) FROM importacion_csv"));
        assertEquals(596, numero("SELECT COUNT(*) FROM precio_producto"));
        assertEquals(1, numero("SELECT COUNT(*) FROM precio_producto WHERE precio=7.77 AND id=(SELECT MAX(id) FROM precio_producto)"));
    }

    @Test void reanudaUnaCargaAntiguaParcialYPlanificaConYSinIa() throws Exception {
        sql("DELETE FROM inicializacion_catalogo WHERE operacion='catalogo_csv_v1'");
        sql("UPDATE inicializacion_catalogo SET operacion='modo_existente' WHERE operacion='modo_ejemplo'");
        var fallo = spy(servicio);
        doThrow(new SQLException("Interrupción de prueba")).when(fallo).importarInicial(endsWith("basicos.csv"), any());
        assertThrows(SQLException.class, () -> new CatalogoInicializador(fuente, fallo).inicializar());
        assertEquals(3, numero("SELECT COUNT(*) FROM importacion_csv"));
        assertEquals(154, numero("SELECT COUNT(*) FROM producto"));
        new CatalogoInicializador(fuente, servicio).inicializar();
        assertEquals(6, numero("SELECT COUNT(*) FROM importacion_csv"));
        assertEquals(200, numero("SELECT COUNT(*) FROM producto"));
        var menus = new MenuService(new ProductoDao(fuente),
                new ComparacionService(new ComparacionDao(fuente)), null);
        var semana = menus.generar(new MenuRequest(2, new BigDecimal("60"), "Comparar las tres", false, false));
        assertEquals(58, semana.disponibles());
        assertTrue(semana.dentroPresupuesto());
        var economica = menus.generar(new MenuRequest(2, new BigDecimal("15"), "Comparar las tres", false, false));
        assertTrue(economica.ajustado() && economica.dentroPresupuesto());
        assertTrue(economica.precios().getFirst().total().compareTo(new BigDecimal("15")) <= 0);
        var ia = mock(AsistenteIaClient.class);
        when(ia.elegirMenu(anyMap())).thenReturn(JsonMapper.builder().build()
                .readTree("{\"dias\":[\"r0\",\"r1\",\"r2\",\"r3\",\"r4\",\"r5\",\"r6\"]}"));
        var conIa = new MenuService(new ProductoDao(fuente), new ComparacionService(new ComparacionDao(fuente)), ia);
        var limite = semana.precios().getFirst().total().subtract(new BigDecimal("0.01"));
        var ajustada = conIa.generar(new MenuRequest(2, limite, "Comparar las tres", true, true));
        assertTrue(ajustada.conIa() && ajustada.ajustado() && ajustada.dentroPresupuesto());
        assertEquals(7, new HashSet<>(ajustada.dias()).size());
        verify(ia, only()).elegirMenu(anyMap());
        var cocina = menus.generar(new MenuRequest(3, BigDecimal.TEN, "DIA", false, false, 0, List.of("Microondas")));
        assertEquals(7, cocina.dias().size());
        assertTrue(cocina.dias().stream().allMatch(d -> List.of("Microondas").containsAll(d.electrodomesticos())));
        assertEquals("DIA", cocina.cadenaReferencia());
    }

    @Test void importaCategoriaSinCodigoPostal() throws Exception {
        String lote = csv(fila("General", "Mercadona", "1.25", "2026-11-06"))
                .replace("codigo_postal", "categoria").replace("41010", "Bebidas");
        assertEquals(1, importar(lote).preciosCreados());
        assertEquals(1, numero("SELECT COUNT(*) FROM producto WHERE nombre='General' AND categoria='Bebidas'"));
    }

    @Test void revisaSinEscribirYConfirmaUnProductoDosPreciosYAuditoria() throws Exception {
        String s=csv(fila("Producto CSV","Mercadona","1,25","2026-11-06"),fila("Producto CSV","DIA","1,35","2026-11-06"));
        var revision=servicio.revisar(archivo(s)); assertTrue(revision.valido()); assertEquals(1,revision.productosNuevos()); assertEquals(2,revision.preciosNuevos());
        assertEquals(20,numero("SELECT COUNT(*) FROM producto")); assertEquals(0,numero("SELECT COUNT(*) FROM cambio_catalogo")); assertEquals(0,numero("SELECT COUNT(*) FROM importacion_csv"));
        var r=importar(s); assertFalse(r.repetido()); assertEquals(1,r.productosCreados()); assertEquals(2,r.preciosCreados());
        assertEquals(21,numero("SELECT COUNT(*) FROM producto")); assertEquals(58,numero("SELECT COUNT(*) FROM precio_producto")); assertEquals(4,numero("SELECT COUNT(*) FROM cambio_catalogo"));
        assertEquals(1,numero("SELECT COUNT(*) FROM cambio_catalogo WHERE entidad='importacion' AND usuario='admin-test'"));
    }
    @Test void reintentoYReinicioNoDuplicanNiRestauranCorreccionesOBorrados() throws Exception {
        String s=csv(fila("No restaurar","Mercadona","1.25","2026-11-06")); var primero=importar(s);
        int id=numero("SELECT id FROM producto WHERE nombre='No restaurar'");
        sql("UPDATE precio_producto SET precio=8.88,version=version+1 WHERE producto_id="+id);
        new CatalogoInicializador(fuente, servicio).inicializar();
        var segundo=importar(s); assertTrue(segundo.repetido()); assertEquals(primero.id(),segundo.id()); assertTrue(servicio.revisar(archivo(s)).yaImportado());
        assertEquals(1,numero("SELECT COUNT(*) FROM precio_producto WHERE producto_id="+id+" AND precio=8.88"));
        sql("DELETE FROM precio_producto WHERE producto_id="+id); sql("DELETE FROM producto WHERE id="+id);
        assertTrue(importar(s).repetido()); assertEquals(0,numero("SELECT COUNT(*) FROM producto WHERE id="+id));
        assertEquals(1,numero("SELECT COUNT(*) FROM importacion_csv"));
    }
    @Test void otraHuellaConDatosIdenticosOmiteYUnaFechaNuevaSeIncorpora() throws Exception {
        String fila=fila("Idéntico","Mercadona","1.25","2026-11-06"); importar(csv(fila));
        var segundo=importar(csv(fila)+"\n"); assertEquals(0,segundo.productosCreados()); assertEquals(0,segundo.preciosCreados()); assertEquals(1,segundo.filasSinCambios());
        var tercero=importar(csv(fila("Idéntico","Mercadona","1.35","2026-11-07"))); assertEquals(0,tercero.productosCreados()); assertEquals(1,tercero.preciosCreados());
        assertEquals(0,numero("SELECT version FROM producto WHERE nombre='Idéntico'"));
    }
    @Test void conflictoTardioFilaInvalidaYTiendaDesconocidaNoCarganNada() throws Exception {
        String original=csv(fila("Previo CSV","Mercadona","1.25","2026-11-06")); importar(original);
        String conflicto=csv(fila("No guardar","DIA","2.00","2026-11-06"),fila("Previo CSV","Mercadona","8.00","2026-11-06"));
        assertFalse(servicio.revisar(archivo(conflicto)).valido());
        assertEquals(409,assertThrows(CsvException.class,() -> importar(conflicto)).getEstado());
        assertEquals(0,numero("SELECT COUNT(*) FROM producto WHERE nombre='No guardar'"));
        String invalido=csv(fila("No guardar","DIA","2.00","2026-11-06"),fila("Malo","Mercadona","-1","2026-11-06"));
        assertEquals(400,assertThrows(CsvException.class,() -> importar(invalido)).getEstado());
        assertFalse(servicio.revisar(archivo(csv(fila("Tienda","No existe","2.00","2026-11-06")))).valido());
        assertEquals(1,numero("SELECT COUNT(*) FROM importacion_csv"));
    }
    @Test void coherenciaInternaRespetaLaColacionDeMySqlYDetectaDuplicados() throws Exception {
        String correcto=csv(fila("Producto Á","Mercadona","1.00","2026-11-06"),fila("producto a","DIA","1.10","2026-11-06"));
        assertEquals(1,servicio.revisar(archivo(correcto)).productosNuevos()); assertEquals(1,importar(correcto).productosCreados());
        String repetido=csv(fila("Otro Á","Mercadona","1.00","2026-11-06"),fila("otro a","mercadona","1.00","2026-11-06"));
        assertFalse(servicio.revisar(archivo(repetido)).valido());
        String distintoEan=csv(fila("A","Mercadona","1.00","2026-11-06").replace(";1;;;",";1;12345678;;"),fila("B","DIA","1.00","2026-11-06").replace(";1;;;",";1;12345678;;"));
        assertFalse(servicio.revisar(archivo(distintoEan)).valido());
        String distintoMetadato=csv(fila("Nuevo","Mercadona","1.00","2026-11-06"),fila("Nuevo","DIA","1.00","2026-11-06").replace(";1;;;",";1;;https://example.com/foto;"));
        assertFalse(servicio.revisar(archivo(distintoMetadato)).valido());
    }
    @Test void conservaMetadatosExistentesYDetectaEanAjeno() throws Exception {
        var p=gestion.guardarProducto(null,new ProductoGestionRequest("Metadatos","Marca CSV",new BigDecimal("100"),"g",1L,null,"https://example.com/original",null),"admin-test");
        String s=csv(fila("Metadatos","DIA","1.25","2026-11-06").replace(";1;;;",";1;12345678;https://example.com/distinta;"));
        var revision=servicio.revisar(archivo(s)); assertTrue(revision.valido()); assertEquals(2,revision.avisos().size()); importar(s);
        assertEquals(0,gestion.producto(p.id()).version()); assertNull(gestion.producto(p.id()).ean()); assertEquals("https://example.com/original",gestion.producto(p.id()).imagenUrl());
        gestion.guardarProducto(null,new ProductoGestionRequest("Propietario","Marca CSV",new BigDecimal("100"),"g",1L,"12345678",null,null),"admin-test");
        assertFalse(servicio.revisar(archivo(s+"\n")).valido());
    }
    @Test void falloAlGuardarReciboRevierteTodasLasAltasYAuditorias() throws Exception {
        sql("CREATE TRIGGER impedir_recibo BEFORE INSERT ON importacion_csv FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Fallo sintético de recibo'");
        assertThrows(SQLException.class,() -> importar(csv(fila("Atómico","Mercadona","1.00","2026-11-06"))));
        assertEquals(20,numero("SELECT COUNT(*) FROM producto")); assertEquals(56,numero("SELECT COUNT(*) FROM precio_producto")); assertEquals(0,numero("SELECT COUNT(*) FROM cambio_catalogo")); assertEquals(0,numero("SELECT COUNT(*) FROM importacion_csv"));
    }
    @Test void falloDeAuditoriaDelLoteTambienRevierteReciboProductosYPrecios() throws Exception {
        sql("CREATE TRIGGER impedir_auditoria_lote BEFORE INSERT ON cambio_catalogo FOR EACH ROW BEGIN IF NEW.entidad='importacion' THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Fallo sintético de auditoría'; END IF; END");
        assertThrows(SQLException.class,() -> importar(csv(fila("Atómico","Mercadona","1.00","2026-11-06"))));
        assertEquals(20,numero("SELECT COUNT(*) FROM producto")); assertEquals(0,numero("SELECT COUNT(*) FROM importacion_csv")); assertEquals(0,numero("SELECT COUNT(*) FROM cambio_catalogo"));
    }
    @Test void otraEdicionTrasRevisarImpideImportarSinSobrescribirla() throws Exception {
        String fila=fila("Cambios","Mercadona","1.25","2026-11-06"); importar(csv(fila)); String otro=csv(fila)+"\n";
        assertTrue(servicio.revisar(archivo(otro)).valido());
        sql("UPDATE precio_producto pp JOIN producto p ON p.id=pp.producto_id SET pp.precio=9.99 WHERE p.nombre='Cambios'");
        assertEquals(409,assertThrows(CsvException.class,() -> importar(otro)).getEstado());
        assertEquals(1,numero("SELECT COUNT(*) FROM precio_producto pp JOIN producto p ON p.id=pp.producto_id WHERE p.nombre='Cambios' AND pp.precio=9.99"));
    }
    @Test void otroLoteActivoSeRechazaYSuBloqueoSeLiberaTrasError() throws Exception {
        String bloqueo="csv:"+ArchivoCsvDao.huella(esquema.getBytes(StandardCharsets.UTF_8)).substring(0,56);
        try (var c=fuente.getConnection();var q=c.prepareStatement("SELECT GET_LOCK(?,0)")) {
            q.setString(1,bloqueo); q.execute();
            assertEquals(409,assertThrows(CsvException.class,() -> importar(csv(fila("Ocupado","Mercadona","1.00","2026-11-06")))).getEstado());
        }
        assertEquals(1,importar(csv(fila("Ocupado","Mercadona","1.00","2026-11-06"))).productosCreados());
    }
    @Test void dosReenviosConcurrentesSoloConfirmanUnLote() throws Exception {
        String s=csv(fila("Concurrente","Mercadona","1.00","2026-11-06"));
        try (var e=Executors.newFixedThreadPool(2)) {
            var inicio=new CountDownLatch(1);
            var uno=e.submit(() -> { inicio.await(); try { return importar(s).repetido() ? 200 : 201; } catch(CsvException ex) { return ex.getEstado(); } });
            var dos=e.submit(() -> { inicio.await(); try { return importar(s).repetido() ? 200 : 201; } catch(CsvException ex) { return ex.getEstado(); } });
            inicio.countDown(); var resultados=List.of(uno.get(10,TimeUnit.SECONDS),dos.get(10,TimeUnit.SECONDS));
            assertTrue(resultados.contains(201)); assertTrue(resultados.contains(200) || resultados.contains(409));
        }
        assertEquals(1,numero("SELECT COUNT(*) FROM importacion_csv")); assertEquals(21,numero("SELECT COUNT(*) FROM producto")); assertTrue(importar(s).repetido());
    }
    @Test void unaEdicionManualNoCambiaElFormatoMientrasSeIncorporaElPrimerPrecio() throws Exception {
        var producto=gestion.guardarProducto(null,new ProductoGestionRequest("Carrera formato","Marca CSV",new BigDecimal("100"),"g",1L,null,null,null),"admin-test");
        var insercion=new CountDownLatch(1); var continuar=new CountDownLatch(1);
        var pausada=new DelegatingDataSource(fuente) {
            @Override public Connection getConnection() throws SQLException {
                var original=fuente.getConnection();
                return (Connection) java.lang.reflect.Proxy.newProxyInstance(Connection.class.getClassLoader(),new Class<?>[]{Connection.class},(proxy,metodo,args) -> {
                    if (metodo.getName().equals("prepareStatement") && args[0].toString().startsWith("INSERT INTO precio_producto")) {
                        insercion.countDown();
                        if (!continuar.await(8,TimeUnit.SECONDS)) throw new SQLException("Tiempo de prueba agotado");
                    }
                    try { return metodo.invoke(original,args); }
                    catch(java.lang.reflect.InvocationTargetException ex) { throw ex.getCause(); }
                });
            }
        };
        String s=csv(fila("Carrera formato","Mercadona","1.00","2026-11-06"));
        try (var ejecutor=Executors.newFixedThreadPool(2)) {
            var lote=ejecutor.submit(() -> servicio(pausada).importar(archivo(s),ArchivoCsvDao.huella(s.getBytes(StandardCharsets.UTF_8)),"admin-test"));
            assertTrue(insercion.await(8,TimeUnit.SECONDS));
            var manual=ejecutor.submit(() -> {
                var cambio=new ProductoGestionRequest(producto.nombre(),producto.marca(),new BigDecimal("200"),"g",1L,null,null,0L);
                try { gestion.guardarProducto(producto.id(),cambio,"otro-admin"); return 200; }
                catch(com.supermercado.backend.exception.GestionException ex) { return ex.getEstado(); }
            });
            try { assertThrows(TimeoutException.class,() -> manual.get(100,TimeUnit.MILLISECONDS)); }
            finally { continuar.countDown(); }
            assertEquals(1,lote.get(10,TimeUnit.SECONDS).preciosCreados()); assertEquals(409,manual.get(10,TimeUnit.SECONDS));
        } finally { continuar.countDown(); }
        assertEquals(0,gestion.producto(producto.id()).contenido().compareTo(new BigDecimal("100")));
    }
    private void sql(String s) throws SQLException { try(var c=fuente.getConnection();var q=c.createStatement()) { q.execute(s); } }
    private int numero(String s) throws SQLException { try(var c=fuente.getConnection();var q=c.createStatement();var r=q.executeQuery(s)) { r.next();return r.getInt(1); } }
    private Connection admin() throws SQLException { return DriverManager.getConnection(System.getenv("COMPARACION_TEST_DB_URL"),System.getenv("DB_USER"),System.getenv("DB_PASSWORD")); }
}
