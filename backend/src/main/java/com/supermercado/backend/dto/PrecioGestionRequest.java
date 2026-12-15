package com.supermercado.backend.dto;
import jakarta.validation.constraints.*;
import com.supermercado.backend.validation.UrlHttp;
import tools.jackson.databind.annotation.JsonDeserialize;
import java.math.BigDecimal;
import java.time.LocalDate;

public record PrecioGestionRequest(
    @NotNull @Positive @JsonDeserialize(using=EnteroJsonDeserializer.class) Long tiendaId,
    @NotNull @DecimalMin("0.01") @DecimalMax("999999.99") @Digits(integer=6,fraction=2) BigDecimal precio,
    @NotNull LocalDate fechaConsulta,
    // Campo opcional de clientes anteriores. No determina los precios.
        @Pattern(regexp="(0[1-9]|[1-4][0-9]|5[0-2])[0-9]{3}") String codigoPostal,
    @NotBlank @UrlHttp @Size(max=500) String fuenteUrl,
    @NotNull @Min(1) @Max(999) @JsonDeserialize(using=EnteroJsonDeserializer.class) Long multiploCompra,
    @PositiveOrZero @JsonDeserialize(using=EnteroJsonDeserializer.class) Long version
) {
    public PrecioGestionRequest {
        codigoPostal = codigoPostal == null ? null : codigoPostal.strip();
        fuenteUrl = fuenteUrl == null ? null : fuenteUrl.strip();
    }
}
