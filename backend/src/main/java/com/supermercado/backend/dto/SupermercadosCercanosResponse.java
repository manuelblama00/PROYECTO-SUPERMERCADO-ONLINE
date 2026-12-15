package com.supermercado.backend.dto;

import java.util.List;

public record SupermercadosCercanosResponse(String codigoPostal, String zona, int radioMetros,
                                            List<SupermercadoCercanoResponse> supermercados,
                                            double latitud, double longitud, String proveedor) {
}
