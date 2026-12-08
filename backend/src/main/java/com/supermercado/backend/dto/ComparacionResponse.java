package com.supermercado.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ComparacionResponse(String supermercado, BigDecimal total, Boolean superaPresupuesto,
                                 List<Long> productosSinPrecio, List<Incidencia> incidencias,
                                 List<Observacion> observaciones) {
    public record Incidencia(long productoId, String codigo, String mensaje) {
    }

    public record Observacion(long productoId, BigDecimal precioUnitario, long cantidad,
                              BigDecimal subtotal, LocalDate fechaConsulta, String fuenteUrl,
                              int multiploCompra) {
    }
}
