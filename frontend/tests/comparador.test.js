import test from "node:test";
import assert from "node:assert/strict";
import { resumenPrecios } from "../src/utils/comparador.js";

const resumen = (...valores) => resumenPrecios(valores.map(total => ({ total })));

test("el ahorro toma como referencia la cesta completa más cara", () => {
    const { minimo, ahorro, porcentaje } = resumen(21.01, null, 15.47, 16.75);
    assert.equal(minimo, 15.47);
    assert.equal(ahorro, 5.54);
    assert.equal((porcentaje * 100).toFixed(1), "26.4");
});
test("sin dos cadenas completas no se inventa un ahorro", () => {
    assert.deepEqual(resumen(null, 4), { minimo:4, ahorro:null, porcentaje:null });
    assert.equal(resumen(null, null).minimo, null);
    assert.equal(resumen().minimo, null);
});
test("un empate completo da ahorro cero", () => {
    assert.deepEqual(resumen(4.2, 4.2), { minimo:4.2, ahorro:0, porcentaje:0 });
});
