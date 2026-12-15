const API_URL = import.meta.env.VITE_API_URL ?? "http://localhost:8080";
let csrf = null; // Solo memoria. La cookie de sesión la protege el navegador (HttpOnly).

export class ErrorGestion extends Error {
    constructor(mensaje, estado, datos = {}) { super(mensaje); this.estado = estado; this.errores = datos.errores ?? []; this.erroresTruncados = datos.erroresTruncados ?? false; }
}

async function pedir(ruta, opciones = {}) {
    let respuesta;
    try { respuesta = await fetch(`${API_URL}${ruta}`, { credentials: "include", ...opciones }); }
    catch { throw new ErrorGestion("No se pudo conectar con el servidor.", 0); }
    if (respuesta.status === 204) return null;
    const datos = await respuesta.json().catch(() => ({}));
    if (!respuesta.ok) {
        if (respuesta.status === 401) csrf = null;
        const detalle = datos.errores?.some(error => error.registro !== undefined) ? ""
            : datos.errores?.map(error => `${error.campo}: ${error.mensaje}`).join(". ");
        throw new ErrorGestion([datos.mensaje ?? `Error ${respuesta.status}`, detalle].filter(Boolean).join(" "), respuesta.status, datos);
    }
    return datos;
}

export const sesionGestion = () => pedir("/api/gestion/sesion");
export const categoriasGestion = () => pedir("/api/productos/categorias");
export const productosGestion = () => pedir("/api/productos");
export const tiendasGestion = () => pedir("/api/tiendas");
export const preciosGestion = id => pedir(`/api/gestion/productos/${id}/precios`);
export const cambiosGestion = pagina => pedir(`/api/gestion/cambios?pagina=${pagina}&tamano=25`);

async function escribir(ruta, method, datos, version) {
    // También renueva el token después de un acceso o de una sesión caducada.
    csrf = await pedir("/api/gestion/csrf");
    const headers = { [csrf.headerName]: csrf.token };
    if (version !== undefined) headers["If-Match"] = `"${version}"`;
    if (datos !== undefined) headers["Content-Type"] = "application/json";
    return pedir(ruta, { method, headers, body: datos === undefined ? undefined : JSON.stringify(datos) });
}

export async function entrarGestion(usuario, clave) {
    csrf = await pedir("/api/gestion/csrf");
    await pedir("/api/gestion/login", { method: "POST",
        headers: { "Content-Type": "application/x-www-form-urlencoded", [csrf.headerName]: csrf.token },
        body: new URLSearchParams({ username: usuario, password: clave }).toString() });
    csrf = null; // Spring rota la sesión y elimina el token anterior.
    return sesionGestion();
}
export async function salirGestion() {
    try { await escribir("/api/gestion/logout", "POST"); } finally { csrf = null; }
}
export const guardarProductoGestion = datos => {
    const { nombre, marca, contenido, unidadMedida, unidadesPack, ean, imagenUrl, version, categoria } = datos;
    return escribir(datos.id ? `/api/productos/${datos.id}` : "/api/productos", datos.id ? "PUT" : "POST",
        { nombre, marca, contenido, unidadMedida, unidadesPack, ean, imagenUrl, version, categoria });
};
export const borrarProductoGestion = dato => escribir(`/api/productos/${dato.id}`, "DELETE", undefined, dato.version);
export const guardarPrecioGestion = (productoId, datos) => {
    const { tiendaId, precio, fechaConsulta, fuenteUrl, multiploCompra, version } = datos;
    return escribir(datos.id ? `/api/precios/${datos.id}` : `/api/productos/${productoId}/precios`, datos.id ? "PUT" : "POST",
        { tiendaId, precio, fechaConsulta, fuenteUrl, multiploCompra, version });
};
export const borrarPrecioGestion = dato => escribir(`/api/precios/${dato.id}`, "DELETE", undefined, dato.version);


// El navegador añade el boundary de multipart; no fijar Content-Type aquí.
async function enviarCsv(ruta, archivo, sha256) {
    csrf = await pedir("/api/gestion/csrf");
    const formulario = new FormData();
    formulario.append("archivo", archivo);
    if (sha256 !== undefined) formulario.append("sha256", sha256);
    return pedir(ruta, { method: "POST", headers: { [csrf.headerName]: csrf.token }, body: formulario });
}
export const revisarCsv = archivo => enviarCsv("/api/gestion/importaciones/csv/revisar", archivo);
export const confirmarCsv = (archivo, sha256) => enviarCsv("/api/gestion/importaciones/csv", archivo, sha256);
export async function descargarPlantillaCsv() {
    let respuesta;
    try { respuesta = await fetch(`${API_URL}/api/gestion/importaciones/csv/plantilla`, { credentials: "include" }); }
    catch { throw new ErrorGestion("No se pudo descargar la plantilla. Comprueba la conexión.", 0); }
    if (!respuesta.ok) {
        const datos = await respuesta.json().catch(() => ({}));
        throw new ErrorGestion(datos.mensaje ?? "No se pudo descargar la plantilla.", respuesta.status);
    }
    return respuesta.blob();
}

// Reutiliza sesión y CSRF; la clave de OpenRouter nunca llega al navegador.
export const solicitarAhorro = datos => escribir("/api/asistente/ahorro", "POST", datos);

export const solicitarMenu = datos => escribir("/api/asistente/menu", "POST", datos);

export function errorAsistente(error) {
    if ([401,403].includes(error.estado)) return "Actualiza la página y vuelve a intentarlo.";
    if (error.estado >= 500) return "La IA no está disponible en este momento.";
    return error.message;
}

export const buscarPorUbicacion = punto => escribir("/api/supermercados/ubicacion", "POST", punto);
