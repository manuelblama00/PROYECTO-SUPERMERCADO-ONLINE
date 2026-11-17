import { EJEMPLO_COMPARACION } from "./ejemploComparacion";

const API_URL = import.meta.env.VITE_API_URL ?? "http://localhost:8080";

// true  → devuelve la respuesta de ejemplo de src/api/ejemploComparacion.js (sin backend).
// false → envía la cesta a POST /api/comparaciones. Cambiarlo cuando Manuel publique el endpoint.
const USAR_EJEMPLO = true;

// cesta = { presupuesto: 12, codigoPostal: "41010", productos: [{ productoId: 1, cantidad: 2 }] }
export async function compararCesta(cesta) {
    if (USAR_EJEMPLO) {
        // Pequeña espera para imitar la red y poder ver «Comparando precios...».
        await new Promise(resolver => setTimeout(resolver, 500));
        return EJEMPLO_COMPARACION;
    }

    let respuesta;
    try {
        respuesta = await fetch(`${API_URL}/api/comparaciones`, {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(cesta),
        });
    } catch {
        // fetch solo lanza una excepción cuando no hay conexión con el servidor (o por CORS).
        throw new Error("No se pudo conectar con el servidor. Comprueba que está en marcha.");
    }

    if (!respuesta.ok) {
        // El backend responde { "mensaje": "..." } en los errores (400, 503...).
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
