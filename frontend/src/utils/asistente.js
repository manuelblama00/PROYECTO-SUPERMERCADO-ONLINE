import { compararCesta } from "../api/comparaciones";

export function cambiosPropuesta(cesta, propuesta) {
    return cesta.productos.map(original => ({
        productoId: original.productoId,
        antes: original.cantidad,
        despues: propuesta.productos.find(p => p.productoId === original.productoId)?.cantidad ?? 0,
    })).filter(cambio => cambio.antes !== cambio.despues);
}

// Comprueba también los productos retirados: su precio puede cambiar el ahorro anunciado.
export async function verificarPreciosPropuesta(cesta, propuesta) {
    const [original, nueva] = await Promise.all([
        compararCesta(cesta), compararCesta({ ...cesta, productos: propuesta.productos }),
    ]);
    if (JSON.stringify(original) !== JSON.stringify(propuesta.resultadosOriginales)
        || JSON.stringify(nueva) !== JSON.stringify(propuesta.resultados)) {
        throw new Error("Los precios o las condiciones han cambiado. Solicita otra propuesta antes de aplicarla.");
    }
}
