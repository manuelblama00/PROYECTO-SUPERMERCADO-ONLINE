import { claveReceta } from "./fotoReceta.js";
import guia from "../pages/pasos.json" with { type: "json" };

export function pasosDe(plato) {
    const equipo = plato.electrodomesticos;
    const variante = equipo.includes("Microondas") ? "-microondas" : equipo.includes("Robot de cocina") ? "-robot" : "";
    const clave = claveReceta(plato.nombre) + variante;
    return plato.pasosDetalle.map((texto, i) => ({
        ...guia[clave][i], texto, foto: "/images/pasos/" + clave + "-" + (i + 1) + ".webp"
    }));
}

