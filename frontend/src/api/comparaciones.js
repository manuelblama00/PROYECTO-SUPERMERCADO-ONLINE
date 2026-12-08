const API_URL = import.meta.env.VITE_API_URL ?? "http://localhost:8080";

// cesta = { presupuesto: 12, codigoPostal: "41010", productos: [{ productoId: 1, cantidad: 2 }] }
export async function compararCesta(cesta) {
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
