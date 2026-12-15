package com.supermercado.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PrecioCatalogo(long productoId, String supermercado, BigDecimal precio,
                             LocalDate fechaConsulta, String fuenteUrl, int multiploCompra) {}
