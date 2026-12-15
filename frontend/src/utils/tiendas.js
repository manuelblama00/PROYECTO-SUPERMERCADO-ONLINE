export function tiendasVisibles(tiendas, cadena) {
    return tiendas.filter(t => !cadena || t.cadena === cadena)
        .sort((a, b) => a.distanciaMetros - b.distanciaMetros);
}

export function indicaciones(tienda) {
    const destino = tienda.latitud + "," + tienda.longitud;
    return "https://www.google.com/maps/dir/?api=1&destination=" + encodeURIComponent(destino);
}

export function posicionActual() {
    return new Promise((resolve, reject) => {
        if (!navigator.geolocation) return reject(new Error("Ubicación no disponible. Usa el código postal."));
        navigator.geolocation.getCurrentPosition(({ coords }) => resolve({
            latitud: Number(coords.latitude.toFixed(4)),
            longitud: Number(coords.longitude.toFixed(4)),
        }), () => reject(new Error("No pudimos obtener tu ubicación. Usa el código postal.")),
        { timeout: 10000, maximumAge: 60000 });
    });
}
