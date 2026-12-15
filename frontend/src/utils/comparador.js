// El servidor ya ha aplicado las reglas de cantidad, formato y disponibilidad.
export function resumenPrecios(resultados) {
    const totales = resultados.filter(r => Number.isFinite(r.total)).map(r => Math.round(r.total * 100));
    const menor = Math.min(...totales);
    const mayor = Math.max(...totales);
    const comparar = totales.length >= 2;
    return {
        minimo: totales.length ? menor / 100 : null,
        ahorro: comparar ? (mayor - menor) / 100 : null,
        porcentaje: comparar && mayor > 0 ? (mayor - menor) / mayor : null,
    };
}

export const iconos = {
    "El Corte Inglés": "/cadenas/eci.svg",
    Mercadona: "/cadenas/mercadona.ico",
    DIA: "/cadenas/dia.ico",
};

// La API puede indicar los productos sin precio por su nombre o por su id.
// Si llega un id, se busca su nombre en el catálogo.
export function nombreSinPrecio(elemento, productos) {
    if (typeof elemento === "number") {
        const producto = productos.find(p => p.id === elemento);
        return producto ? producto.nombre : `Producto ${elemento}`;
    }
    if (typeof elemento === "object" && elemento !== null) {
        return elemento.nombre ?? `Producto ${elemento.productoId ?? elemento.id}`;
    }
    return elemento;
}
