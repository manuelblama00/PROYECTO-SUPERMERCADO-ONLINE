package com.supermercado.backend.service;

import com.supermercado.backend.client.GeolocalizacionClient;
import com.supermercado.backend.exception.GeolocalizacionException;
import com.supermercado.backend.model.Supermercado;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import com.supermercado.backend.model.Coordenadas;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SupermercadoServiceTests {
    private final GeolocalizacionClient cliente = mock(GeolocalizacionClient.class);
    private final SupermercadoService servicio = new SupermercadoService(cliente, 3000, 1);

    @Test
    void rechazaPuntosYRadiosInvalidosAntesDeConsultar() {
        assertThrows(GeolocalizacionException.class, () -> servicio.buscarUbicacion(91., 0., 3000));
        assertThrows(GeolocalizacionException.class, () -> servicio.buscarUbicacion(0., Double.NaN, 3000));
        assertThrows(GeolocalizacionException.class, () -> servicio.buscarUbicacion(null, 0., 3000));
        assertThrows(GeolocalizacionException.class, () -> servicio.buscarUbicacion(0., 0., 10001));
        verifyNoInteractions(cliente);
    }

    @Test
    void ordenaLimitaYDescartaTiendasFueraDelRadio() {
        when(cliente.buscarSupermercados(any(), eq(3000))).thenReturn(List.of(
            new Supermercado("DIA", "Lejos", null, 37.02, -6),
            new Supermercado("Mercadona", "Centro", null, 37.01, -6),
            new Supermercado("DIA", "Cerca", null, 37, -6),
            new Supermercado("El Corte Inglés", "Fuera", null, 38, -6)));
        var resultado = servicio.buscarUbicacion(37., -6., null);
        assertNull(resultado.codigoPostal());
        assertEquals(2, resultado.supermercados().size());
        assertEquals("Cerca", resultado.supermercados().getFirst().nombre());
        assertEquals(0, resultado.supermercados().getFirst().distanciaMetros());
    }

    @Test
    void soloOpenStreetMapReutilizaResultadosPostales() {
        when(cliente.geocodificarCodigoPostal("41010")).thenReturn(Optional.of(new Coordenadas(37, -6, "Zona")));
        when(cliente.proveedorActivo()).thenReturn("google");
        servicio.buscarCercanos("41010", 3000);
        servicio.buscarCercanos("41010", 3000);
        verify(cliente, times(2)).buscarSupermercados(any(), eq(3000));
        when(cliente.proveedorActivo()).thenReturn("osm");
        servicio.buscarCercanos("41010", 3000);
        servicio.buscarCercanos("41010", 3000);
        verify(cliente, times(3)).buscarSupermercados(any(), eq(3000));
    }
}
