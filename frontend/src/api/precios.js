const API_URL = import.meta.env.VITE_API_URL ?? "http://localhost:8080";

export async function obtenerPrecios(productoId) {
    const respuesta = await fetch(`${API_URL}/api/productos/${productoId}/precios`);

    // 200 con lista o con [] → bien. 404 (producto inexistente) o 5xx → error.
    if (!respuesta.ok) {
        throw new Error(`La API respondió con el estado ${respuesta.status}`);
    }

    return respuesta.json();
}

export async function obtenerPreciosActuales() {
    const respuesta = await fetch(API_URL + "/api/productos/precios-actuales");
    if (!respuesta.ok) throw new Error("Precios no disponibles");
    return respuesta.json();
}
