package com.supermercado.backend.service;

import com.supermercado.backend.client.AsistenteIaClient;
import com.supermercado.backend.dao.ProductoDao;
import com.supermercado.backend.dto.*;
import com.supermercado.backend.exception.GestionException;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import java.sql.SQLException;
import java.util.*;

@Service
public class AsistenteAhorroService {
    private final ComparacionService comparador;
    private final ProductoDao productos;
    private final AsistenteIaClient cliente;

    public AsistenteAhorroService(ComparacionService comparador, ProductoDao productos, AsistenteIaClient cliente) {
        this.comparador = comparador; this.productos = productos; this.cliente = cliente;
    }

    public AhorroResponse sugerir(AhorroRequest peticion) throws SQLException {
        var cesta = peticion.cesta();
        var ids = cesta.productos().stream().map(ProductoCestaRequest::productoId).toList();
        if (!Boolean.TRUE.equals(peticion.consentimiento()) || ids.size() > 20 || ids.isEmpty()
                || new HashSet<>(peticion.imprescindibles()).size() != peticion.imprescindibles().size()
                || !ids.containsAll(peticion.imprescindibles()))
            throw new GestionException(400, "Revisa el consentimiento, los imprescindibles y el límite de 20 productos.");
        var datos = comparador.cargarDatos(cesta);
        var originales = comparador.comparar(cesta, datos);
        var mejorOriginal = originales.stream().filter(r -> r.total() != null).findFirst()
                .orElseThrow(() -> new GestionException(409, "Primero necesitas una cesta completa con precios y cantidades de compra válidas en alguna tienda."));
        if (peticion.imprescindibles().containsAll(ids))
            return new AhorroResponse("Todos los productos son imprescindibles; no hay cantidades que reducir.", null);

        var catalogo = productos.listar().stream().filter(p -> ids.contains(p.id())).toList();
        if (catalogo.size() != ids.size()) throw new GestionException(409, "El catálogo ha cambiado. Actualiza la cesta.");
        var contextoProductos = catalogo.stream().map(p -> Map.of(
                "productoId", p.id(), "nombre", p.nombre(), "marca", p.marca(),
                "formato", p.contenido() + " " + p.unidadMedida() + " x " + p.unidadesPack(),
                "cantidad", cesta.productos().stream().filter(i -> i.productoId().equals(p.id())).findFirst().orElseThrow().cantidad())).toList();
        // Solo datos necesarios; el CP y las URLs de las fuentes permanecen en nuestro servidor.
        var tiendas = originales.stream().map(r -> Map.of("supermercado", r.supermercado(),
                "precios", r.observaciones().stream().map(o -> Map.of("productoId", o.productoId(),
                        "precioUnitario", o.precioUnitario(), "multiploCompra", o.multiploCompra())).toList())).toList();
        var salida = cliente.proponer(Map.of("presupuesto", cesta.presupuesto(), "productos", contextoProductos,
                "imprescindibles", peticion.imprescindibles(), "tiendas", tiendas));
        var propuesta = validarSalida(salida, peticion);
        var nuevaCesta = new ComparacionRequest(cesta.presupuesto(), cesta.codigoPostal(), propuesta);
        var resultados = comparador.comparar(nuevaCesta, datos);
        var mejor = resultados.stream().filter(r -> r.total() != null).findFirst();
        if (mejor.isEmpty() || mejor.get().total().compareTo(mejorOriginal.total()) >= 0)
            return new AhorroResponse("La IA no encontró una reducción válida que ahorre frente a la cesta original. Puedes ajustar las cantidades manualmente.", null);
        var total = mejor.get().total();
        return new AhorroResponse("Propuesta verificada con los precios registrados. Revísala antes de aplicarla.",
                new AhorroResponse.Propuesta(propuesta, salida.get("explicacion").asText(), mejorOriginal.total(),
                        total, mejorOriginal.total().subtract(total), total.compareTo(cesta.presupuesto()) <= 0, resultados, originales));
    }

    private List<ProductoCestaRequest> validarSalida(JsonNode salida, AhorroRequest peticion) {
        if (salida == null || !salida.isObject() || salida.size() != 2
                || !salida.path("explicacion").isString() || salida.path("explicacion").asText().isBlank()
                || salida.path("explicacion").asText().length() > 600
                || !salida.path("cantidades").isArray()
                || salida.path("cantidades").size() != peticion.cesta().productos().size()) throw salidaInvalida();
        var cantidades = new HashMap<Long, Long>();
        for (var item : salida.get("cantidades")) {
            var id = item.path("productoId"); var cantidad = item.path("cantidad");
            if (!item.isObject() || item.size() != 2 || !id.isIntegralNumber() || !id.canConvertToLong()
                    || !cantidad.isIntegralNumber() || !cantidad.canConvertToLong()
                    || cantidades.put(id.asLong(), cantidad.asLong()) != null) throw salidaInvalida();
        }
        var propuesta = new ArrayList<ProductoCestaRequest>();
        for (var original : peticion.cesta().productos()) {
            Long nueva = cantidades.get(original.productoId());
            if (nueva == null || nueva < 0 || nueva > original.cantidad()
                    || (peticion.imprescindibles().contains(original.productoId()) && !nueva.equals(original.cantidad())))
                throw salidaInvalida();
            if (nueva > 0) propuesta.add(new ProductoCestaRequest(original.productoId(), nueva));
        }
        if (propuesta.isEmpty()) throw salidaInvalida();
        return List.copyOf(propuesta);
    }

    private GestionException salidaInvalida() {
        return new GestionException(502, "La propuesta de IA no respeta la cesta o los productos imprescindibles. No se ha aplicado.");
    }
}
