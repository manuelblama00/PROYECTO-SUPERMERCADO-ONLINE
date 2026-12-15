import test from "node:test";
import assert from "node:assert/strict";
import { readFile } from "node:fs/promises";
import { createHash } from "node:crypto";
import { completarCesta, reloj } from "../src/utils/receta.js";
import { pasosDe } from "../src/utils/pasos.js";

test("se conservan productos y solo se completan envases ausentes", () => {
    const lista = [{ productoId: 2, cantidad: "4" }, { productoId: 3, cantidad: "1" }];
    const pedido = [{ productoId: 1, envases: 1 }, { productoId: 2, envases: 2 }, { productoId: 3, envases: 3 }];
    const resultado = completarCesta(lista, pedido);
    assert.deepEqual(resultado, [lista[0], { productoId: 3, cantidad: "3" }, { productoId: 1, cantidad: "1" }]);
    assert.deepEqual(completarCesta(resultado, pedido), resultado);
    assert.equal(lista[1].cantidad, "1");
});

test("se rechaza una cesta excesiva o una cantidad pendiente de corregir", () => {
    const llena = Array.from({ length: 100 }, (_, productoId) => ({ productoId, cantidad: "1" }));
    assert.throws(() => completarCesta(llena, [{ productoId: 100, envases: 1 }]));
    assert.throws(() => completarCesta([{ productoId: 1, cantidad: "" }], [{ productoId: 1, envases: 1 }]));
});

test("la cuenta atrás muestra minutos y segundos", () => {
    assert.equal(reloj(0), "00:00");
    assert.equal(reloj(61), "01:01");
    assert.equal(reloj(900), "15:00");
});

test("cada instrucción y variante tiene título, temporizador y fotografía propia", async () => {
    const libro = JSON.parse(await readFile("../backend/src/main/resources/recetario.json", "utf8"));
    const fotos = new Set();
    for (const plato of libro.platos) {
        const opciones = [plato];
        const otra = libro.alternativas[plato.nombre];
        if (otra) opciones.push({ ...plato, electrodomesticos: [otra.equipo], pasosDetalle: otra.pasos });
        for (const opcion of opciones) {
            for (const paso of pasosDe(opcion)) {
                assert.ok(paso.titulo && paso.texto && Number.isInteger(paso.minutos));
                const img = await readFile("public" + paso.foto);
                assert.equal(img.toString("ascii", 8, 12), "WEBP");
                const hash = createHash("sha256").update(img).digest("hex");
                assert.ok(!fotos.has(hash), paso.foto);
                fotos.add(hash);
            }
        }
    }
    assert.equal(fotos.size, 178);
});

test("añadir envases desde una receta conserva el candado de ahorro", () => {
    const lista = [{ productoId: 1, cantidad: "1", protegido: true }];
    const [item] = completarCesta(lista, [{ productoId: 1, envases: 3 }]);
    assert.deepEqual(item, { productoId: 1, cantidad: "3", protegido: true });
});
