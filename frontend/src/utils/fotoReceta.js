export function claveReceta(nombre) {
    return nombre.normalize("NFD").replace(/[\u0300-\u036f]/g, "").toLowerCase().replace(/[^a-z0-9]+/g, "-");
}

export function fotoReceta(nombre) {
    return "/images/recetas/" + claveReceta(nombre) + ".webp";
}

