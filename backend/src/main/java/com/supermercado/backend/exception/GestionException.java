package com.supermercado.backend.exception;

public class GestionException extends RuntimeException {
    private final int estado;
    public GestionException(int estado, String mensaje) { super(mensaje); this.estado = estado; }
    public int getEstado() { return estado; }
}
