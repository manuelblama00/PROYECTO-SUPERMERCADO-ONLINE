package com.supermercado.backend.model;

/** Punto geográfico del centro de un código postal, con el nombre de la zona para mostrarlo. */
public record Coordenadas(double latitud, double longitud, String zona) {
}
