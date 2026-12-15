package com.supermercado.backend.service;

import com.supermercado.backend.dto.MenuRequest;
import com.supermercado.backend.dto.ComparacionResponse;
import com.supermercado.backend.exception.GestionException;
import com.supermercado.backend.model.Producto;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class MenuServiceTests {
    @Test void laFichaCompraPacksCompletosSinCambiarLaSemana() {
        var p = new Producto(7L, "Yogur", "Prueba", BigDecimal.valueOf(125), "g", 2, null, "foto");
        var plato = new MenuService.Plato("Postre", "", Map.of("Yogur", 125));
        var ingredientes = MenuService.ingredientes(plato, Map.of("Yogur", p));
        assertEquals("foto", ingredientes.getFirst().imagenUrl());
        var raciones = ingredientes.getFirst().raciones();
        assertEquals(6, raciones.size());
        for (int n = 1; n <= 6; n++) {
            assertEquals(125 * n, raciones.get(n - 1).necesario());
            assertEquals((n + 1) / 2, raciones.get(n - 1).envases());
        }
    }

    @Test void filtraAntesDePlanificarSinDuplicarNiCambiarIngredientes() {
        for (String equipo : List.of("Microondas", "Robot de cocina")) {
            var equipos = List.of(equipo);
            var platos = MenuService.RECETAS.stream().flatMap(p -> MenuService.adaptar(p, equipos).stream()).toList();
            assertTrue(platos.size() >= 7);
            assertTrue(platos.stream().allMatch(p -> equipos.containsAll(p.electrodomesticos())));
            assertEquals(platos.size(), platos.stream().map(MenuService.Plato::nombre).distinct().count());
        }
        for (var p : MenuService.RECETAS) {
            assertSame(p, MenuService.adaptar(p, null).orElseThrow());
            assertSame(p, MenuService.adaptar(p, p.electrodomesticos()).orElseThrow());
            assertEquals(p.electrodomesticos().isEmpty(), MenuService.adaptar(p, List.of()).isPresent());
        }
    }

    @Test void agrupaAntesDeComprarYMultiplicaRaciones() {
        var lata = new Producto(1L, "Tomate triturado", "Equivalente", BigDecimal.valueOf(400), "g", 1, null, null);
        var plato = new MenuService.Plato("Prueba", "", Map.of(lata.nombre(), 100));
        var platos = List.of(plato, plato);
        assertTrue(MenuService.coincide(lata));
        assertEquals(1, MenuService.agrupar(platos, 2, Map.of(lata.nombre(), lata)).getFirst().cantidad());
        assertEquals(2, MenuService.agrupar(platos, 3, Map.of(lata.nombre(), lata)).getFirst().cantidad());
    }

    @Test void soloSieteIdentificadoresConocidosSinRepetir() {
        var opciones = new HashMap<String, MenuService.Plato>();
        for (int i = 0; i < 7; i++) opciones.put("r" + i, MenuService.RECETAS.get(i));
        var json = new ObjectMapper();
        var ids = new ArrayList<>(opciones.keySet());
        assertEquals(7, MenuService.validar(json.valueToTree(Map.of("dias", ids)), opciones).size());
        for (String id : List.of("inventado", ids.getFirst())) {
            ids.set(6, id);
            assertThrows(GestionException.class, () -> MenuService.validar(json.valueToTree(Map.of("dias", ids)), opciones));
        }
        assertThrows(GestionException.class, () -> MenuService.validar(json.readTree("{}"), opciones));
    }

    @Test void sinConsentimientoNoConsultaServicios() {
        var servicio = new MenuService(null, null, null);
        var datos = new MenuRequest(2, BigDecimal.TEN, "DIA", true, false);
        assertThrows(GestionException.class, () -> servicio.generar(datos));
    }

    @Test void seisSemanasSinDuplicadosYConCantidadesPositivas() {
        Set<String> nombres = new HashSet<>();
        for (int i=0; i<6; i++) {
            var dias = MenuService.semanaLocal(MenuService.RECETAS, i);
            assertEquals(7, dias.size());
            for (var dia : dias) {
                assertTrue(nombres.add(dia.nombre()));
                assertFalse(dia.pasos().isBlank());
                assertTrue(dia.porPersona().size() >= 2);
                assertTrue(dia.porPersona().values().stream().allMatch(n -> n > 0));
            }
        }
        assertEquals(42, nombres.size());
        var parcial = MenuService.RECETAS.subList(0, 9);
        assertEquals(7, new HashSet<>(MenuService.semanaLocal(parcial, 1)).size());
    }

    @Test void usaPesoEscurridoDelPackCompleto() {
        String nombre = "Atún claro al natural escurrido";
        var pack = new Producto(2L, nombre, "Equivalente", BigDecimal.valueOf(60), "g", 6, null, null);
        assertTrue(MenuService.coincide(pack));
        assertFalse(MenuService.coincide(new Producto(2L, nombre, "Equivalente", BigDecimal.valueOf(60), "g", 1, null, null)));
        var plato = new MenuService.Plato("Prueba", "", Map.of(nombre, 60));
        var ingredientes = Map.of(nombre, pack);
        assertEquals(1, MenuService.agrupar(List.of(plato), 6, ingredientes).getFirst().cantidad());
        assertEquals(2, MenuService.agrupar(List.of(plato, plato), 4, ingredientes).getFirst().cantidad());
    }

    @Test void metadatosDelRecetarioCompleto() {
        assertEquals(58, MenuService.RECETAS.size());
        assertEquals(58, MenuService.RECETAS.stream().map(MenuService.Plato::nombre).distinct().count());
        for (var p : MenuService.RECETAS) {
            assertTrue(p.minutos() > 0);
            assertFalse(p.dificultad().isBlank());
            assertNotNull(p.electrodomesticos());
            assertEquals(p.pasos(), String.join(" ", p.pasosDetalle()));
            assertTrue(p.porPersona().values().stream().allMatch(v -> v > 0));
        }
    }

    @Test void costeDeUnaRacionUsaLaFraccionDelPack() {
        var producto = new Producto(1L, "Yogur", "Prueba", BigDecimal.valueOf(125), "g", 6, null, null);
        var plato = new MenuService.Plato("Prueba", "", Map.of("Yogur", 125));
        var precio = new ComparacionResponse.Observacion(1L, new BigDecimal("1.59"), 2, new BigDecimal("3.18"), null, null, 1);
        var tienda = new ComparacionResponse("DIA", precio.subtotal(), false, List.of(), List.of(), List.of(precio));
        assertEquals(List.of(new BigDecimal("0.27")), MenuService.costes(List.of(plato), Map.of("Yogur", producto), tienda));
    }

    @Test void quintaSemanaCabeEnElAsistenteDeAhorro() {
        var semana = MenuService.semanaLocal(MenuService.RECETAS, 4);
        long referencias = semana.stream().flatMap(p -> p.porPersona().keySet().stream()).distinct().count();
        assertTrue(referencias <= 20);
    }
}
