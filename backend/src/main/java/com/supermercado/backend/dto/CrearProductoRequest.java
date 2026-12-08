package com.supermercado.backend.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** DTO histórico de la primera alta. La gestión actual utiliza ProductoGestionRequest. */
@Deprecated
public record CrearProductoRequest(
        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 150, message = "El nombre admite hasta 150 caracteres") String nombre,
        @NotBlank(message = "La marca es obligatoria")
        @Size(max = 100, message = "La marca admite hasta 100 caracteres") String marca,
        @NotNull(message = "El contenido es obligatorio")
        @DecimalMin(value = "0.001", message = "El contenido debe ser positivo")
        @Digits(integer = 7, fraction = 3, message = "El contenido admite 7 enteros y 3 decimales")
        BigDecimal contenido,
        @NotBlank(message = "La unidad es obligatoria")
        @Pattern(regexp = "g|ml|ud", message = "La unidad debe ser g, ml o ud") String unidadMedida,
        @NotNull(message = "El número de envases es obligatorio")
        @Positive(message = "El número de envases debe ser positivo") Integer unidadesPack,
        @Pattern(regexp = "(?:[0-9]{8}|[0-9]{13})", message = "El EAN debe contener 8 o 13 dígitos")
        String ean
) {
    public CrearProductoRequest {
        nombre = nombre == null ? null : nombre.strip();
        marca = marca == null ? null : marca.strip();
        unidadMedida = unidadMedida == null ? null : unidadMedida.strip();
        ean = ean == null || ean.isBlank() ? null : ean.strip();
    }
}
