const API_URL = import.meta.env.VITE_API_URL ?? "http://localhost:8080";

export async function obtenerPreciosActuales() {
    const respuesta = await fetch(API_URL + "/api/productos/precios-actuales");
    if (!respuesta.ok) throw new Error("Precios no disponibles");
    return respuesta.json();
}
