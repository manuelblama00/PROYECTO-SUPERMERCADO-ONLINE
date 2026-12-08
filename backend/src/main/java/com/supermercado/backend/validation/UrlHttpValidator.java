package com.supermercado.backend.validation;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.net.URI;
public class UrlHttpValidator implements ConstraintValidator<UrlHttp, String> {
    public boolean isValid(String texto, ConstraintValidatorContext contexto) {
        if (texto == null) return true;
        try {
            var url = URI.create(texto);
            return ("http".equalsIgnoreCase(url.getScheme()) || "https".equalsIgnoreCase(url.getScheme()))
                    && url.getHost() != null && url.getUserInfo() == null;
        } catch (IllegalArgumentException ex) { return false; }
    }
}
