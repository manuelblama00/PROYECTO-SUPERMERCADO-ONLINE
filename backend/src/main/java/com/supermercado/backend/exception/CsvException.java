package com.supermercado.backend.exception;
import com.supermercado.backend.dto.CsvDatos.Detalle;
import java.util.List;
public class CsvException extends RuntimeException {
    private final int estado;
    private final List<Detalle> errores;
    private final boolean truncados;
    public CsvException(int estado,String mensaje) { this(estado,mensaje,List.of(),false); }
    public CsvException(int estado,String mensaje,List<Detalle> errores,boolean truncados) {
        super(mensaje); this.estado=estado; this.errores=List.copyOf(errores); this.truncados=truncados;
    }
    public int getEstado() { return estado; }
    public List<Detalle> getErrores() { return errores; }
    public boolean isTruncados() { return truncados; }
}
