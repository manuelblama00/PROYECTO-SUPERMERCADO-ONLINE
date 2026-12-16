package com.supermercado.backend.service;

import com.supermercado.backend.dao.ComparacionDao;
import com.supermercado.backend.dto.MenuRequest;
import com.supermercado.backend.exception.GestionException;
import com.supermercado.backend.model.Producto;
import com.supermercado.backend.service.MenuService.Plato;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AjusteMenuTests {
    private final ComparacionDao dao = mock(ComparacionDao.class);
    private final List<Plato> recetas = new ArrayList<>();
    private final Map<String, Producto> catalogo = new LinkedHashMap<>();
    private final List<ComparacionDao.Precio> precios = new ArrayList<>();

    // Siete ingredientes distintos y una octava receta que reutiliza el primer envase.
    AjusteMenuTests() {
        for (long i = 1; i <= 7; i++) {
            String nombre = "Ingrediente " + i;
            catalogo.put(nombre, new Producto(i, nombre, "Prueba", BigDecimal.valueOf(100), "g", 1, null, null));
            recetas.add(new Plato("Plato " + i, "", Map.of(nombre, 50)));
            precios.add(new ComparacionDao.Precio(i, 1, BigDecimal.ONE, LocalDate.now(), "", 1));
            precios.add(new ComparacionDao.Precio(i, 2, BigDecimal.TWO, LocalDate.now(), "", 1));
        }
        recetas.add(new Plato("Otro plato", "", Map.of("Ingrediente 1", 50)));
    }

    private AjusteMenu.Opcion elegir(int personas, String presupuesto, String cadena) throws SQLException {
        var tiendas = List.of(new ComparacionDao.Tienda(1,"DIA"), new ComparacionDao.Tienda(2,"Mercadona"));
        var datos = new ComparacionDao.Datos(Set.of(1L,2L,3L,4L,5L,6L,7L), tiendas, precios);
        when(dao.cargar(anyList(), any())).thenReturn(datos);
        var peticion = new MenuRequest(personas, new BigDecimal(presupuesto), cadena, false, false);
        var ajuste = new AjusteMenu(new ComparacionService(dao), peticion, catalogo);
        return ajuste.elegir(recetas.subList(0,7), recetas);
    }

    @Test void respetaSemanaQueCabeExactamente() throws Exception {
        var resultado = elegir(1, "7", "Comparar las tres");
        assertEquals(recetas.subList(0,7), resultado.dias());
        assertEquals("DIA", resultado.precios().getFirst().supermercado());
    }

    @Test void cambiaUnDiaParaCompartirEnvaseSinRepetirPlatos() throws Exception {
        var opcion = elegir(1, "6", "Comparar las tres");
        assertEquals(7, new HashSet<>(opcion.dias()).size());
        assertEquals(6, opcion.compra().size());
        assertEquals(0, opcion.total().compareTo(new BigDecimal("6")));
        verify(dao, only()).cargar(anyList(), any());
    }

    @Test void respetaCadenaYAdvierteSiNoAlcanza() throws Exception {
        var opcion = elegir(1, "5", "Mercadona");
        assertEquals(1, opcion.precios().size());
        assertEquals("Mercadona", opcion.precios().getFirst().supermercado());
        assertTrue(opcion.precios().getFirst().superaPresupuesto());
        assertEquals(0, opcion.total().compareTo(new BigDecimal("12")));
    }

    @Test void dosPersonasNecesitanElSegundoEnvase() throws Exception {
        var opcion = elegir(2, "6", "DIA");
        assertEquals(0, opcion.total().compareTo(new BigDecimal("7")));
        assertTrue(opcion.precios().getFirst().superaPresupuesto());
    }

    @Test void evitaUnaRecetaSinPrecioYRechazaSemanasIncompletas() throws Exception {
        precios.removeIf(p -> p.productoId() == 3);
        assertFalse(elegir(1, "8", "DIA").dias().contains(recetas.get(2)));
        precios.removeIf(p -> p.productoId() == 4);
        assertEquals(409, assertThrows(GestionException.class, () -> elegir(1, "8", "DIA")).getEstado());
    }
}
