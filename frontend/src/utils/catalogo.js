function normalizar(texto) {
    return texto.normalize("NFD").replace(/\p{M}/gu, "").toLowerCase().trim();
}

export function categoriaDe(producto) {
    return producto.categoria || "Sin categoría";
}

export function filtrarProductos(productos, busqueda, categoria) {
    const palabras = normalizar(busqueda).split(/\s+/);
    return productos.filter(producto => {
        if (categoria && categoriaDe(producto) !== categoria) return false;
        const texto = normalizar(producto.nombre + " " + producto.marca);
        return palabras.every(palabra => texto.includes(palabra));
    });
}

// La API ordena por precio y desempata por múltiplo y nombre de cadena.
export function conPrecios(productos, precios) {
    const porProducto = new Map();
    for (const precio of precios) {
        if (!porProducto.has(precio.productoId)) porProducto.set(precio.productoId, []);
        porProducto.get(precio.productoId).push(precio);
    }
    return productos.map(p => ({ ...p, precios: porProducto.get(p.id) ?? [] }));
}

export function ordenarProductos(productos, orden) {
    if (orden === "catalogo") return productos;
    return [...productos].sort((a, b) => {
        const nombre = a.nombre.localeCompare(b.nombre, "es");
        if (orden === "nombre") return nombre;
        const x = a.precios[0]?.precio;
        const y = b.precios[0]?.precio;
        if (x === y) return nombre;
        if (x == null) return 1;
        if (y == null) return -1;
        return orden === "menor" ? x - y : y - x;
    });
}
