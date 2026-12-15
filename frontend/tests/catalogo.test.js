import test from "node:test";
import assert from "node:assert/strict";
import { filtrarProductos, conPrecios, ordenarProductos } from "../src/utils/catalogo.js";

const cafe = { nombre: "Café molido", marca: "Saimaza", categoria: "Desayunos" };
const leche = { nombre: "Leche", marca: "Asturiana", categoria: "Lácteos" };
const nuevo = { nombre: "Pan", marca: "Local" };
const productos = [cafe, leche, nuevo];

test("combina nombre, marca y categoría sin distinguir mayúsculas ni tildes", () => {
    assert.deepEqual(filtrarProductos(productos, "  SAIMAZA   cafe ", "Desayunos"), [cafe]);
    assert.deepEqual(filtrarProductos(productos, "café", "Lácteos"), []);
});
test("no oculta productos sin clasificar ni altera el catálogo original", () => {
    assert.deepEqual(filtrarProductos(productos, "", "Sin categoría"), [nuevo]);
    assert.deepEqual(filtrarProductos(productos, "", ""), [cafe, leche, nuevo]);
});

const lote = conPrecios([{id:1,...cafe}, {id:2,...leche}, {id:3,...nuevo}], [
    {productoId:1, precio:3}, {productoId:1, precio:4}, {productoId:2, precio:1},
]);
test("agrupa los precios sin perder productos sin observaciones", () => {
    assert.deepEqual(lote.map(p => p.precios.length), [2,1,0]);
});
test("ordena por el mínimo de cada producto y deja los desconocidos al final", () => {
    assert.deepEqual(ordenarProductos(lote,"menor").map(p => p.id), [2,1,3]);
    assert.deepEqual(ordenarProductos(lote,"mayor").map(p => p.id), [1,2,3]);
    assert.deepEqual(lote.map(p => p.id), [1,2,3]);
});
test("busca y ordena por nombre en todo el catálogo antes de limitar las tarjetas", () => {
    const todos = [...Array(25).fill(nuevo), leche, cafe];
    assert.equal(ordenarProductos(todos, "nombre")[0], cafe);
    assert.deepEqual(filtrarProductos(todos, "saimaza", ""), [cafe]);
});
