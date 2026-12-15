import { MAX_PRODUCTOS_CESTA, esCantidadValida } from "./cesta.js";

export function completarCesta(lista, ingredientes) {
    const siguiente = new Map(lista.map(item => [item.productoId, item]));
    for (const { productoId, envases } of ingredientes) {
        const previo = siguiente.get(productoId);
        if (previo && !esCantidadValida(previo.cantidad)) {
            throw new Error("Revisa las cantidades de tu cesta antes de continuar.");
        }
        if (!previo || Number(previo.cantidad) < envases) {
            siguiente.set(productoId, { ...previo, productoId, cantidad: String(envases) });
        }
    }
    if (siguiente.size > MAX_PRODUCTOS_CESTA) throw new Error("No hay espacio suficiente en tu cesta.");
    return [...siguiente.values()];
}

export function reloj(segundos) {
    const dos = n => String(n).padStart(2, "0");
    return dos(Math.floor(segundos / 60)) + ":" + dos(segundos % 60);
}
