package com.supermercado.backend.dto;

import java.util.*;

/** Contratos de lectura, revisión y confirmación de CSV-001. */
public final class CsvDatos {
    private CsvDatos() {}
    public record Registro(int numero, Map<String,String> campos) {}
    public record Archivo(String sha256, List<Registro> registros) {}
    public record Fila(int registro, ProductoGestionRequest producto, String supermercado, PrecioGestionRequest precio) {}
    public record Detalle(int registro, String campo, String mensaje) {}
    public record Lote(String sha256, int filas, List<Fila> validas, List<Detalle> errores, int numeroErrores) {}
    public record Revision(boolean valido, String sha256, int filas, int productosNuevos, int preciosNuevos,
            int filasSinCambios, boolean yaImportado, List<Detalle> avisos, List<Detalle> errores, boolean erroresTruncados) {}
    public record Recibo(long id, String sha256, int versionFormato, String usuario, String instante,
            int filas, int productosCreados, int preciosCreados, int filasSinCambios, boolean repetido) {
        public Recibo repeticion() {
            return new Recibo(id,sha256,versionFormato,usuario,instante,filas,productosCreados,preciosCreados,filasSinCambios,true);
        }
    }
    /** Acumula el total, pero limita lo que se retiene y devuelve al navegador. */
    public static final class Detalles {
        private final List<Detalle> elementos = new ArrayList<>();
        private int total;
        public void agregar(int registro,String campo,String mensaje) {
            total++;
            if (elementos.size() < 50) elementos.add(new Detalle(registro,campo,mensaje));
        }
        public int total() { return total; }
        public List<Detalle> lista() { return List.copyOf(elementos); }
        public boolean truncados() { return total > elementos.size(); }
    }
}
