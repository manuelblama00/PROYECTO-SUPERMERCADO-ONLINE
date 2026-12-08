import test, { after } from "node:test";
import assert from "node:assert/strict";
import { createElement } from "react";
import { renderToStaticMarkup } from "react-dom/server";
import { createServer } from "vite";
import { esCantidadValida, leerPresupuesto, esCodigoPostalValido } from "../src/utils/cesta.js";

const servidor = await createServer({ server: { middlewareMode: true, hmr: false, watch: null }, logLevel: "silent" });
after(async () => servidor.close());
const { default: Resultados } = await servidor.ssrLoadModule("/src/components/ResultadosComparacion.jsx");
const { compararCesta } = await servidor.ssrLoadModule("/src/api/comparaciones.js");
const productos = [{ id: 1, nombre: "Agua de prueba" }];

function representar(resultados) {
    return renderToStaticMarkup(createElement(Resultados, { resultados, presupuesto: 12, productos }));
}

function resultado(cambios = {}) {
    return { supermercado: "Tienda A", total: 3, superaPresupuesto: false,
        productosSinPrecio: [], incidencias: [], observaciones: [], ...cambios };
}

test("cantidades fraccionarias, negativas y fuera de límite se rechazan", () => {
    for (const valor of ["", "0", "-1", "1.5", "1,5", "1000", "Infinity", "2e2"]) {
        assert.equal(esCantidadValida(valor), false, valor);
    }
    assert.equal(esCantidadValida("1"), true);
    assert.equal(esCantidadValida("999"), true);
});

test("presupuesto con coma y punto respeta precisión y límites", () => {
    assert.equal(leerPresupuesto("12,50"), 12.5);
    assert.equal(leerPresupuesto("0.01"), 0.01);
    assert.equal(leerPresupuesto("9999999.99"), 9999999.99);
    for (const valor of ["0", "-1", "1.234", "10000000", "Infinity", "1e3"]) {
        assert.equal(leerPresupuesto(valor), null, valor);
    }
});

test("código postal distingue provincias válidas y límites", () => {
    assert.equal(esCodigoPostalValido("41010"), true);
    assert.equal(esCodigoPostalValido("52999"), true);
    for (const valor of ["00000", "53000", "4101", "410100", "abcde"]) {
        assert.equal(esCodigoPostalValido(valor), false);
    }
});

test("la comparación envía cada cesta al backend con POST", async () => {
    const anterior = globalThis.fetch;
    const peticiones = [];
    globalThis.fetch = async (url, opciones) => {
        peticiones.push({ url, opciones });
        const cesta = JSON.parse(opciones.body);
        return { ok: true, json: async () => [resultado({ total: cesta.productos[0].cantidad * 3 })] };
    };
    try {
        const cesta = { presupuesto: 12, codigoPostal: "41010", productos: [{ productoId: 1, cantidad: 1 }] };
        assert.equal((await compararCesta(cesta))[0].total, 3);
        assert.equal((await compararCesta({ ...cesta, productos: [{ productoId: 1, cantidad: 2 }] }))[0].total, 6);
        assert.equal(peticiones.length, 2);
        assert.match(peticiones[0].url, /\/api\/comparaciones$/);
        assert.equal(peticiones[0].opciones.method, "POST");
        assert.equal(peticiones[0].opciones.headers["Content-Type"], "application/json");
        assert.deepEqual(JSON.parse(peticiones[0].opciones.body), cesta);
    } finally { globalThis.fetch = anterior; }
});

test("la API comunica el fallo de MySQL y el de conexión", async () => {
    const anterior = globalThis.fetch;
    try {
        globalThis.fetch = async () => ({ ok: false, status: 503, json: async () => ({ mensaje: "Datos temporalmente no disponibles" }) });
        await assert.rejects(compararCesta({}), /Datos temporalmente no disponibles/);
        globalThis.fetch = async () => { throw new Error("Red caída"); };
        await assert.rejects(compararCesta({}), /No se pudo conectar/);
    } finally { globalThis.fetch = anterior; }
});

test("sin tiendas se presenta un aviso", () => {
    assert.match(representar([]), /Todavía no hay supermercados registrados/);
});

test("una condición de venta tiene su mensaje y conserva el precio ausente separado", () => {
    const html = representar([resultado({ total: null, superaPresupuesto: null,
        incidencias: [{ productoId: 1, codigo: "MULTIPLO_COMPRA", mensaje: "Se vende en múltiplos de 6" }] })]);
    assert.match(html, /Cesta incompleta/);
    assert.match(html, /Agua de prueba/);
    assert.match(html, /múltiplos de 6/);
    assert.doesNotMatch(html, /Sin precio/);
    assert.doesNotMatch(html, /Más barato/);
    const sinPrecio = representar([resultado({ total: null, superaPresupuesto: null, productosSinPrecio: [1] })]);
    assert.match(sinPrecio, /Sin precio en este código postal/);
    assert.match(sinPrecio, /Agua de prueba/);
});

test("los empates completos se marcan y las cestas incompletas se excluyen", () => {
    const html = representar([resultado(), resultado({ supermercado: "Tienda B" }),
        resultado({ supermercado: "Tienda C", total: null, superaPresupuesto: null, productosSinPrecio: [1] })]);
    assert.equal((html.match(/Más barato/g) ?? []).length, 2);
    assert.match(representar([resultado()]), /Más barato/);
});

test("se muestran fecha y fuente y se descartan enlaces de protocolos peligrosos", () => {
    const observacion = { productoId: 1, precioUnitario: 3, cantidad: 1, subtotal: 3,
        fechaConsulta: "2026-11-06", fuenteUrl: "https://example.com/producto", multiploCompra: 1 };
    const html = representar([resultado({ observaciones: [observacion] })]);
    assert.match(html, /06\/11\/2026/);
    assert.match(html, /href="https:\/\/example.com\/producto"/);
    assert.doesNotMatch(representar([resultado({ observaciones: [{ ...observacion, fuenteUrl: "javascript:alert(1)" }] })]), /href=/);
});
