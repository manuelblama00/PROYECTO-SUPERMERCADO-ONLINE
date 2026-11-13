package com.supermercado.backend.dto;

public record SupermercadoCercanoResponse(String cadena, String nombre, String direccion,
                                          int distanciaMetros, double latitud, double longitud) {
}
