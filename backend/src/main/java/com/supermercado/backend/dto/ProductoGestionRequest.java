package com.supermercado.backend.dto;
import jakarta.validation.constraints.*;
import com.supermercado.backend.validation.UrlHttp;
import tools.jackson.databind.annotation.JsonDeserialize;
import java.math.BigDecimal;

public record ProductoGestionRequest(
    @NotBlank @Size(max=150) String nombre,
    @NotBlank @Size(max=100) String marca,
    @NotNull @DecimalMin("0.001") @Digits(integer=7, fraction=3) BigDecimal contenido,
    @NotBlank @Pattern(regexp="g|ml|ud") String unidadMedida,
    @NotNull @Min(1) @Max(2147483647) @JsonDeserialize(using=EnteroJsonDeserializer.class) Long unidadesPack,
    @Pattern(regexp="(?:[0-9]{8}|[0-9]{13})") String ean,
    @UrlHttp @Size(max=500) String imagenUrl,
    @PositiveOrZero @JsonDeserialize(using=EnteroJsonDeserializer.class) Long version,
    @Size(max=60) String categoria
) {
    public ProductoGestionRequest(String nombre, String marca, BigDecimal contenido, String unidadMedida,
                                  Long unidadesPack, String ean, String imagenUrl, Long version) {
        this(nombre, marca, contenido, unidadMedida, unidadesPack, ean, imagenUrl, version, null);
    }

    public ProductoGestionRequest {
        nombre = nombre == null ? null : nombre.strip();
        marca = marca == null ? null : marca.strip();
        unidadMedida = unidadMedida == null ? null : unidadMedida.strip();
        ean = ean == null || ean.isBlank() ? null : ean.strip();
        imagenUrl = imagenUrl == null || imagenUrl.isBlank() ? null : imagenUrl.strip();
    }
}
