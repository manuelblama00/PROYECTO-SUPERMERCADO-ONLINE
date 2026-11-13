// Petición al backend para buscar los Mercadona y DIA cercanos a un código postal.
// El backend es quien habla con OpenStreetMap; el navegador nunca llama a esa API.

const API_URL = import.meta.env.VITE_API_URL ?? "http://localhost:8080";

export async function buscarSupermercadosCercanos(codigoPostal, radioMetros) {
    // URLSearchParams codifica los valores, así nunca se rompe la URL.
    const parametros = new URLSearchParams({ codigoPostal, radio: String(radioMetros) });

    let respuesta;
    try {
        respuesta = await fetch(`${API_URL}/api/supermercados/cercanos?${parametros}`);
    } catch {
        // fetch solo lanza excepción cuando no hay conexión con el servidor.
        throw new Error("No se pudo conectar con el servidor. Comprueba que está en marcha.");
    }

    if (!respuesta.ok) {
        // El backend responde { "mensaje": "..." } con un texto pensado para el usuario
        // (código postal inválido, no encontrado, servicio caído...).
        let mensaje = `La API respondió con el estado ${respuesta.status}`;
        try {
            const cuerpo = await respuesta.json();
            if (cuerpo.mensaje) {
                mensaje = cuerpo.mensaje;
            }
        } catch {
            // Sin cuerpo JSON: se queda el mensaje genérico.
        }
        throw new Error(mensaje);
    }

    return respuesta.json();
}
