package com.supermercado.backend.exception;

/**
 * Error previsto al buscar supermercados cercanos. Lleva el estado HTTP que debe
 * recibir el cliente y un mensaje apto para mostrarse tal cual: nunca incluye
 * URL, trazas ni detalles internos. ApiExceptionHandler lo convierte en la respuesta.
 */
public class GeolocalizacionException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    private final int estado;

    private GeolocalizacionException(int estado, String mensaje, Throwable causa) {
        super(mensaje, causa);
        this.estado = estado;
    }

    public int getEstado() {
        return estado;
    }

    public static GeolocalizacionException codigoPostalInvalido() {
        return new GeolocalizacionException(400,
                "Introduce un código postal español válido de 5 cifras.", null);
    }

    public static GeolocalizacionException ubicacionInvalida() {
        return new GeolocalizacionException(400, "Ubicación no válida.", null);
    }

    public static GeolocalizacionException radioInvalido() {
        return new GeolocalizacionException(400,
                "El radio de búsqueda debe estar entre 500 y 10000 metros.", null);
    }

    public static GeolocalizacionException codigoPostalNoEncontrado() {
        return new GeolocalizacionException(404,
                "No se encontró ese código postal. Comprueba que está bien escrito.", null);
    }

    public static GeolocalizacionException servicioNoDisponible(Throwable causa) {
        return new GeolocalizacionException(502,
                "El servicio de localización no está disponible ahora. Inténtalo de nuevo en unos minutos.", causa);
    }
}
