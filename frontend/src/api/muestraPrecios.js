// MUESTRA TEMPORAL de precios (Nocilla 360 g), mientras no esté la API.
// Se usa solo si USAR_MUESTRA es true en src/api/precios.js.
// Cuando la API esté confirmada, se puede borrar este archivo.

// id que tiene la Nocilla 360 g en la tabla producto de tu MySQL.
// Compruébalo con: SELECT id, nombre FROM producto;
export const ID_PRODUCTO_MUESTRA = 1;

// Mismo formato que devolverá GET /api/productos/{id}/precios.
export const MUESTRA_PRECIOS = [
    {
        supermercado: "Mercadona",
        precio: 2.95,
        fechaConsulta: "2026-11-06",
    },
    {
        supermercado: "DIA",
        precio: 3.99,
        fechaConsulta: "2026-11-06",
    },
];
