package com.supermercado.backend.service;

import com.supermercado.backend.client.AsistenteIaClient;
import com.supermercado.backend.dao.ProductoDao;
import com.supermercado.backend.dto.*;
import com.supermercado.backend.exception.GestionException;
import com.supermercado.backend.model.Producto;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.util.*;

@Service
public class MenuService {
    private final ProductoDao productos;
    private final ComparacionService comparador;
    private final AsistenteIaClient ia;

    public MenuService(ProductoDao productos, ComparacionService comparador, AsistenteIaClient ia) {
        this.productos = productos;
        this.comparador = comparador;
        this.ia = ia;
    }

    public record Plato(String nombre, String pasos, Map<String,Integer> porPersona,
                        int minutos, String dificultad, List<String> electrodomesticos,
                        String imagenUrl, List<String> pasosDetalle) {
        public Plato(String nombre, String pasos, Map<String,Integer> porPersona) {
            this(nombre, pasos, porPersona, 0, "", List.of(), null, List.of(pasos));
        }
    }
    public record Compra(long productoId, String nombre, int necesario, String unidad, int formato, int unidadesPack, long cantidad) {}
    public record Semana(List<Plato> dias, List<Compra> compra, List<ComparacionResponse> precios,
                         boolean dentroPresupuesto, boolean conIa, int disponibles, int semanaLocal,
                         String cadenaReferencia, List<BigDecimal> costePorRacion,
                         List<List<Ingrediente>> ingredientesPorDia) {}

    public record Porcion(int necesario, int envases) {}
    public record Ingrediente(long productoId, String nombre, String unidad, String imagenUrl,
                              List<Porcion> raciones) {}

    // La ficha puede cambiar de 1 a 6 raciones sin volver a generar el menú.
    static List<Ingrediente> ingredientes(Plato plato, Map<String,Producto> catalogo) {
        return plato.porPersona().entrySet().stream().map(e -> {
            var producto = catalogo.get(e.getKey());
            int contenido = producto.contenido().intValueExact() * producto.unidadesPack();
            var raciones = new ArrayList<Porcion>();
            for (int personas = 1; personas <= 6; personas++) {
                int necesario = e.getValue() * personas;
                raciones.add(new Porcion(necesario, Math.ceilDiv(necesario, contenido)));
            }
            return new Ingrediente(producto.id(), producto.nombre(), producto.unidadMedida(),
                    producto.imagenUrl(), raciones);
        }).toList();
    }

    record Formato(String marca, int contenido, String unidad, int pack) {}
    record Recetario(Map<String,Formato> ingredientes, List<Plato> platos, Map<String,Alternativa> alternativas) {}
    record Alternativa(String equipo, List<String> pasos) {}

    static Optional<Plato> adaptar(Plato plato, List<String> equipos) {
        if (equipos == null || equipos.containsAll(plato.electrodomesticos())) return Optional.of(plato);
        var otra = LIBRO.alternativas().get(plato.nombre());
        if (otra == null || !equipos.contains(otra.equipo())) return Optional.empty();
        return Optional.of(new Plato(plato.nombre(), String.join(" ", otra.pasos()), plato.porPersona(),
                plato.minutos(), plato.dificultad(), List.of(otra.equipo()), plato.imagenUrl(), otra.pasos()));
    }

    private static final Recetario LIBRO = leerRecetario();
    static final List<Plato> RECETAS = LIBRO.platos();

    private static Recetario leerRecetario() {
        try (var archivo = MenuService.class.getResourceAsStream("/recetario.json")) {
            return new ObjectMapper().readValue(archivo, Recetario.class);
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo leer el recetario", e);
        }
    }

    static boolean coincide(Producto p) {
        var f = LIBRO.ingredientes().get(p.nombre());
        return f != null && f.marca().equals(p.marca()) && f.unidad().equals(p.unidadMedida())
                && f.pack() == p.unidadesPack()
                && p.contenido().compareTo(BigDecimal.valueOf(f.contenido())) == 0;
    }

    // Con un catálogo parcial, recorrer circularmente solo los platos disponibles.
    static List<Plato> semanaLocal(List<Plato> platos, int semana) {
        int inicio = semana * 7 % platos.size();
        List<Plato> dias = new ArrayList<>();
        for (int i = 0; i < 7; i++) dias.add(platos.get((inicio + i) % platos.size()));
        return dias;
    }

    static List<Plato> validar(JsonNode respuesta, Map<String,Plato> opciones) {
        var dias = respuesta.path("dias");
        List<Plato> plan = new ArrayList<>();
        if (respuesta.size() == 1 && dias.isArray() && dias.size() == 7) {
            for (var id : dias) {
                var plato = opciones.get(id.asText());
                if (!id.isString() || plato == null || plan.contains(plato)) break;
                plan.add(plato);
            }
        }
        if (plan.size() != 7) throw new GestionException(502, "La IA no eligió siete recetas válidas. Prueba la semana local.");
        return plan;
    }

    static List<Compra> agrupar(List<Plato> plan, int personas, Map<String,Producto> catalogo) {
        Map<String,Integer> totales = new TreeMap<>();
        for (var plato : plan) {
            plato.porPersona().forEach((nombre, cantidad) -> totales.merge(nombre, cantidad * personas, Integer::sum));
        }
        return totales.entrySet().stream().map(e -> {
            var p = catalogo.get(e.getKey());
            int formato = p.contenido().intValueExact();
            return new Compra(p.id(), p.nombre(), e.getValue(), p.unidadMedida(), formato, p.unidadesPack(),
                    Math.ceilDiv(e.getValue(), formato * p.unidadesPack()));
        }).toList();
    }

    // Coste consumido por persona, en el orden de los días. La compra cobra packs enteros.
    static List<BigDecimal> costes(List<Plato> plan, Map<String,Producto> catalogo, ComparacionResponse tienda) {
        Map<Long,BigDecimal> precios = new HashMap<>();
        for (var o : tienda.observaciones()) precios.put(o.productoId(), o.precioUnitario());
        return plan.stream().map(plato -> {
            BigDecimal coste = BigDecimal.ZERO;
            for (var ingrediente : plato.porPersona().entrySet()) {
                var producto = catalogo.get(ingrediente.getKey());
                var formato = producto.contenido().multiply(BigDecimal.valueOf(producto.unidadesPack()));
                var importe = precios.get(producto.id()).multiply(BigDecimal.valueOf(ingrediente.getValue()));
                coste = coste.add(importe.divide(formato, 12, RoundingMode.HALF_UP));
            }
            return coste.setScale(2, RoundingMode.HALF_UP);
        }).toList();
    }

    public Semana generar(MenuRequest datos) throws SQLException {
        if (datos.usarIa() && !datos.consentimiento())
            throw new GestionException(400, "Confirma el envío de las recetas a la IA.");
        Map<String,Producto> catalogo = new HashMap<>();
        for (var p : productos.listar()) if (coincide(p)) catalogo.put(p.nombre(), p);
        Map<String,Plato> opciones = new LinkedHashMap<>();
        for (var plato : RECETAS) {
            if (catalogo.keySet().containsAll(plato.porPersona().keySet()))
                adaptar(plato, datos.electrodomesticos()).ifPresent(compatible ->
                        opciones.put("r" + opciones.size(), compatible));
        }
        if (opciones.size() < 7)
            throw new GestionException(409, "Solo hay " + opciones.size() + " recetas compatibles. Necesitas siete. Revisa tu cocina y los ingredientes disponibles.");
        List<Plato> plan;
        if (datos.usarIa()) {
            Map<String,Object> nombres = new LinkedHashMap<>();
            opciones.forEach((id, plato) -> nombres.put(id, plato.nombre()));
            plan = validar(ia.elegirMenu(nombres), opciones);
        } else {
            plan = semanaLocal(List.copyOf(opciones.values()), datos.semanaLocal());
        }
        var compra = agrupar(plan, datos.personas(), catalogo);
        var cesta = compra.stream().map(c -> new ProductoCestaRequest(c.productoId(), c.cantidad())).toList();
        var precios = comparador.comparar(new ComparacionRequest(datos.presupuesto(), null, cesta)).stream()
                .filter(r -> r.total() != null)
                .filter(r -> datos.cadena().equals("Comparar las tres") || datos.cadena().equals(r.supermercado()))
                .toList();
        if (precios.isEmpty()) throw new GestionException(409, "No hay precios completos para esta selección. Prueba otra cadena.");
        return new Semana(plan, compra, precios, precios.getFirst().total().compareTo(datos.presupuesto()) <= 0, datos.usarIa(), opciones.size(), datos.semanaLocal(),
                precios.getFirst().supermercado(), costes(plan, catalogo, precios.getFirst()),
                plan.stream().map(plato -> ingredientes(plato, catalogo)).toList());
    }
}
