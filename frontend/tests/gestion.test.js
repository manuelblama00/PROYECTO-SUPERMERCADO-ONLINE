import test, { after } from "node:test";
import assert from "node:assert/strict";
import { createElement } from "react";
import { renderToStaticMarkup } from "react-dom/server";
import { createServer } from "vite";

const servidor = await createServer({ server: { middlewareMode: true, hmr: false, watch: null }, logLevel: "silent" });
after(async () => servidor.close());
const api = await servidor.ssrLoadModule("/src/api/gestion.js");
const { default: Gestion } = await servidor.ssrLoadModule("/src/pages/Gestion.jsx");

async function simular(responder, accion) {
    const previo = globalThis.fetch;
    const peticiones = [];
    globalThis.fetch = async (url, opciones) => {
        peticiones.push({ url, opciones });
        return responder(url, opciones, peticiones.length);
    };
    try { await accion(peticiones); } finally { globalThis.fetch = previo; }
}
const respuesta = (datos, status = 200) => ({ ok: status < 400, status, json: async () => datos });

test("el acceso usa cookie, formulario y CSRF; la contraseña no va en la URL", async () => {
    await simular(url => respuesta(url.endsWith("/csrf") ? { headerName: "X-CSRF-TOKEN", token: "token-inicial" } : { autenticado: true }), async peticiones => {
        assert.equal((await api.entrarGestion("administrador", "clave-sintetica")).autenticado, true);
        assert.equal(peticiones.length, 3);
        const login = peticiones[1];
        assert.match(login.url, /\/login$/);
        assert.doesNotMatch(login.url, /clave/);
        assert.equal(login.opciones.credentials, "include");
        assert.equal(login.opciones.headers["X-CSRF-TOKEN"], "token-inicial");
        assert.equal(new URLSearchParams(login.opciones.body).get("password"), "clave-sintetica");
        assert.equal(peticiones[2].opciones.credentials, "include");
    });
});

test("una edición solicita el token vigente y envía la versión sin campos de lectura", async () => {
    await simular(url => respuesta(url.endsWith("/csrf") ? { headerName: "X-CSRF-TOKEN", token: "token-vigente" } : { id: 8 }), async peticiones => {
        await api.guardarPrecioGestion(1, { id: 8, productoId: 1, supermercado: "Tienda", tiendaId: 2, precio: 3,
            fechaConsulta: "2026-11-06", codigoPostal: "41010", fuenteUrl: "https://example.com", multiploCompra: 1, version: 4 });
        const envio = peticiones[1];
        assert.match(envio.url, /\/api\/precios\/8$/); assert.equal(envio.opciones.method, "PUT");
        assert.equal(envio.opciones.headers["X-CSRF-TOKEN"], "token-vigente");
        const cuerpo = JSON.parse(envio.opciones.body);
        assert.equal(cuerpo.version, 4); assert.equal(cuerpo.precio, 3);
        assert.equal("supermercado" in cuerpo, false); assert.equal("productoId" in cuerpo, false);
    });
});

test("el borrado transmite If-Match fuerte y acepta 204 sin intentar leer JSON", async () => {
    await simular(url => url.endsWith("/csrf") ? respuesta({ headerName: "X-CSRF-TOKEN", token: "t" })
        : { ok: true, status: 204, json: () => { throw new Error("Un 204 no tiene JSON"); } }, async peticiones => {
        assert.equal(await api.borrarProductoGestion({ id: 7, version: 3 }), null);
        assert.equal(peticiones[1].opciones.method, "DELETE");
        assert.equal(peticiones[1].opciones.headers["If-Match"], '"3"');
        assert.equal(peticiones[1].opciones.credentials, "include");
    });
});

test("conflicto y validación se comunican sin repetir una escritura", async () => {
    await simular(url => url.endsWith("/csrf") ? respuesta({ headerName: "X-CSRF-TOKEN", token: "t" })
        : respuesta({ mensaje: "Otro compañero ha editado", errores: [{ campo: "version", mensaje: "Actualiza los datos" }] }, 409), async peticiones => {
        await assert.rejects(api.guardarProductoGestion({ nombre: "Prueba" }), ex => ex.estado === 409 && /version: Actualiza/.test(ex.message));
        assert.equal(peticiones.filter(p => p.opciones.method === "POST").length, 1);
    });
});

test("una sesión caducada devuelve 401 al formulario de gestión", async () => {
    await simular(() => respuesta({ mensaje: "Inicia sesión" }, 401), async () => {
        await assert.rejects(api.preciosGestion(1), ex => ex.estado === 401 && ex.message === "Inicia sesión");
    });
});

test("la salida pasa por CSRF y el fallo de red conserva un mensaje legible", async () => {
    await simular(url => url.endsWith("/csrf") ? respuesta({ headerName: "X-CSRF-TOKEN", token: "t" }) : respuesta(null, 204), async peticiones => {
        await api.salirGestion(); assert.match(peticiones[1].url, /\/logout$/);
        assert.equal(peticiones[1].opciones.headers["X-CSRF-TOKEN"], "t");
    });
    await simular(() => { throw new Error("Red caída"); }, async () => {
        await assert.rejects(api.sesionGestion(), ex => ex.estado === 0 && /No se pudo conectar/.test(ex.message));
    });
});

test("gestión presenta acceso con etiquetas, contraseña oculta y sin credenciales prefijadas", () => {
    const html = renderToStaticMarkup(createElement(Gestion, { onCambio: () => {} }));
    assert.match(html, /Administración/);
    assert.match(html, /type="password"/); assert.match(html, /autoComplete="current-password"/i);
    assert.doesNotMatch(html, /clave-sintetica|admin-prueba/);
    assert.match(html, /fieldset disabled/);
});

test("las cinco rutas administrativas mantienen el acceso protegido", () => {
    for (const seccion of ["gestion-resumen", "gestion-precios", "gestion-productos", "gestion-csv", "gestion-registro"]) {
        const html = renderToStaticMarkup(createElement(Gestion, { seccion }));
        assert.match(html, /Iniciar sesión/);
        assert.doesNotMatch(html, /Guardar producto|Revisar archivo|Actividad reciente/);
    }
});
