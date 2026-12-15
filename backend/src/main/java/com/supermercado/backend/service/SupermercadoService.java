package com.supermercado.backend.service;

import com.supermercado.backend.client.GeolocalizacionClient;
import com.supermercado.backend.dto.SupermercadoCercanoResponse;
import com.supermercado.backend.dto.SupermercadosCercanosResponse;
import com.supermercado.backend.exception.GeolocalizacionException;
import com.supermercado.backend.model.Coordenadas;
import com.supermercado.backend.model.Supermercado;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * Reglas de la búsqueda de supermercados cercanos: validar la entrada, pedir los datos
 * a la API externa, calcular distancias, ordenar y limitar. Guarda resultados en memoria
 * para no repetir consultas iguales de OpenStreetMap.
 */
@Service
public class SupermercadoService {
    // Códigos postales españoles: 01000 a 52999 (los dos primeros dígitos son la provincia).
    private static final Pattern CODIGO_POSTAL = Pattern.compile("^(0[1-9]|[1-4]\\d|5[0-2])\\d{3}$");
    private static final int RADIO_MINIMO_METROS = 500;
    private static final int RADIO_MAXIMO_METROS = 10_000;
    private static final double RADIO_TIERRA_METROS = 6_371_000;

    private final GeolocalizacionClient cliente;
    private final int radioPorDefecto;
    private final int maximoPorCadena;
    private final CacheTemporal<Coordenadas> cacheCoordenadas = new CacheTemporal<>(Duration.ofHours(24));
    private final CacheTemporal<SupermercadosCercanosResponse> cacheResultados = new CacheTemporal<>(Duration.ofHours(1));

    public SupermercadoService(GeolocalizacionClient cliente,
                               @Value("${geolocalizacion.radio-metros:3000}") int radioPorDefecto,
                               @Value("${geolocalizacion.max-por-cadena:5}") int maximoPorCadena) {
        this.cliente = cliente;
        this.radioPorDefecto = radioPorDefecto;
        this.maximoPorCadena = maximoPorCadena;
    }

    public SupermercadosCercanosResponse buscarCercanos(String codigoPostal, Integer radioMetros) {
        String codigo = codigoPostal == null ? "" : codigoPostal.strip();
        if (!CODIGO_POSTAL.matcher(codigo).matches()) {
            throw GeolocalizacionException.codigoPostalInvalido();
        }
        int radio = radioMetros == null ? radioPorDefecto : radioMetros;
        if (radio < RADIO_MINIMO_METROS || radio > RADIO_MAXIMO_METROS) {
            throw GeolocalizacionException.radioInvalido();
        }

        // Las respuestas completas de Places no se guardan en la caché de OpenStreetMap.
        if ("google".equals(cliente.proveedorActivo())) {
            Coordenadas centro = cliente.geocodificarCodigoPostal(codigo)
                    .orElseThrow(GeolocalizacionException::codigoPostalNoEncontrado);
            return consultar(codigo, centro, radio);
        }

        String claveResultado = codigo + "/" + radio;
        Optional<SupermercadosCercanosResponse> guardado = cacheResultados.obtener(claveResultado);
        if (guardado.isPresent()) {
            return guardado.get();
        }

        Coordenadas centro = cacheCoordenadas.obtener(codigo).orElseGet(() -> {
            Coordenadas encontrada = cliente.geocodificarCodigoPostal(codigo)
                    .orElseThrow(GeolocalizacionException::codigoPostalNoEncontrado);
            cacheCoordenadas.guardar(codigo, encontrada);
            return encontrada;
        });

        try {
            var respuesta = consultar(codigo, centro, radio);
            cacheResultados.guardar(claveResultado, respuesta);
            return respuesta;
        } catch (GeolocalizacionException excepcion) {
            // Si OpenStreetMap falla pero hay un resultado antiguo de esta misma búsqueda,
            // es mejor mostrarlo (las tiendas apenas cambian) que enseñar un error.
            Optional<SupermercadosCercanosResponse> antiguo = cacheResultados.obtenerAunCaducado(claveResultado);
            if (antiguo.isPresent()) {
                return antiguo.get();
            }
            throw excepcion;
        }
    }

    private SupermercadosCercanosResponse consultar(String codigo, Coordenadas centro, int radio) {
        var tiendas = cliente.buscarSupermercados(centro, radio);
        return new SupermercadosCercanosResponse(codigo, centro.zona(), radio,
                ordenarYLimitar(centro, tiendas, radio), centro.latitud(), centro.longitud(), cliente.proveedorActivo());
    }

    // La ubicación del dispositivo no se incorpora a la caché postal.
    public SupermercadosCercanosResponse buscarUbicacion(Double latitud, Double longitud, Integer radioMetros) {
        if (latitud == null || longitud == null || !Double.isFinite(latitud) || !Double.isFinite(longitud)
                || Math.abs(latitud) > 90 || Math.abs(longitud) > 180) {
            throw GeolocalizacionException.ubicacionInvalida();
        }
        int radio = radioMetros == null ? radioPorDefecto : radioMetros;
        if (radio < RADIO_MINIMO_METROS || radio > RADIO_MAXIMO_METROS) {
            throw GeolocalizacionException.radioInvalido();
        }
        var centro = new Coordenadas(latitud, longitud, "Mi ubicación");
        return consultar(null, centro, radio);
    }

    /** Ordena de más cerca a más lejos y deja las N más cercanas de cada cadena. */
    private List<SupermercadoCercanoResponse> ordenarYLimitar(Coordenadas centro, List<Supermercado> tiendas, int radioMetros) {
        var ordenadas = tiendas.stream()
                .map(tienda -> new SupermercadoCercanoResponse(tienda.cadena(), tienda.nombre(), tienda.direccion(),
                        (int) Math.round(distanciaEnMetros(centro.latitud(), centro.longitud(),
                                tienda.latitud(), tienda.longitud())),
                        tienda.latitud(), tienda.longitud()))
                // Google solo "sesga" la búsqueda al círculo y puede devolver tiendas más lejanas: se descartan.
                .filter(tienda -> tienda.distanciaMetros() <= radioMetros)
                .sorted(Comparator.comparingInt(SupermercadoCercanoResponse::distanciaMetros))
                .toList();

        var contadorPorCadena = new HashMap<String, Integer>();
        var resultado = new ArrayList<SupermercadoCercanoResponse>();
        for (SupermercadoCercanoResponse tienda : ordenadas) {
            int yaIncluidas = contadorPorCadena.merge(tienda.cadena(), 1, Integer::sum);
            if (yaIncluidas <= maximoPorCadena) {
                resultado.add(tienda);
            }
        }
        return resultado;
    }

    /** Distancia en línea recta entre dos puntos de la Tierra (fórmula de Haversine). */
    static double distanciaEnMetros(double latitud1, double longitud1, double latitud2, double longitud2) {
        double fi1 = Math.toRadians(latitud1);
        double fi2 = Math.toRadians(latitud2);
        double deltaFi = Math.toRadians(latitud2 - latitud1);
        double deltaLambda = Math.toRadians(longitud2 - longitud1);
        double a = Math.sin(deltaFi / 2) * Math.sin(deltaFi / 2)
                + Math.cos(fi1) * Math.cos(fi2) * Math.sin(deltaLambda / 2) * Math.sin(deltaLambda / 2);
        return RADIO_TIERRA_METROS * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    /** Caché en memoria con caducidad. Si se llena, se vacía entera (también las entradas caducadas): es suficiente para este uso. */
    private static final class CacheTemporal<V> {
        private static final int MAX_ENTRADAS = 500;

        private record Entrada<V>(V valor, Instant caduca) {
        }

        private final Map<String, Entrada<V>> entradas = new ConcurrentHashMap<>();
        private final Duration vigencia;

        private CacheTemporal(Duration vigencia) {
            this.vigencia = vigencia;
        }

        Optional<V> obtener(String clave) {
            Entrada<V> entrada = entradas.get(clave);
            if (entrada == null) {
                return Optional.empty();
            }
            if (entrada.caduca().isBefore(Instant.now())) {
                // No se borra: se conserva por si hace falta como respaldo (obtenerAunCaducado).
                return Optional.empty();
            }
            return Optional.of(entrada.valor());
        }

        /** Devuelve el valor aunque haya caducado; solo para cuando el servicio externo no responde. */
        Optional<V> obtenerAunCaducado(String clave) {
            Entrada<V> entrada = entradas.get(clave);
            return entrada == null ? Optional.empty() : Optional.of(entrada.valor());
        }

        void guardar(String clave, V valor) {
            if (entradas.size() >= MAX_ENTRADAS) {
                entradas.clear();
            }
            entradas.put(clave, new Entrada<>(valor, Instant.now().plus(vigencia)));
        }
    }
}
