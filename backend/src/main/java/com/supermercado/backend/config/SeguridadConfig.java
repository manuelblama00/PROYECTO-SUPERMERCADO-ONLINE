package com.supermercado.backend.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@Configuration
public class SeguridadConfig {
    private final String usuario;
    private final String clave;
    public SeguridadConfig(@Value("${ADMIN_USER:}") String usuario, @Value("${ADMIN_PASSWORD:}") String clave) {
        this.usuario = usuario;
        this.clave = clave;
    }
    public boolean disponible() { return !usuario.isBlank() && usuario.length() <= 100 && !clave.isBlank(); }

    @Bean
    UserDetailsService usuarios() {
        var cuentas = new InMemoryUserDetailsManager();
        if (disponible()) {
            cuentas.createUser(User.withUsername(usuario)
                    .password("{bcrypt}" + new BCryptPasswordEncoder().encode(clave)).roles("ADMIN").build());
        }
        return cuentas;
    }

    @Bean
    SecurityFilterChain filtros(HttpSecurity http) throws Exception {
        http.cors(cors -> {})
            .csrf(csrf -> csrf.csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler())
                    .ignoringRequestMatchers("/api/comparaciones"))
            .authorizeHttpRequests(reglas -> reglas
                .dispatcherTypeMatchers(jakarta.servlet.DispatcherType.ERROR).permitAll()
                .requestMatchers("/api/gestion/csrf", "/api/gestion/sesion", "/api/gestion/login").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/productos", "/api/productos/**", "/api/tiendas", "/api/estado/bd", "/api/supermercados/**").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/supermercados/ubicacion", "/api/comparaciones", "/api/asistente/ahorro", "/api/asistente/menu").permitAll()
                .requestMatchers("/api/**").hasRole("ADMIN")
                .anyRequest().denyAll())
            .exceptionHandling(errores -> errores
                .authenticationEntryPoint((req, res, ex) -> responder(res, 401, "Inicia sesión para gestionar el catálogo."))
                .accessDeniedHandler((req, res, ex) -> responder(res, 403, "Permiso o token de seguridad no válido. Actualiza la sesión.")))
            .sessionManagement(sesiones -> sesiones.sessionFixation(fijacion -> fijacion.changeSessionId()))
            .formLogin(login -> login.loginProcessingUrl("/api/gestion/login")
                .successHandler((req, res, auth) -> responder(res, 200, "Sesión iniciada."))
                .failureHandler((req, res, ex) -> responder(res, disponible() ? 401 : 503,
                        disponible() ? "Usuario o contraseña incorrectos." : "La gestión aún no está configurada en el servidor.")))
            .logout(salida -> salida.logoutUrl("/api/gestion/logout")
                .invalidateHttpSession(true).deleteCookies("JSESSIONID")
                .logoutSuccessHandler((req, res, auth) -> res.setStatus(204)));
        return http.build();
    }
    private static void responder(HttpServletResponse respuesta, int estado, String mensaje) throws IOException {
        respuesta.setStatus(estado);
        respuesta.setContentType("application/json;charset=UTF-8");
        respuesta.getWriter().write("{\"mensaje\":\"" + mensaje + "\"}");
    }
}
