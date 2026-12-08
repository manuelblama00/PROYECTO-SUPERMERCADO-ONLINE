export const MAX_PRODUCTOS_CESTA = 100;
export const MAX_CANTIDAD = 999;

export function esCantidadValida(texto) {
    const cantidad = Number(texto);
    return /^[0-9]+$/.test(texto) && Number.isInteger(cantidad)
        && cantidad >= 1 && cantidad <= MAX_CANTIDAD;
}

export function leerPresupuesto(texto) {
    if (!/^[0-9]+([.,][0-9]{1,2})?$/.test(texto)) {
        return null;
    }
    const importe = Number(texto.replace(",", "."));
    return Number.isFinite(importe) && importe >= 0.01 && importe <= 9999999.99 ? importe : null;
}

export function esCodigoPostalValido(texto) {
    return /^(0[1-9]|[1-4][0-9]|5[0-2])[0-9]{3}$/.test(texto.trim());
}
