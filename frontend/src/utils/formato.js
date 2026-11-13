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

// Se crea una sola vez y se reutiliza: 2.95 → "2,95 €".
const formatoEuros = new Intl.NumberFormat("es-ES", {
    style: "currency",
    currency: "EUR",
});

export function formatearPrecio(precio) {
    return formatoEuros.format(precio);
}

// "2026-11-06" → "06/11/2026". Se trocea el texto en vez de usar new Date(),
// porque new Date("2026-11-06") se interpreta en UTC y en algunas zonas
// horarias mostraría el día anterior.
export function formatearFecha(fechaIso) {
    const [anio, mes, dia] = fechaIso.split("-");
    return `${dia}/${mes}/${anio}`;
}

export function formatearFormato(producto) {
    const contenido = formatearContenido(producto.contenido, producto.unidadMedida);

    if (producto.unidadesPack > 1) {
        return `${producto.unidadesPack} × ${contenido}`;
    }

    return contenido;
}

// 850 → "850 m"; 1234 → "1,2 km". Por debajo de 1 km se muestran metros.
export function formatearDistancia(metros) {
    if (metros < 1000) {
        return `${Math.round(metros)} m`;
    }

    return `${(metros / 1000).toLocaleString("es-ES", { maximumFractionDigits: 1 })} km`;
}
