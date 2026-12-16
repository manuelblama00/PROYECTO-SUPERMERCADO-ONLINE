package com.supermercado.backend.config;

import com.supermercado.backend.service.ImportacionCsvService;
import jakarta.annotation.PostConstruct;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.stereotype.Component;
import javax.sql.DataSource;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;

/** Serializa los arranques y recuerda cada operación terminada, incluso tras un fallo. */
@Component
public class CatalogoInicializador {
    private final DataSource fuente;
    private final ImportacionCsvService csv;
    private static final String[] LOTES = {
        "006-catalogo-general/catalogo_general.csv",
        "006-catalogo-general/ampliacion_23.csv",
        "006-catalogo-general/ampliacion_11.csv",
        "009-ingredientes/basicos.csv",
        "011-recetario/ingredientes.csv",
        "012-recetario-ampliado/ampliacion.csv"
    };

    public CatalogoInicializador(DataSource fuente, ImportacionCsvService csv) {
        this.fuente = fuente;
        this.csv = csv;
    }

    @PostConstruct
    public void inicializar() throws Exception {
        try (var c = fuente.getConnection()) {
            c.setAutoCommit(true);
            String base = c.getCatalog();
            if (base == null || !base.matches("[a-zA-Z0-9_]+")) {
                throw new SQLException("Se necesita un nombre de base de datos válido");
            }
            String bloqueo = "catalogo:" + base;
            if (bloqueo.length() > 64) throw new SQLException("Nombre de bloqueo demasiado largo");
            try (var q = c.prepareStatement("SELECT GET_LOCK(?, 60)")) {
                q.setString(1, bloqueo);
                try (var r = q.executeQuery()) {
                    if (!r.next() || r.getInt(1) != 1) throw new SQLException("Otro arranque mantiene el bloqueo del catálogo");
                }
            }
            try {
                ejecutarScript(c, "schema.sql");
                ejecutarScript(c, "01_tiendas_y_precios.sql");
                ejecutarScript(c, "02_imagen_producto.sql");
                ejecutar(c, "CREATE TABLE IF NOT EXISTS inicializacion_catalogo (operacion VARCHAR(100) PRIMARY KEY, completada TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP)");
                // Decisión persistida ANTES de cargar: un reinicio parcial sabe si debe continuar.
                if (!aplicada(c, "modo_ejemplo") && !aplicada(c, "modo_existente")) {
                    try (var q = c.prepareStatement("SELECT COUNT(*) FROM producto"); var r = q.executeQuery()) {
                        r.next(); marcar(c, r.getLong(1) == 0 ? "modo_ejemplo" : "modo_existente");
                    }
                }
                if (aplicada(c, "modo_ejemplo")) {
                    aplicarScript(c, "03_datos_productos.sql");
                    aplicarScript(c, "04_precios_el_corte_ingles.sql");
                }
                aplicarScript(c, "05_condiciones_compra.sql");
                if (!aplicada(c, "06_gestion")) {
                    migrarGestion(c);
                    marcar(c, "06_gestion");
                }
                aplicarScript(c, "07_importacion_csv.sql");
                aplicarScript(c, "08_categorias.sql");
                completarCatalogo(c);
            } finally {
                // Los scripts iniciales pueden abrir transacciones. El cierre nunca devuelve una abierta al pool.
                if (!c.getAutoCommit()) c.rollback();
                try (var q = c.prepareStatement("SELECT RELEASE_LOCK(?)")) {
                    q.setString(1, bloqueo); q.execute();
                }
            }
        }
    }

    private void completarCatalogo(Connection c) throws Exception {
        if (aplicada(c, "catalogo_csv_v1")) return;
        // Una instalación antigua puede tener los SQL originales anteriores al control de arranque.
        if (!aplicada(c, "modo_ejemplo") && !aplicada(c, "ampliar_muestra")) {
            if (!esMuestraAnterior(c)) return;
            marcar(c, "ampliar_muestra");
        }
        // Cada CSV tiene transacción y recibo propios. Tras un corte se recuperan los ya confirmados.
        for (String ruta : LOTES) {
            try (var entrada = new ClassPathResource("catalogo/" + ruta).getInputStream()) {
                csv.importarInicial(ruta, entrada);
            }
        }
        marcar(c, "catalogo_csv_v1");
    }

    private boolean esMuestraAnterior(Connection c) throws SQLException {
        String sql = """
                SELECT COUNT(*) = 20 AND COUNT(DISTINCT CASE WHEN marca IN (
                    'Nocilla','Saimaza','Valor','Nestlé','Estrella Galicia','Puleva','Lotus','Listerine',
                    'Lindt','El Águila','J&B','Coto de Imaz','La Castellana','Coca-Cola','Ybarra',
                    'Font Vella','Fuze Tea','Pringles','Barceló','Johnnie Walker') THEN marca END) = 20
                    AND (SELECT COUNT(*) FROM tienda WHERE nombre IN ('Mercadona','DIA','El Corte Inglés')) = 3
                FROM producto
                """;
        try (var q = c.prepareStatement(sql); var r = q.executeQuery()) {
            return r.next() && r.getBoolean(1);
        }
    }

    private void aplicarScript(Connection c, String nombre) throws Exception {
        if (!aplicada(c, nombre)) {
            ejecutarScript(c, nombre);
            marcar(c, nombre);
        }
    }

    protected void ejecutarScript(Connection c, String nombre) throws Exception {
        String sql;
        try (var entrada = new ClassPathResource("database/" + nombre).getInputStream()) {
            sql = new String(entrada.readAllBytes(), StandardCharsets.UTF_8)
                    .replace("supermercado_inteligente", c.getCatalog());
        }
        try {
            ScriptUtils.executeSqlScript(c, new ByteArrayResource(sql.getBytes(StandardCharsets.UTF_8)));
        } catch (RuntimeException ex) {
            try { ejecutar(c, "ROLLBACK"); } catch (SQLException fallo) { ex.addSuppressed(fallo); }
            throw ex;
        }
    }

    private void migrarGestion(Connection c) throws Exception {
        try (var q = c.prepareStatement("SELECT 1 FROM producto GROUP BY nombre,marca,contenido,unidad_medida,unidades_pack HAVING COUNT(*) > 1 LIMIT 1"); var r = q.executeQuery()) {
            if (r.next()) throw new SQLException("Hay productos con identidad repetida. Resolverlos conservando sus datos antes de habilitar gestión.");
        }
        ejecutarScript(c,"06_gestion.sql");
    }

    private boolean aplicada(Connection c, String nombre) throws SQLException {
        try (var q = c.prepareStatement("SELECT 1 FROM inicializacion_catalogo WHERE operacion=?")) {
            q.setString(1, nombre); try (var r = q.executeQuery()) { return r.next(); }
        }
    }
    private void marcar(Connection c, String nombre) throws SQLException {
        try (var q = c.prepareStatement("INSERT INTO inicializacion_catalogo (operacion) VALUES (?)")) {
            q.setString(1, nombre); q.executeUpdate();
        }
    }
    private void ejecutar(Connection c, String sql) throws SQLException {
        try (var q = c.createStatement()) { q.execute(sql); }
    }
}
