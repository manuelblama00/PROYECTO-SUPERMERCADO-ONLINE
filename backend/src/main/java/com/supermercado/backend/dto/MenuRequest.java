package com.supermercado.backend.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record MenuRequest(
        @Min(1) @Max(6) int personas,
        @NotNull @DecimalMin("0.01") @Digits(integer=7, fraction=2) BigDecimal presupuesto,
        @NotNull @Pattern(regexp="Comparar las tres|Mercadona|DIA|El Corte Inglés") String cadena,
        @NotNull Boolean usarIa, boolean consentimiento,
        @Min(0) @Max(5) int semanaLocal,
        @Size(max=7) java.util.List<@NotNull @Pattern(regexp="Placa|Horno|Frigorífico|Freidora de aire|Batidora|Microondas|Robot de cocina") String> electrodomesticos) {
    public MenuRequest(int personas, BigDecimal presupuesto, String cadena, Boolean usarIa, boolean consentimiento, int semanaLocal) {
        this(personas, presupuesto, cadena, usarIa, consentimiento, semanaLocal, null);
    }

    public MenuRequest(int personas, BigDecimal presupuesto, String cadena, Boolean usarIa, boolean consentimiento) {
        this(personas, presupuesto, cadena, usarIa, consentimiento, 0);
    }
}
