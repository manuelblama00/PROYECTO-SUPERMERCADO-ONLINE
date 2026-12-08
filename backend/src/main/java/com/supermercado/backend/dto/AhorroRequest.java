package com.supermercado.backend.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;
import tools.jackson.databind.annotation.JsonDeserialize;

public record AhorroRequest(@NotNull @Valid ComparacionRequest cesta,
        @JsonDeserialize(contentUsing = EnteroJsonDeserializer.class)
        @NotNull @Size(max = 20) List<@NotNull @Positive Long> imprescindibles,
        @NotNull @AssertTrue Boolean consentimiento) {
}
