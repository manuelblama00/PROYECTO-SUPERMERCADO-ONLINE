import { createHash } from "node:crypto";
import test, { after } from "node:test";
import assert from "node:assert/strict";
import { createElement } from "react";
import { renderToStaticMarkup } from "react-dom/server";
import { createServer } from "vite";

const servidor = await createServer({ server: { middlewareMode: true, hmr: false, watch: null }, logLevel: "silent" });
after(async () => servidor.close());
const { default: Cabecera } = await servidor.ssrLoadModule("/src/components/Cabecera.jsx");
const { default: Planificador } = await servidor.ssrLoadModule("/src/pages/Planificador.jsx");

test("la cabecera marca la sección y oculta la administración", () => {
    const html = renderToStaticMarkup(createElement(Cabecera, { vista: "plan" }));
    assert.match(html, /Mi cesta/);
    assert.match(html, /aria-pressed="true"[^>]*><svg[^]*?<\/svg>Planificador IA/);
    for (const texto of ["Productos y precios", "Importar CSV", "Registro de cambios"]) {
        assert.ok(!html.includes(texto));
    }
});

test("el planificador empieza con dos platos y controles accesibles", () => {
    const html = renderToStaticMarkup(createElement(Planificador));
    assert.match(html, /2 personas/);
    assert.equal(html.match(/class="vajilla"/g).length, 2);
    assert.match(html, /Añadir persona/);
    assert.match(html, /Continuar/);
});

test("cada receta tiene una foto local diferente", async () => {
    const { readFile } = await import("node:fs/promises");
    const { fotoReceta } = await servidor.ssrLoadModule("/src/utils/fotoReceta.js");
    const libro = JSON.parse(await readFile("../backend/src/main/resources/recetario.json", "utf8"));
    const fotos = new Set();
    for (const plato of libro.platos) {
        const archivo = await readFile("public" + fotoReceta(plato.nombre));
        assert.equal(archivo.toString("ascii", 8, 12), "WEBP");
        fotos.add(createHash("sha256").update(archivo).digest("hex"));
    }
    assert.equal(fotos.size, libro.platos.length);
});

test("la IA requiere consentimiento y en espera no se repite el envío", async () => {
    const { default: GenerarMenu } = await servidor.ssrLoadModule("/src/pages/GenerarMenu.jsx");
    const render = props => renderToStaticMarkup(createElement(GenerarMenu, props));
    assert.match(render({ acepta: false }), /<button disabled="">Generar con IA/);
    assert.match(render({ acepta: false }), /Crear menú clásico/);
    assert.match(render({ acepta: true }), /<button>Generar con IA/);
    assert.doesNotMatch(render({ ocupado: true }), /<button/);
    assert.match(render({ error: "Revisa tu cocina" }), /role="alert">Revisa tu cocina/);
});

test("la ficha se puede abrir en los 58 platos y sus variantes", async () => {
    const { readFile } = await import("node:fs/promises");
    const { default: Receta } = await servidor.ssrLoadModule("/src/pages/Receta.jsx");
    const libro = JSON.parse(await readFile("../backend/src/main/resources/recetario.json", "utf8"));
    for (const plato of libro.platos) {
        const opciones = [plato];
        const alternativa = libro.alternativas[plato.nombre];
        if (alternativa) opciones.push({ ...plato, electrodomesticos: [alternativa.equipo], pasosDetalle: alternativa.pasos });
        for (const opcion of opciones) {
            const ingredientes = Object.entries(plato.porPersona).map(([nombre, necesario], productoId) => ({
                productoId, nombre, unidad: "g", raciones: [{ necesario, envases: 1 }]
            }));
            const menu = { dias: [opcion], ingredientesPorDia: [ingredientes], costePorRacion: [2] };
            const html = renderToStaticMarkup(createElement(Receta, { menu, dia: 0, personas: 1 }));
            assert.ok(html.includes(plato.nombre));
            assert.equal(html.match(/type="checkbox"/g).length, ingredientes.length);
            assert.match(html, /Empezar a cocinar/);
        }
    }
});
