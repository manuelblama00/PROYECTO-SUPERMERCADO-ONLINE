import test, { after } from "node:test";
import assert from "node:assert/strict";
import { createElement } from "react";
import { renderToStaticMarkup } from "react-dom/server";
import { createServer } from "vite";

const servidor = await createServer({ server: { middlewareMode: true, hmr: false, watch: null }, logLevel: "silent" });
after(async () => servidor.close());
const api = await servidor.ssrLoadModule("/src/api/gestion.js");
const { cambiosPropuesta, verificarPreciosPropuesta } = await servidor.ssrLoadModule("/src/utils/asistente.js");
const { default: Asistente, PropuestaAhorro } = await servidor.ssrLoadModule("/src/components/AsistenteAhorro.jsx");
const productos = [{ id: 1, nombre: "Café de prueba" }, { id: 2, nombre: "Agua de prueba" }];
const cesta = { presupuesto: 10, productos: [{ productoId: 1, cantidad: 2 }, { productoId: 2, cantidad: 1 }] };
const propuesta = { productos: [{ productoId: 1, cantidad: 1 }, { productoId: 2, cantidad: 1 }],
    totalOriginal: 11.62, totalPropuesto: 7.67, ahorro: 3.95, dentroPresupuesto: true,
    explicacion: "Menos café", resultadosOriginales: [{ total: 11.62 }], resultados: [] };
async function simular(responder, accion) {
    const anterior = globalThis.fetch; const peticiones = [];
    globalThis.fetch = async (url, opciones) => { peticiones.push({ url, opciones }); return responder(url, opciones); };
    try { await accion(peticiones); } finally { globalThis.fetch = anterior; }
}
const respuesta = (datos, status = 200) => ({ ok: status < 400, status, json: async () => datos });

test("la consulta reutiliza sesión y CSRF y envía el consentimiento y los imprescindibles", async () => {
    await simular(url => respuesta(url.endsWith("/csrf") ? { headerName: "X-CSRF-TOKEN", token: "token-prueba" } : { propuesta }), async peticiones => {
        const datos = { cesta, imprescindibles: [2], consentimiento: true };
        await api.solicitarAhorro(datos);
        assert.equal(peticiones.length, 2);
        const envio = peticiones[1]; assert.match(envio.url, /\/api\/asistente\/ahorro$/);
        assert.equal(envio.opciones.method, "POST"); assert.equal(envio.opciones.credentials, "include");
        assert.equal(envio.opciones.headers["X-CSRF-TOKEN"], "token-prueba");
        assert.deepEqual(JSON.parse(envio.opciones.body), datos);
        assert.equal(envio.opciones.headers.Authorization, undefined);
    });
});
test("401 y cuota agotada se comunican sin reintentos", async () => {
    for (const estado of [401, 429, 503]) {
        await simular(url => url.endsWith("/csrf") ? respuesta({ headerName: "X-CSRF-TOKEN", token: "t" })
            : respuesta({ mensaje: "Aviso del asistente" }, estado), async peticiones => {
            await assert.rejects(api.solicitarAhorro({ cesta }), error => error.estado === estado);
            assert.equal(peticiones.length, 2);
        });
    }
});
test("la pantalla muestra consentimiento, privacidad e imprescindibles sin enviar automáticamente", () => {
    const html = renderToStaticMarkup(createElement(Asistente, { cesta, productos, onAplicar() {} }));
    assert.match(html, /Cierra el candado/); assert.match(html, /Acepto enviar esta cesta/);
    assert.match(html, /No se enviarán mi código postal/); assert.doesNotMatch(html, /Administrador/);
    assert.match(html, /<button[^>]*disabled/); assert.match(html, /OpenRouter/);
    assert.doesNotMatch(html, /Confirmar y aplicar/);
});
test("la propuesta distingue ahorro, presupuesto y retirada sin ejecutar HTML generado", () => {
    const html = renderToStaticMarkup(createElement(PropuestaAhorro, { cesta,
        propuesta: { ...propuesta, explicacion: "<script>alert(1)</script>", dentroPresupuesto: false }, productos, ocupado: false, onAplicar() {} }));
    assert.match(html, /3,95/); assert.match(html, /todavía supera tu presupuesto/);
    assert.match(html, /Confirmar y aplicar a mi lista/); assert.match(html, /precios registrados/);
    assert.doesNotMatch(html, /<script>/); assert.match(html, /&lt;script&gt;/);
    assert.deepEqual(cambiosPropuesta(cesta, { productos: [{ productoId: 2, cantidad: 1 }] }), [{ productoId: 1, antes: 2, despues: 0 }]);
});
test("antes de aplicar se verifican ambas cestas sin volver a consumir IA", async () => {
    await simular((_url, opciones) => respuesta(JSON.parse(opciones.body).productos[0].cantidad === 2
        ? propuesta.resultadosOriginales : propuesta.resultados), async peticiones => {
        await verificarPreciosPropuesta(cesta, propuesta); assert.equal(peticiones.length, 2);
        assert.ok(peticiones.every(p => p.url.endsWith("/api/comparaciones")));
    });
});
test("un cambio de precio o fuente en cualquiera de las cestas impide aplicar", async () => {
    for (const cambioOriginal of [true, false]) {
        await simular((_url, opciones) => {
            const original = JSON.parse(opciones.body).productos[0].cantidad === 2;
            return respuesta(original === cambioOriginal ? [{ total: 99 }] : original ? propuesta.resultadosOriginales : propuesta.resultados);
        }, async () => { await assert.rejects(verificarPreciosPropuesta(cesta, propuesta), /han cambiado/); });
    }
});
test("un error de red durante la comprobación impide aplicar", async () => {
    await simular(() => { throw new Error("sin conexión"); }, async () => {
        await assert.rejects(verificarPreciosPropuesta(cesta, propuesta), /No se pudo conectar/);
    });
});

test("la cesta ofrece un candado por producto y diferencia las cantidades protegidas", async () => {
    const { default: ListaCompra } = await servidor.ssrLoadModule("/src/components/ListaCompra.jsx");
    const lista = cesta.productos.map(item => ({ ...item, cantidad: String(item.cantidad), protegido: item.productoId === 1 }));
    const html = renderToStaticMarkup(createElement(ListaCompra, { lista, productos }));
    assert.equal(html.match(/aria-label="Mantener cantidad de/g).length, 2);
    assert.match(html, /aria-pressed="true"[^>]+Café de prueba/);
    assert.match(html, /aria-pressed="false"[^>]+Agua de prueba/);
    assert.doesNotMatch(html, /Aplicar ahorro/);
});
