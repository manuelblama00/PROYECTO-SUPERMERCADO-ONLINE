package com.supermercado.backend.exception;

public class ComparacionException extends RuntimeException {
    private final int estado;

    public ComparacionException(int estado, String mensaje) {
        super(mensaje);
        this.estado = estado;
    }

    public int getEstado() {
        return estado;
    }
}
