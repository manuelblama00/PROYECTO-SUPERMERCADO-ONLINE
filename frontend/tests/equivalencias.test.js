import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { marcaPorFuente } from "../src/utils/equivalencias.js";

test("cada básico tiene tres fuentes identificadas para el mismo formato", () => {
    const archivo = new URL("../../specs/009-ingredientes/basicos.csv", import.meta.url);
    const filas = readFileSync(archivo, "utf8").trim().split(/\r?\n/).slice(1);
    const grupos = new Map();
    for (const fila of filas) {
        const campos = fila.split(";");
        const clave = campos.slice(0, 5).join(";");
        const marca = marcaPorFuente({ marca: campos[1] }, campos[11]);
        assert.match(marca, /^(Hacendado|Dia .+|El Corte Inglés)$/);
        if (!grupos.has(clave)) grupos.set(clave, []);
        grupos.get(clave).push(campos[7]);
    }
    assert.equal(grupos.size, 8);
    for (const tiendas of grupos.values()) assert.deepEqual(tiendas.sort(), ["DIA", "El Corte Inglés", "Mercadona"]);
});

test("no atribuye una marca a fuentes cambiadas ni a productos idénticos", () => {
    assert.equal(marcaPorFuente({ marca: "Equivalente" }, "otra"), "Marca por confirmar");
    assert.equal(marcaPorFuente({ marca: "Fonter" }, "otra"), null);
});

test("los envases del lote 4.1 coinciden con el recetario y tienen tres precios documentados", () => {
    const csv = new URL("../../specs/011-recetario/ingredientes.csv", import.meta.url);
    const libro = new URL("../../backend/src/main/resources/recetario.json", import.meta.url);
    const { ingredientes, platos } = JSON.parse(readFileSync(libro, "utf8"));
    const filas = readFileSync(csv, "utf8").trim().split(/\r?\n/).slice(1);
    const grupos = new Map();
    for (const fila of filas) {
        const [nombre, marca, contenido, unidad, pack, ean, foto, tienda, precio,,, fuente] = fila.split(";");
        assert.deepEqual(ingredientes[nombre], { marca, contenido: Number(contenido), unidad, pack: Number(pack) });
        assert.equal(ean, "");
        assert.match(foto, /^https:/);
        assert.match(fuente, /^https:/);
        assert.ok(Number(precio) > 0);
        assert.equal(marca, "Equivalente");
        assert.notEqual(marcaPorFuente({ marca }, fuente), "Marca por confirmar");
        if (!grupos.has(nombre)) grupos.set(nombre, []);
        grupos.get(nombre).push(tienda);
    }
    assert.equal(grupos.size, 27);
    for (const tiendas of grupos.values()) assert.deepEqual(tiendas.sort(), ["DIA", "El Corte Inglés", "Mercadona"]);
    const usados = new Set(platos.flatMap(p => Object.keys(p.porPersona)));
    assert.deepEqual(usados, new Set(Object.keys(ingredientes)));
});
