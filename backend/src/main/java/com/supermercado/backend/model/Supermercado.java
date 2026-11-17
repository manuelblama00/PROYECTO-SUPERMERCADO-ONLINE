package com.supermercado.backend.model;

/**
 * Tienda encontrada en Google Maps u OpenStreetMap. cadena es "Mercadona", "DIA" o "El Corte Inglés"
 * (este último incluye los Hipercor).
 * direccion puede ser null: OpenStreetMap no siempre la tiene.
 */
public record Supermercado(String cadena, String nombre, String direccion, double latitud, double longitud) {
}
