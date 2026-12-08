package com.supermercado.backend.validation;
import com.supermercado.backend.exception.GestionException;
import java.time.*;
public final class ReglasCatalogo {
    private ReglasCatalogo() {}
    public static void validarFecha(LocalDate fecha) {
        if (fecha.isBefore(LocalDate.of(1000,1,1))) throw new GestionException(400,"La fecha de consulta debe ser compatible con MySQL (desde el año 1000).");
        if (fecha.isAfter(LocalDate.now(ZoneId.of("Europe/Madrid")))) throw new GestionException(400,"La fecha de consulta no puede ser futura.");
    }
}
