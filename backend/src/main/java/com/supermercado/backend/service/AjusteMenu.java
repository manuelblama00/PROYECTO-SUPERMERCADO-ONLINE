package com.supermercado.backend.service;

import com.supermercado.backend.dao.ComparacionDao;
import com.supermercado.backend.dto.*;
import com.supermercado.backend.exception.GestionException;
import com.supermercado.backend.model.Producto;
import com.supermercado.backend.service.MenuService.Compra;
import com.supermercado.backend.service.MenuService.Plato;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.*;

/** Una selección por petición. Todas las alternativas comparten los mismos precios. */
final class AjusteMenu {
    private final ComparacionService comparador;
    private final MenuRequest datos;
    private final Map<String, Producto> catalogo;
    private final ComparacionDao.Datos precios;

    record Opcion(List<Plato> dias, List<Compra> compra, List<ComparacionResponse> precios) {
        BigDecimal total() { return precios.getFirst().total(); }
    }

    AjusteMenu(ComparacionService comparador, MenuRequest datos, Map<String, Producto> catalogo) throws SQLException {
        this.comparador = comparador;
        this.datos = datos;
        this.catalogo = catalogo;
        var ids = catalogo.values().stream().map(p -> new ProductoCestaRequest(p.id(), 1L)).toList();
        precios = comparador.cargarDatos(new ComparacionRequest(datos.presupuesto(), null, ids));
    }

    Opcion elegir(List<Plato> propuesta, Collection<Plato> recetas) {
        Opcion mejor = valorar(propuesta);
        if (cabe(mejor)) return mejor;

        // Primero intentar cambiar un único día, sea cual sea el plato caro.
        for (int dia = 0; dia < 7; dia++) {
            for (var receta : recetas) {
                if (propuesta.contains(receta)) continue;
                var dias = new ArrayList<>(propuesta);
                dias.set(dia, receta);
                var opcion = valorar(dias);
                if (cabe(opcion)) return opcion;
                if (opcion != null && (mejor == null || opcion.total().compareTo(mejor.total()) < 0)) mejor = opcion;
            }
        }

        // Mantener parte de la propuesta. Con límites bajos, probar cada receta como inicio.
        var comienzos = new ArrayList<List<Plato>>();
        for (int n = 5; n >= 2; n--) comienzos.add(propuesta.subList(0, n));
        for (var plato : recetas) comienzos.add(List.of(plato));

        for (var inicio : comienzos) {
            for (var tienda : precios.tiendas()) {
                if (!permitida(tienda.nombre())) continue;
                var dias = completar(inicio, recetas, tienda.id());
                if (dias.size() != 7) continue;
                var opcion = valorar(dias);
                if (opcion != null && (mejor == null || opcion.total().compareTo(mejor.total()) < 0)) mejor = opcion;
            }
            if (cabe(mejor)) break;
        }
        if (mejor == null) throw new GestionException(409, "No hay precios completos para esta selección. Prueba otra cadena.");
        return mejor;
    }

    private List<Plato> completar(List<Plato> inicio, Collection<Plato> recetas, long tienda) {
        var tarifas = new HashMap<Long, ComparacionDao.Precio>();
        for (var p : precios.precios()) {
            if (p.tiendaId() == tienda) tarifas.put(p.productoId(), p);
        }
        var dias = new ArrayList<>(inicio);
        while (dias.size() < 7) {
            var cesta = new HashMap<Long, Compra>();
            for (var c : MenuService.agrupar(dias, datos.personas(), catalogo)) cesta.put(c.productoId(), c);
            Plato elegido = null;
            BigDecimal minimo = null;
            for (var receta : recetas) {
                if (dias.contains(receta)) continue;
                var coste = costeExtra(receta, cesta, tarifas);
                if (coste != null && (minimo == null || coste.compareTo(minimo) < 0)) {
                    minimo = coste;
                    elegido = receta;
                }
            }
            if (elegido == null) break;
            dias.add(elegido);
        }
        return dias;
    }

    // Con medio paquete en la despensa semanal, otro plato puede costar cero envases extra.
    private BigDecimal costeExtra(Plato plato, Map<Long, Compra> cesta, Map<Long, ComparacionDao.Precio> tarifas) {
        BigDecimal coste = BigDecimal.ZERO;
        for (var ingrediente : plato.porPersona().entrySet()) {
            var producto = catalogo.get(ingrediente.getKey());
            var tarifa = tarifas.get(producto.id());
            if (tarifa == null) return null;
            var previo = cesta.get(producto.id());
            int cantidad = ingrediente.getValue() * datos.personas() + (previo == null ? 0 : previo.necesario());
            int envases = Math.ceilDiv(cantidad, producto.contenido().intValueExact() * producto.unidadesPack());
            if (envases % tarifa.multiploCompra() != 0) return null;
            long extra = envases - (previo == null ? 0 : previo.cantidad());
            coste = coste.add(tarifa.importe().multiply(BigDecimal.valueOf(extra)));
        }
        return coste;
    }

    // La decisión final siempre se toma con el comparador de la tienda.
    private Opcion valorar(List<Plato> dias) {
        var compra = MenuService.agrupar(dias, datos.personas(), catalogo);
        var totales = comparador.comparar(cesta(compra), precios).stream()
                .filter(r -> r.total() != null && permitida(r.supermercado())).toList();
        return totales.isEmpty() ? null : new Opcion(dias, compra, totales);
    }

    private boolean cabe(Opcion opcion) {
        return opcion != null && opcion.total().compareTo(datos.presupuesto()) <= 0;
    }

    private boolean permitida(String nombre) {
        return datos.cadena().equals("Comparar las tres") || datos.cadena().equals(nombre);
    }

    private ComparacionRequest cesta(List<Compra> compra) {
        var productos = compra.stream().map(c -> new ProductoCestaRequest(c.productoId(), c.cantidad())).toList();
        return new ComparacionRequest(datos.presupuesto(), null, productos);
    }
}
