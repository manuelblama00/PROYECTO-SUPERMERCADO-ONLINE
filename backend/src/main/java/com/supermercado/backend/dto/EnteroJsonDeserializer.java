package com.supermercado.backend.dto;

import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.ValueDeserializer;

/** Evita que una cantidad como 1.5 se convierta silenciosamente en 1. */
public class EnteroJsonDeserializer extends ValueDeserializer<Long> {
    @Override
    public Long deserialize(JsonParser parser, DeserializationContext contexto) {
        if (parser.currentToken() != JsonToken.VALUE_NUMBER_INT) {
            return contexto.reportInputMismatch(Long.class, "Se requiere un número entero sin decimales");
        }
        return parser.getLongValue();
    }
}
