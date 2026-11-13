package com.supermercado.backend.model;

/**
 * Tienda encontrada en OpenStreetMap. cadena es siempre "Mercadona" o "DIA".
 * direccion puede ser null: OpenStreetMap no siempre la tiene.
 */
public record Supermercado(String cadena, String nombre, String direccion, double latitud, double longitud) {
}
