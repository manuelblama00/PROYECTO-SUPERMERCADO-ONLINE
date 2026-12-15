package com.supermercado.backend.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

public record ComparacionRequest(
        @NotNull @DecimalMin("0.01") @DecimalMax("9999999.99")
        @Digits(integer = 7, fraction = 2) BigDecimal presupuesto,
        // Campo opcional de clientes anteriores. No determina los precios.
        @Pattern(regexp = "(0[1-9]|[1-4][0-9]|5[0-2])[0-9]{3}") String codigoPostal,
        @NotEmpty @Size(max = 100) List<@NotNull @Valid ProductoCestaRequest> productos) {

    public ComparacionRequest {
        codigoPostal = codigoPostal == null ? null : codigoPostal.strip();
    }
}
