import { useState } from "react";
import { revisarCsv, confirmarCsv, descargarPlantillaCsv } from "../api/gestion";
import "./ImportacionCsv.css";

export function ResumenCsv({ revision }) {
    return <div className="csv__revision" aria-live="polite">
        {revision.yaImportado
            ? <p>Este archivo ya fue importado. Los contadores son de aquella importación; no se volverán a aplicar sus datos.</p>
            : <p>{revision.valido ? "Revisión válida. Todavía no se ha guardado ningún dato." : "Hay errores. No se ha guardado ninguna fila. Corrige el archivo y vuelve a revisarlo."}</p>}
        <dl className="csv__contadores">
            <div><dt>Filas de datos</dt><dd>{revision.filas}</dd></div>
            <div><dt>Productos nuevos</dt><dd>{revision.productosNuevos}</dd></div>
            <div><dt>Precios nuevos</dt><dd>{revision.preciosNuevos}</dd></div>
            <div><dt>Filas ya existentes</dt><dd>{revision.filasSinCambios}</dd></div>
        </dl>
        <DetallesCsv titulo="Avisos" detalles={revision.avisos} />
        <DetallesCsv titulo="Errores" detalles={revision.errores} />
        {revision.erroresTruncados && <p>Se muestran los primeros 50 errores. Corrígelos y revisa de nuevo el archivo.</p>}
    </div>;
}
function DetallesCsv({ titulo, detalles = [] }) {
    return detalles.length > 0 && <div><h3>{titulo}</h3><ul>{detalles.map((d, i) => <li key={`${d.registro}-${d.campo}-${i}`}>
        Registro {d.registro}, {d.campo}: {d.mensaje}
    </li>)}</ul></div>;
}
export function ReciboCsv({ recibo }) {
    return <div className="gestion__aviso" role="status">
        <p><strong>{recibo.repetido ? "Archivo ya importado: se conserva el resultado anterior." : "Importación guardada."}</strong></p>
        <p>Recibo #{recibo.id} · {new Date(recibo.instante).toLocaleString("es-ES")}</p>
        <p>{recibo.productosCreados} productos creados, {recibo.preciosCreados} precios añadidos y {recibo.filasSinCambios} filas ya existentes.</p>
        {recibo.repetido && <p>Estos números son históricos. Las correcciones o eliminaciones posteriores se conservan.</p>}
    </div>;
}
export default function ImportacionCsv({ deshabilitado, onActividad, onErrorSesion, onImportado }) {
    const [archivo, setArchivo] = useState(null);
    const [revision, setRevision] = useState(null);
    const [recibo, setRecibo] = useState(null);
    const [error, setError] = useState(null);
    const [trabajando, setTrabajando] = useState(false);
    const [operacion, setOperacion] = useState("");
    const bloqueado = deshabilitado || trabajando;
    function elegir(archivoNuevo) {
        setArchivo(archivoNuevo ?? null); setRevision(null); setRecibo(null); setError(null);
    }
    async function ejecutar(nombre, accion) {
        setTrabajando(true); onActividad(true); setOperacion(nombre); setError(null);
        try { await accion(); }
        catch (ex) { setError(ex); if (ex.estado === 401) onErrorSesion(ex); }
        finally { setTrabajando(false); onActividad(false); setOperacion(""); }
    }
    async function revisar() {
        if (!archivo) return;
        setRevision(null); setRecibo(null);
        if (!archivo.name.toLowerCase().endsWith(".csv") || archivo.size > 1048576) {
            setError({ message: "Selecciona un archivo .csv de hasta 1 MiB." }); return;
        }
        await ejecutar("Revisando archivo…", async () => setRevision(await revisarCsv(archivo)));
    }
    async function confirmar() {
        if (!archivo || !revision?.valido) return;
        await ejecutar("Procesando importación…", async () => {
            let resultado;
            try { resultado = await confirmarCsv(archivo, revision.sha256); }
            catch (ex) {
                setRevision(null);
                if (ex.estado === 0) ex.message = "No se pudo confirmar el resultado. Revisa y reenvía el mismo archivo para consultar su recibo sin duplicarlo.";
                throw ex;
            }
            setRecibo(resultado); setRevision(null);
            if (!resultado.repetido) {
                try { await onImportado(); }
                catch (ex) {
                    if (ex.estado === 401) onErrorSesion(ex);
                    setError({ message: "La importación se ha guardado, pero no se pudo refrescar el catálogo. Pulsa Actualizar datos." });
                }
            }
        });
    }
    async function plantilla() {
        await ejecutar("Descargando plantilla…", async () => {
            const blob = await descargarPlantillaCsv();
            const url = URL.createObjectURL(blob);
            const enlace = document.createElement("a"); enlace.href = url; enlace.download = "plantilla_productos_precios.csv";
            document.body.append(enlace); enlace.click(); enlace.remove();
            setTimeout(() => URL.revokeObjectURL(url), 1000);
        });
    }
    return <section className="csv" aria-labelledby="titulo-csv">
        <h2 id="titulo-csv">Importar productos y precios</h2>
        <p>CSV UTF-8 · máximo 1 MiB y 1.000 filas. Cada fila es un precio de un producto por cadena y fecha.</p>
        <ol className="pasos-csv">{["Archivo","Revisión","Confirmación"].map((paso,i) =>
            <li key={paso} aria-current={i === (recibo ? 2 : revision ? 1 : 0) ? "step" : undefined}>{i+1} · {paso}</li>)}</ol>
        <div className="gestion__acciones">
            <button type="button" disabled={bloqueado} onClick={plantilla}>Descargar plantilla CSV</button>
            <label htmlFor="archivo-importacion" onDragOver={e => e.preventDefault()} onDrop={e => {
                e.preventDefault();
                if (bloqueado) return;
                e.currentTarget.querySelector("input").value = "";
                elegir(e.dataTransfer.files[0]);
            }}>Arrastra o selecciona un archivo CSV<input id="archivo-importacion" type="file" accept=".csv,text/csv" disabled={bloqueado} onChange={e => elegir(e.target.files[0])} /></label>
            <button type="button" disabled={bloqueado || !archivo} onClick={revisar}>Revisar archivo</button>
        </div>
        {archivo && <p>Seleccionado: {archivo.name}</p>}
        {trabajando && <p role="status">{operacion}</p>}
        {error && <div className="gestion__error" role="alert"><p>{error.message}</p><DetallesCsv titulo="Detalles" detalles={error.errores} />
            {error.erroresTruncados && <p>Se muestran los primeros 50 errores.</p>}</div>}
        {revision && <>
            <ResumenCsv revision={revision} />
            {revision.valido && <button type="button" disabled={bloqueado} onClick={confirmar}>
                {revision.yaImportado ? "Consultar recibo anterior" : "Confirmar importación"}
            </button>}
        </>}
        {recibo && <ReciboCsv recibo={recibo} />}
        <details><summary>Cómo preparar el archivo</summary>
            <p>Usa la plantilla con punto y coma. También se admite coma como separador, con comillas donde corresponda. Los importes admiten coma o punto decimal, sin moneda ni separadores de miles.</p>
            <p>Columnas: nombre, marca, contenido, unidad_medida, unidades_pack, ean, imagen_url, supermercado, precio, fecha_consulta, categoria, fuente_url y multiplo_compra.</p>
            <p>EAN e imagen pueden quedar vacíos. Conserva los ceros iniciales del EAN en Excel. Usa fechas AAAA-MM-DD y nombres de tiendas existentes.</p>
            <p>Si una observación ya existe con otro precio, fuente o múltiplo, corrígela en Gestión. Para registrar una consulta de otra fecha, añade una observación nueva.</p>
        </details>
    </section>;
}
