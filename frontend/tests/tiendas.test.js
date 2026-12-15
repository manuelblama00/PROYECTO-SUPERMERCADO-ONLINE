import test from "node:test";
import assert from "node:assert/strict";
import { indicaciones, tiendasVisibles } from "../src/utils/tiendas.js";

const tiendas = [{cadena:"DIA", distanciaMetros:820}, {cadena:"Mercadona", distanciaMetros:400}];
test("ordena por distancia sin cambiar los datos del servidor", () => {
    assert.equal(tiendasVisibles(tiendas, "")[0].cadena, "Mercadona");
    assert.equal(tiendas[0].cadena, "DIA");
});
test("el filtro conserva únicamente la cadena solicitada", () => {
    assert.deepEqual(tiendasVisibles(tiendas, "DIA"), [tiendas[0]]);
    assert.deepEqual(tiendasVisibles(tiendas, "El Corte Inglés"), []);
});
test("cómo llegar solo transmite el destino", () => {
    const url = new URL(indicaciones({latitud:37.37, longitud:-6.01}));
    assert.equal(url.searchParams.get("destination"), "37.37,-6.01");
    assert.equal(url.searchParams.has("origin"), false);
});
