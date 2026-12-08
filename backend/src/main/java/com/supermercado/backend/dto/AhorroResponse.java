package com.supermercado.backend.dto;

import java.math.BigDecimal;
import java.util.List;

public record AhorroResponse(String mensaje, Propuesta propuesta) {
    public record Propuesta(List<ProductoCestaRequest> productos, String explicacion,
            BigDecimal totalOriginal, BigDecimal totalPropuesto, BigDecimal ahorro,
            boolean dentroPresupuesto, List<ComparacionResponse> resultados,
            List<ComparacionResponse> resultadosOriginales) {}
}
