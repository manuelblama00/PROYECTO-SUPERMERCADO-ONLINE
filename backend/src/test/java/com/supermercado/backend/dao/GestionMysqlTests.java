package com.supermercado.backend.dao;
import com.supermercado.backend.config.CatalogoInicializador;
import com.supermercado.backend.dto.*;
import com.supermercado.backend.exception.GestionException;
import com.supermercado.backend.service.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import tools.jackson.databind.json.JsonMapper;
import java.math.BigDecimal;
import java.sql.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named="COMPARACION_TEST_DB_URL",matches=".+")
class GestionMysqlTests {
    // Aislar el CRUD sobre la muestra SQL. Los seis lotes se prueban en ImportacionCsvMysqlTests.
    private final ImportacionCsvService sinLotes = org.mockito.Mockito.mock(ImportacionCsvService.class);
    private String esquema;
    private DriverManagerDataSource fuente;
    private GestionDao dao;
    @BeforeEach void preparar() throws Exception {
        esquema = "super_gestion_test_"+UUID.randomUUID().toString().replace("-","");
        try (var c = admin(); var q = c.createStatement()) { q.execute("CREATE DATABASE `"+esquema+"` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci"); }
        fuente = new DriverManagerDataSource(System.getenv("COMPARACION_TEST_DB_URL")+esquema,System.getenv("DB_USER"),System.getenv("DB_PASSWORD"));
        dao = new GestionDao(fuente,JsonMapper.builder().build());
    }
    @AfterEach void cerrar() throws Exception {
        if (esquema != null && esquema.matches("super_gestion_test_[a-f0-9]{32}")) {
            try (var c = admin(); var q = c.createStatement()) { q.execute("DROP DATABASE IF EXISTS `"+esquema+"`"); }
        }
    }
    @Test void categoriasPersistenYRechazanValoresDesconocidos() throws Exception {
        iniciar();
        var catalogo = new ProductoDao(fuente);
        assertEquals(11, catalogo.categorias().size());
        assertEquals(20, numero("SELECT COUNT(*) FROM producto WHERE categoria IS NOT NULL"));
        var p = catalogo.listar().getFirst();
        var cambio = new ProductoGestionRequest(p.nombre(),p.marca(),p.contenido(),p.unidadMedida(),
                (long)p.unidadesPack(),p.ean(),p.imagenUrl(),p.version(),"Despensa");
        var guardado = dao.guardarProducto(p.id(), cambio, "prueba");
        iniciar();
        assertEquals("Despensa",dao.producto(p.id()).categoria());
        var invalido = new ProductoGestionRequest(p.nombre(),p.marca(),p.contenido(),p.unidadMedida(),
                (long)p.unidadesPack(),p.ean(),p.imagenUrl(),guardado.version(),"Inventada");
        assertThrows(GestionException.class, () -> dao.guardarProducto(p.id(), invalido, "prueba"));
        assertEquals(56, numero("SELECT COUNT(*) FROM precio_producto"));
    }

    @Test void inicializaBaseNuevaYRepeticionesConservanTodasLasEdiciones() throws Exception {
        iniciar(); assertEquals(20,numero("SELECT COUNT(*) FROM producto")); assertEquals(56,numero("SELECT COUNT(*) FROM precio_producto"));
        sql("UPDATE producto SET imagen_url='https://example.com/editada.png',nombre='Nombre corregido' WHERE id=1");
        sql("UPDATE precio_producto SET precio=8.88,multiplo_compra=3 WHERE id=1");
        sql("UPDATE precio_producto SET multiplo_compra=2 WHERE multiplo_compra=6");
        iniciar(); assertEquals(1,numero("SELECT COUNT(*) FROM producto WHERE nombre='Nombre corregido' AND imagen_url='https://example.com/editada.png'"));
        assertEquals(1,numero("SELECT COUNT(*) FROM precio_producto WHERE id=1 AND precio=8.88 AND multiplo_compra=3"));
        assertEquals(0,numero("SELECT COUNT(*) FROM precio_producto WHERE multiplo_compra=6"));
    }
    @Test void reinicioParcialContinuaLaCargaSinDuplicar() throws Exception {
        var interrumpida = new CatalogoInicializador(fuente, sinLotes) {
            @Override protected void ejecutarScript(Connection c,String nombre) throws Exception {
                super.ejecutarScript(c,nombre);
                if (nombre.equals("03_datos_productos.sql")) throw new IllegalStateException("Interrupción sintética tras confirmar el script");
            }
        };
        assertThrows(IllegalStateException.class,interrumpida::inicializar);
        iniciar(); assertEquals(20,numero("SELECT COUNT(*) FROM producto")); assertEquals(56,numero("SELECT COUNT(*) FROM precio_producto"));
    }
    @Test void dosArranquesConcurrentesSeSerializan() throws Exception {
        try (var ejecutor = Executors.newFixedThreadPool(2)) {
            var uno = ejecutor.submit(() -> { iniciar(); return true; }); var dos = ejecutor.submit(() -> { iniciar(); return true; });
            assertTrue(uno.get(45,TimeUnit.SECONDS)); assertTrue(dos.get(45,TimeUnit.SECONDS));
        }
        assertEquals(20,numero("SELECT COUNT(*) FROM producto")); assertEquals(56,numero("SELECT COUNT(*) FROM precio_producto"));
    }
    @Test void baseExistenteNoRecibeDatosDeEjemploYDetectaDuplicadosSinBorrarlos() throws Exception {
        estructura(); sql("INSERT INTO producto (nombre,marca,contenido,unidad_medida,unidades_pack) VALUES ('Previo','Prueba',100,'g',1),('Previo','Prueba',100,'g',1)");
        assertThrows(SQLException.class,this::iniciar); assertEquals(2,numero("SELECT COUNT(*) FROM producto"));
        sql("UPDATE producto SET nombre='Otro' WHERE id=2"); iniciar(); assertEquals(2,numero("SELECT COUNT(*) FROM producto")); assertEquals(0,numero("SELECT COUNT(*) FROM precio_producto"));
    }
    @Test void productosCrudVersionIdentidadEanYAuditoria() throws Exception {
        iniciar(); var p = dao.guardarProducto(null,producto("Nuevo",null,null),"admin-test");
        assertEquals(0,p.version()); assertEquals(p,dao.producto(p.id()));
        assertThrows(SQLException.class,() -> dao.guardarProducto(null,producto("Nuevo",null,null),"admin-test"));
        var editado = dao.guardarProducto(p.id(),producto("Corregido",0L,"12345678"),"admin-test"); assertEquals(1,editado.version());
        assertThrows(SQLException.class,() -> dao.guardarProducto(null,producto("Distinto",null,"12345678"),"admin-test"));
        assertEquals(409,assertThrows(GestionException.class,() -> dao.guardarProducto(p.id(),producto("Perdida",0L,null),"otro")).getEstado());
        assertEquals(400,assertThrows(GestionException.class,() -> dao.guardarProducto(p.id(),producto("Sin versión",null,null),"otro")).getEstado());
        assertEquals(409,assertThrows(GestionException.class,() -> dao.eliminarProducto(p.id(),0,"otro")).getEstado());
        dao.eliminarProducto(p.id(),1,"admin-test");
        assertEquals(404,assertThrows(GestionException.class,() -> dao.producto(p.id())).getEstado());
        assertEquals(3,numero("SELECT COUNT(*) FROM cambio_catalogo"));
        assertEquals(1,numero("SELECT COUNT(*) FROM cambio_catalogo WHERE accion='ELIMINAR' AND anterior IS NOT NULL AND posterior IS NULL"));
        assertEquals(3,((List<?>)dao.cambios(0,25).get("elementos")).size());
    }
    @Test void preciosImpidenEliminarProductoOCambiarFormato() throws Exception {
        iniciar(); var p = dao.producto(1);
        assertEquals(409,assertThrows(GestionException.class,() -> dao.eliminarProducto(1,0,"admin-test")).getEstado());
        var cambio = new ProductoGestionRequest(p.nombre(),p.marca(),p.contenido().add(BigDecimal.ONE),p.unidadMedida(),(long)p.unidadesPack(),p.ean(),p.imagenUrl(),0L);
        assertEquals(409,assertThrows(GestionException.class,() -> dao.guardarProducto(1L,cambio,"admin-test")).getEstado());
        var nombre = new ProductoGestionRequest("Corrección",p.marca(),p.contenido(),p.unidadMedida(),(long)p.unidadesPack(),p.ean(),p.imagenUrl(),0L);
        assertEquals("Corrección",dao.guardarProducto(1L,nombre,"admin-test").nombre());
    }
    @Test void preciosCrudConservaIdentidadYLaComparacionRecuperaLaObservacionAnterior() throws Exception {
        iniciar(); var p = dao.guardarProducto(null,producto("Con precios",null,null),"admin-test");
        var uno = dao.guardarPrecio(null,p.id(),precio(1,"2.00",LocalDate.of(2026,11,1),null),"admin-test");
        var dos = dao.guardarPrecio(null,p.id(),precio(1,"3.00",LocalDate.of(2026,11,2),null),"admin-test");
        assertThrows(GestionException.class,() -> dao.guardarPrecio(null,p.id(),precio(1,"3.00",LocalDate.of(2026,11,2),null),"admin-test"));
        assertEquals(2,dao.precios(p.id()).size()); assertEquals(new BigDecimal("3.00"),total(p.id()));
        var corregido = dao.guardarPrecio(dos.id(),null,precio(1,"4.00",LocalDate.of(2026,11,2),0L),"admin-test");
        assertEquals(new BigDecimal("4.00"),total(p.id())); assertEquals(1,corregido.version());
        assertEquals(409,assertThrows(GestionException.class,() -> dao.guardarPrecio(dos.id(),null,precio(2,"4.00",LocalDate.of(2026,11,2),1L),"admin-test")).getEstado());
        assertEquals(409,assertThrows(GestionException.class,() -> dao.eliminarPrecio(dos.id(),0,"admin-test")).getEstado());
        dao.eliminarPrecio(dos.id(),1,"admin-test"); assertEquals(new BigDecimal("2.00"),total(p.id()));
        dao.eliminarPrecio(uno.id(),0,"admin-test"); assertNull(total(p.id()));
        assertEquals(404,assertThrows(GestionException.class,() -> dao.guardarPrecio(null,999999L,precio(1,"1.00",LocalDate.of(2026,11,2),null),"admin-test")).getEstado());
        assertEquals(404,assertThrows(GestionException.class,() -> dao.guardarPrecio(null,p.id(),precio(99999,"1.00",LocalDate.of(2026,11,2),null),"admin-test")).getEstado());
    }
    @Test void falloDeAuditoriaRevierteCreacionEdicionYBorrado() throws Exception {
        iniciar(); var p = dao.guardarProducto(null,producto("Atómico",null,null),"admin-test");
        var precio = dao.guardarPrecio(null,p.id(),precio(1,"2.00",LocalDate.of(2026,11,1),null),"admin-test");
        sql("CREATE TRIGGER impedir_auditoria BEFORE INSERT ON cambio_catalogo FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Fallo sintético de auditoría'");
        assertThrows(SQLException.class,() -> dao.guardarProducto(null,producto("No debe existir",null,null),"admin-test"));
        assertEquals(0,numero("SELECT COUNT(*) FROM producto WHERE nombre='No debe existir'"));
        assertThrows(SQLException.class,() -> dao.guardarPrecio(precio.id(),null,precio(1,"9.99",LocalDate.of(2026,11,1),0L),"admin-test"));
        assertEquals(new BigDecimal("2.00"),total(p.id()));
        assertThrows(SQLException.class,() -> dao.eliminarPrecio(precio.id(),0,"admin-test")); assertEquals(1,dao.precios(p.id()).size());
    }
    @Test void dosEdicionesConcurrentesNoSeSobrescriben() throws Exception {
        iniciar(); var p = dao.guardarProducto(null,producto("Concurrente",null,null),"admin-test");
        try (var ejecutor = Executors.newFixedThreadPool(2)) {
            var uno = ejecutor.submit(() -> editarConVersion(p.id(),"Edición A"));
            var dos = ejecutor.submit(() -> editarConVersion(p.id(),"Edición B"));
            var resultados = List.of(uno.get(10,TimeUnit.SECONDS),dos.get(10,TimeUnit.SECONDS));
            assertTrue(resultados.contains(200)); assertTrue(resultados.contains(409));
        }
        assertEquals(1,dao.producto(p.id()).version()); assertEquals(2,numero("SELECT COUNT(*) FROM cambio_catalogo"));
    }
    @Test void fechaFuturaYLimitesDePaginacionSeRechazan() throws Exception {
        iniciar(); var s = new GestionService(dao);
        assertEquals(400,assertThrows(GestionException.class,() -> s.guardarPrecio(null,1L,precio(1,"1.00",LocalDate.now(ZoneId.of("Europe/Madrid")).plusDays(1),null),"admin-test")).getEstado());
        assertThrows(GestionException.class,() -> dao.cambios(-1,25)); assertThrows(GestionException.class,() -> dao.cambios(0,101));
        assertEquals(0,numero("SELECT COUNT(*) FROM cambio_catalogo"));
    }
    private int editarConVersion(long id,String nombre) throws SQLException {
        try { dao.guardarProducto(id,producto(nombre,0L,null),"admin-test"); return 200; }
        catch (GestionException ex) { return ex.getEstado(); }
    }
    private BigDecimal total(long id) throws SQLException {
        return new ComparacionService(new ComparacionDao(fuente)).comparar(new ComparacionRequest(new BigDecimal("99.00"),"41010",List.of(new ProductoCestaRequest(id,1L))))
            .stream().filter(r -> r.supermercado().equals("Mercadona")).findFirst().orElseThrow().total();
    }
    private ProductoGestionRequest producto(String nombre,Long version,String ean) {
        return new ProductoGestionRequest(nombre,"Sintética",new BigDecimal("100"),"g",1L,ean,null,version);
    }
    private PrecioGestionRequest precio(long tienda,String importe,LocalDate fecha,Long version) {
        return new PrecioGestionRequest(tienda,new BigDecimal(importe),fecha,"41010","https://example.com",1L,version);
    }
    private void iniciar() throws Exception { new CatalogoInicializador(fuente, sinLotes).inicializar(); }
    private void estructura() throws Exception {
        var inicializador = new CatalogoInicializador(fuente, sinLotes) {
            public void estructura() throws Exception {
                try (var c = fuente.getConnection()) { ejecutarScript(c,"schema.sql"); ejecutarScript(c,"01_tiendas_y_precios.sql"); ejecutarScript(c,"02_imagen_producto.sql"); }
            }
        }; inicializador.estructura();
    }
    private void sql(String texto) throws SQLException { try (var c = fuente.getConnection(); var q = c.createStatement()) { q.execute(texto); } }
    private int numero(String texto) throws SQLException { try (var c = fuente.getConnection(); var q = c.createStatement(); var r = q.executeQuery(texto)) { r.next(); return r.getInt(1); } }
    private Connection admin() throws SQLException { return DriverManager.getConnection(System.getenv("COMPARACION_TEST_DB_URL"),System.getenv("DB_USER"),System.getenv("DB_PASSWORD")); }
}
