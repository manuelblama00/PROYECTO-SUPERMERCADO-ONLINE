// Única puerta de entrada del frontend a la API de productos.
// Si cambia la URL o la forma de pedir los datos, solo se toca este archivo.

const API_URL = import.meta.env.VITE_API_URL ?? "http://localhost:8080";

export async function obtenerProductos() {
    const respuesta = await fetch(`${API_URL}/api/productos`);

    // fetch solo lanza una excepción por fallos de red. Un 404 o un 503
    // llegan como respuesta normal, así que hay que comprobarlo a mano.
    if (!respuesta.ok) {
        throw new Error(`La API respondió con el estado ${respuesta.status}`);
    }

    return respuesta.json();
}
