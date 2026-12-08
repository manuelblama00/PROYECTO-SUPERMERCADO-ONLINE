package com.supermercado.backend.dto;
import java.math.BigDecimal;
import java.time.LocalDate;
public record PrecioGestionResponse(long id, long productoId, long tiendaId, String supermercado,
    BigDecimal precio, LocalDate fechaConsulta, String codigoPostal, String fuenteUrl, int multiploCompra, long version) {}
