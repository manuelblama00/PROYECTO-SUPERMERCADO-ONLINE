import test, { after } from "node:test";
import assert from "node:assert/strict";
import { createElement } from "react";
import { renderToStaticMarkup } from "react-dom/server";
import { createServer } from "vite";

const servidor = await createServer({ server: { middlewareMode: true, hmr: false, watch: null }, logLevel: "silent" });
after(async () => servidor.close());
const api = await servidor.ssrLoadModule("/src/api/gestion.js");
const { default: ImportacionCsv, ResumenCsv, ReciboCsv } = await servidor.ssrLoadModule("/src/components/ImportacionCsv.jsx");
const archivo = new File(["nombre;precio\nProducto;1,25"], "datos.csv", { type: "text/csv" });
const respuesta = (datos, status = 200) => ({ ok: status < 400, status, json: async () => datos });
async function simular(responder, accion) {
    const anterior = globalThis.fetch; const peticiones = [];
    globalThis.fetch = async (url, opciones) => { peticiones.push({ url, opciones }); return responder(url, opciones); };
    try { await accion(peticiones); } finally { globalThis.fetch = anterior; }
}
const revision = cambios => ({ valido: true, sha256: "a".repeat(64), filas: 2, productosNuevos: 1,
    preciosNuevos: 2, filasSinCambios: 0, yaImportado: false, avisos: [], errores: [], erroresTruncados: false, ...cambios });

test("la revisión envía el archivo original como multipart con cookie y CSRF", async () => {
    await simular(url => respuesta(url.endsWith("/csrf") ? { headerName: "X-CSRF-TOKEN", token: "token-csv" } : revision()), async peticiones => {
        assert.equal((await api.revisarCsv(archivo)).productosNuevos, 1);
        assert.equal(peticiones.length, 2);
        const envio = peticiones[1]; assert.match(envio.url, /\/csv\/revisar$/);
        assert.equal(envio.opciones.method, "POST"); assert.equal(envio.opciones.credentials, "include");
        assert.equal(envio.opciones.headers["X-CSRF-TOKEN"], "token-csv");
        assert.equal(envio.opciones.headers["Content-Type"], undefined);
        assert.ok(envio.opciones.body instanceof FormData);
        assert.equal(await envio.opciones.body.get("archivo").text(), await archivo.text());
        assert.equal(envio.opciones.body.has("sha256"), false);
    });
});
test("confirmar añade la huella revisada sin transformar el archivo", async () => {
    await simular(url => respuesta(url.endsWith("/csrf") ? { headerName: "X-CSRF-TOKEN", token: "t" } : { id: 1 }, 200), async peticiones => {
        await api.confirmarCsv(archivo, "a".repeat(64));
        assert.match(peticiones[1].url, /\/importaciones\/csv$/);
        assert.equal(peticiones[1].opciones.body.get("sha256"), "a".repeat(64));
        assert.equal(peticiones[1].opciones.body.get("archivo").name, "datos.csv");
    });
});
test("un conflicto conserva los detalles por registro y no repite la carga", async () => {
    await simular(url => url.endsWith("/csrf") ? respuesta({ headerName: "X-CSRF-TOKEN", token: "t" })
        : respuesta({ mensaje: "Corrige el archivo", errores: [{ registro: 2, campo: "precio", mensaje: "Ya existe otro importe" }], erroresTruncados: true }, 409), async peticiones => {
        await assert.rejects(api.confirmarCsv(archivo, "a".repeat(64)), ex => ex.estado === 409
            && ex.errores[0].registro === 2 && ex.erroresTruncados && ex.message === "Corrige el archivo");
        assert.equal(peticiones.filter(p => p.opciones.method === "POST").length, 1);
    });
});
test("sesión caducada y tamaño excesivo se comunican con su estado", async () => {
    for (const estado of [401, 413]) await simular(url => url.endsWith("/csrf") ? respuesta({ headerName: "X-CSRF-TOKEN", token: "t" })
        : respuesta({ mensaje: estado === 401 ? "Inicia sesión" : "Supera 1 MiB" }, estado), async () => {
        await assert.rejects(api.revisarCsv(archivo), ex => ex.estado === estado);
    });
});
test("la plantilla se descarga con sesión como archivo, sin interpretarla como JSON", async () => {
    const blob = new Blob(["\uFEFFnombre;marca\r\n"], { type: "text/csv" });
    await simular(() => ({ ok: true, status: 200, blob: async () => blob }), async peticiones => {
        assert.equal(await (await api.descargarPlantillaCsv()).text(), await blob.text());
        assert.equal(peticiones[0].opciones.credentials, "include"); assert.match(peticiones[0].url, /\/plantilla$/);
    });
});
test("la pantalla inicial exige archivo y revisión antes de mostrar confirmación", () => {
    const html = renderToStaticMarkup(createElement(ImportacionCsv, { deshabilitado: false, onActividad: () => {}, onErrorSesion: () => {}, onImportado: () => {} }));
    assert.match(html, /Importar productos y precios/); assert.match(html, /Revisar archivo/);
    assert.doesNotMatch(html, /Confirmar importación/); assert.match(html, /1\.000 filas/);
});
test("la revisión con errores no presenta éxito y escapa los mensajes como texto", () => {
    const html = renderToStaticMarkup(createElement(ResumenCsv, { revision: revision({ valido: false, erroresTruncados: true,
        errores: [{ registro: 2, campo: "nombre", mensaje: "<script>alert(1)</script>" }] }) }));
    assert.match(html, /No se ha guardado ninguna fila/); assert.match(html, /Registro 2/); assert.match(html, /primeros 50 errores/);
    assert.doesNotMatch(html, /<script>/); assert.match(html, /&lt;script&gt;/);
});
test("un recibo repetido explica que sus contadores son históricos", () => {
    const html = renderToStaticMarkup(createElement(ReciboCsv, { recibo: { id: 1, instante: "2026-11-06T12:00:00Z", productosCreados: 1, preciosCreados: 2, filasSinCambios: 0, repetido: true } }));
    assert.match(html, /Archivo ya importado/); assert.match(html, /históricos/); assert.match(html, /correcciones o eliminaciones posteriores se conservan/);
});
