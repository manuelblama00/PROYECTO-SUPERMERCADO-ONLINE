package com.supermercado.backend.service;

import com.supermercado.backend.dao.ComparacionDao;
import com.supermercado.backend.dto.ComparacionRequest;
import com.supermercado.backend.dto.ComparacionResponse;
import com.supermercado.backend.dto.ProductoCestaRequest;
import com.supermercado.backend.exception.ComparacionException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

@Service
public class ComparacionService {
    private final ComparacionDao comparacionDao;
    private final Clock reloj;

    @Autowired
    public ComparacionService(ComparacionDao comparacionDao) {
        this(comparacionDao, Clock.system(ZoneId.of("Europe/Madrid")));
    }

    // Las pruebas fijan la fecha para verificar qué observaciones son elegibles.
    ComparacionService(ComparacionDao comparacionDao, Clock reloj) {
        this.comparacionDao = comparacionDao;
        this.reloj = reloj;
    }

    public List<ComparacionResponse> comparar(ComparacionRequest cesta) throws SQLException {
        return comparar(cesta, cargarDatos(cesta));
    }

    public ComparacionDao.Datos cargarDatos(ComparacionRequest cesta) throws SQLException {
        var ids = cesta.productos().stream().map(ProductoCestaRequest::productoId).toList();
        if (new HashSet<>(ids).size() != ids.size()) {
            throw new ComparacionException(400, "Cada producto debe aparecer una sola vez en la cesta.");
        }
        var datos = comparacionDao.cargar(ids, cesta.codigoPostal(), LocalDate.now(reloj));
        var inexistentes = ids.stream().filter(id -> !datos.productosExistentes().contains(id)).toList();
        if (!inexistentes.isEmpty()) {
            throw new ComparacionException(404, "No existen los productos: " + inexistentes);
        }

        return datos;
    }

    // Reutiliza una sola instantánea para contrastar dos cestas con los mismos precios.
    public List<ComparacionResponse> comparar(ComparacionRequest cesta, ComparacionDao.Datos datos) {
        var preciosPorTienda = new HashMap<Long, Map<Long, ComparacionDao.Precio>>();
        for (var precio : datos.precios()) {
            preciosPorTienda.computeIfAbsent(precio.tiendaId(), id -> new HashMap<>())
                    .put(precio.productoId(), precio);
        }
        var resultados = new ArrayList<ComparacionResponse>();
        for (var tienda : datos.tiendas()) {
            resultados.add(compararTienda(tienda.nombre(),
                    preciosPorTienda.getOrDefault(tienda.id(), Map.of()), cesta));
        }
        resultados.sort(Comparator.comparing(ComparacionResponse::total,
                        Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(ComparacionResponse::supermercado));
        return resultados;
    }

    private ComparacionResponse compararTienda(String nombre, Map<Long, ComparacionDao.Precio> precios,
                                                ComparacionRequest cesta) {
        var sinPrecio = new ArrayList<Long>();
        var incidencias = new ArrayList<ComparacionResponse.Incidencia>();
        var observaciones = new ArrayList<ComparacionResponse.Observacion>();
        BigDecimal total = new BigDecimal("0.00");
        for (var producto : cesta.productos()) {
            var precio = precios.get(producto.productoId());
            if (precio == null) {
                sinPrecio.add(producto.productoId());
                continue;
            }
            if (producto.cantidad() % precio.multiploCompra() != 0) {
                incidencias.add(new ComparacionResponse.Incidencia(producto.productoId(), "MULTIPLO_COMPRA",
                        "Este producto se vende en múltiplos de " + precio.multiploCompra() + " unidades."));
            }
            BigDecimal subtotal = precio.importe().multiply(BigDecimal.valueOf(producto.cantidad()));
            total = total.add(subtotal);
            observaciones.add(new ComparacionResponse.Observacion(producto.productoId(), precio.importe(),
                    producto.cantidad(), subtotal, precio.fecha(), precio.fuenteUrl(), precio.multiploCompra()));
        }
        boolean completa = sinPrecio.isEmpty() && incidencias.isEmpty();
        return new ComparacionResponse(nombre, completa ? total : null,
                completa ? total.compareTo(cesta.presupuesto()) > 0 : null,
                sinPrecio, incidencias, observaciones);
    }
}
