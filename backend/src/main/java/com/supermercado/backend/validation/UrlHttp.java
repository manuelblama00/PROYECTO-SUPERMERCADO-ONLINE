package com.supermercado.backend.validation;
import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.*;
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = UrlHttpValidator.class)
public @interface UrlHttp {
    String message() default "Introduce una URL HTTP o HTTPS válida, sin credenciales";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
