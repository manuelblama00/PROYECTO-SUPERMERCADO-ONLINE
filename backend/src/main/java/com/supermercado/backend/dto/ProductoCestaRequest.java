package com.supermercado.backend.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import tools.jackson.databind.annotation.JsonDeserialize;

public record ProductoCestaRequest(
        @NotNull @Positive
        @JsonDeserialize(using = EnteroJsonDeserializer.class) Long productoId,
        @NotNull @Positive @Max(999)
        @JsonDeserialize(using = EnteroJsonDeserializer.class) Long cantidad) {
}
