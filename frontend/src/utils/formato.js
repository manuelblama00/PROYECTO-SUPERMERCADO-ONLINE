// La base de datos guarda los formatos normalizados (1 L = 1000 ml, 1 kg = 1000 g).
// Estas funciones solo cambian cómo se muestran, nunca el dato guardado.

const CONVERSIONES = {
    ml: { unidad: "L", factor: 1000 },
    g: { unidad: "kg", factor: 1000 },
};

function formatearNumero(numero) {
    return numero.toLocaleString("es-ES", { maximumFractionDigits: 3 });
}

export function formatearContenido(contenido, unidadMedida) {
    const cantidad = Number(contenido);
    const conversion = CONVERSIONES[unidadMedida];

    if (conversion && cantidad >= conversion.factor) {
        return `${formatearNumero(cantidad / conversion.factor)} ${conversion.unidad}`;
    }

    return `${formatearNumero(cantidad)} ${unidadMedida}`;
}

export function formatearFormato(producto) {
    const contenido = formatearContenido(producto.contenido, producto.unidadMedida);

    if (producto.unidadesPack > 1) {
        return `${producto.unidadesPack} × ${contenido}`;
    }

    return contenido;
}
