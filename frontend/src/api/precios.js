import { ID_PRODUCTO_MUESTRA, MUESTRA_PRECIOS } from "./muestraPrecios";

const API_URL = import.meta.env.VITE_API_URL ?? "http://localhost:8080";

// true  → usa la muestra de src/api/muestraPrecios.js (sin backend).
// false → pide los precios a la API. Cambiarlo cuando Manuel confirme el endpoint.
const USAR_MUESTRA = false;

export async function obtenerPrecios(productoId) {
    if (USAR_MUESTRA) {
        return obtenerPreciosDeMuestra(productoId);
    }

    const respuesta = await fetch(`${API_URL}/api/productos/${productoId}/precios`);

    // 200 con lista o con [] → bien. 404 (producto inexistente) o 5xx → error.
    if (!respuesta.ok) {
        throw new Error(`La API respondió con el estado ${respuesta.status}`);
    }

    return respuesta.json();
}

// Imita a la API: la Nocilla devuelve la muestra y el resto de productos, [].
// La pequeña espera simula el tiempo de red para ver «Cargando precios...».
async function obtenerPreciosDeMuestra(productoId) {
    await new Promise(resolver => setTimeout(resolver, 400));
    return productoId === ID_PRODUCTO_MUESTRA ? MUESTRA_PRECIOS : [];
}
