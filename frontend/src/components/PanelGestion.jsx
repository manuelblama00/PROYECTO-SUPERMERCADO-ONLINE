import { useState, useRef, useEffect } from "react";
import { categoriaDe, conPrecios, filtrarProductos } from "../utils/catalogo";
import { formatearPrecio } from "../utils/formato";
import FotoCesta from "./FotoCesta";

const trazos = {
    Resumen: "M3 3h7v7H3z M14 3h7v7h-7z M3 14h7v7H3z M14 14h7v7h-7z",
    Productos: "M12 2 3 7v10l9 5 9-5V7z M3 7l9 5 9-5 M12 12v10 M8 5l9 5",
    Precios: "M3 3h10l9 9-10 10-9-9z M8 7v2h1V7z",
    "Importar CSV": "M3 15v6h18v-6 M12 16V3 M6 9l6-6 6 6",
    Actividad: "M3 12a9 9 0 1 0 3-7L3 8 M3 3v5h5 M12 7v6l4 2",
    Tiendas: "M4 10v11h16V10 M2 10l3-7h14l3 7z M9 21v-7h6v7",
    Editar: "M4 16 17 3l4 4L8 20l-5 1z M14 6l4 4",
    Eliminar: "M3 6h18 M9 6V3h6v3 M6 6l1 15h10l1-15 M10 10v7 M14 10v7",
};
export function Icono({ nombre }) {
    return <svg width="21" height="21" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.7" strokeLinejoin="round" strokeLinecap="round" aria-hidden="true"><path d={trazos[nombre]} /></svg>;
}

export function Actividad({ cambios }) {
    if (!cambios.length) return <p>Aún no hay cambios registrados.</p>;
    return cambios.map(c => <details className="evento-admin" key={c.id}>
        <summary><span className="operacion-admin" data-accion={c.accion}>{c.accion}</span>
            <span>{c.entidad} #{c.entidadId}<small>{c.usuario} · {new Date(c.instante).toLocaleString("es-ES", {dateStyle:"short", timeStyle:"short"})}</small></span>
        </summary>
        Antes<pre>{c.anterior ?? "Sin registro"}</pre>Después<pre>{c.posterior ?? "Registro eliminado"}</pre>
    </details>);
}

export function ResumenGestion({ productos, tiendas, actuales, historial, actividad }) {
    const conteo = new Map();
    for (const p of productos) {
        const nombre = categoriaDe(p);
        conteo.set(nombre, (conteo.get(nombre) ?? 0) + 1);
    }
    const grupos = [...conteo].sort((a,b) => b[1] - a[1]);
    const indicadores = [["Productos", productos.length], ["Precios actuales", actuales?.length ?? "—"],
        ["Supermercados", tiendas.length], ["Categorías", grupos.length]];
    return <>
        <div className="indicadores-admin">{indicadores.map(([nombre, valor], i) =>
            <div className="panel-admin" key={nombre}><i><Icono nombre={["Productos","Precios","Tiendas","Resumen"][i]} /></i>
                <span>{nombre}<strong>{valor}</strong></span></div>)}</div>
        <div className="balance-admin">
            <section className="panel-admin"><h2>Productos por categoría</h2>
                {grupos.map(([nombre,n]) => <div className="barra-admin" key={nombre}>{nombre}
                    <span><i style={{width: (100*n/grupos[0][1])+"%"}} /></span><b>{n}</b></div>)}
            </section>
            <section className="panel-admin"><h2>Actividad reciente</h2>
                {historial && <Actividad cambios={historial.elementos.slice(0,5)} />}
                <button onClick={actividad}>Ver actividad →</button>
            </section>
        </div>
    </>;
}

export function TablaGestion({ productos, actuales, tiendas, seleccionar, eliminar, ocupado, seleccionado, esPrecios }) {
    const [texto, buscar] = useState("");
    const [categoria, filtrar] = useState("");
    const [pagina, ir] = useState(1);
    const lista = filtrarProductos(productos, texto, categoria);
    const total = Math.max(1, Math.ceil(lista.length / 8));
    const actual = Math.min(pagina, total);
    const filas = conPrecios(lista.slice((actual-1)*8, actual*8), actuales ?? []);
    return <section className="panel-admin">
        <div className="filtros-admin">
            <input type="search" aria-label="Buscar producto" placeholder="Buscar producto o marca" value={texto} onChange={e => {buscar(e.target.value); ir(1);}} />
            <select aria-label="Categoría" value={categoria} onChange={e => {filtrar(e.target.value); ir(1);}}>
                <option value="">Todas las categorías</option>
                {[...new Set(productos.map(categoriaDe))].sort().map(c => <option key={c}>{c}</option>)}
            </select>
        </div>
        <table><thead><tr><th>Producto</th><th>Categoría</th>{tiendas.map(t => <th key={t.id}>{t.nombre}</th>)}<th>Acciones</th></tr></thead>
            <tbody>{filas.map(({precios, ...p}) => <tr key={p.id} className={p.id === seleccionado ? "seleccionado-admin" : ""}>
                <td><button className="fila-producto" disabled={ocupado} onClick={() => seleccionar(p)}>
                    <FotoCesta producto={p}/><span>{p.nombre}<small>{p.marca}</small></span></button></td>
                <td data-label="Categoría">{categoriaDe(p)}</td>
                {tiendas.map(t => {
                    const dato = precios.find(d => d.supermercado === t.nombre);
                    return <td data-label={t.nombre} key={t.id}>{dato ? formatearPrecio(dato.precio) : "—"}</td>;
                })}
                <td><button disabled={ocupado} aria-label={(esPrecios ? "Precios de " : "Editar ")+p.nombre} onClick={() => seleccionar(p)}><Icono nombre={esPrecios ? "Precios" : "Editar"}/></button>
                    {!esPrecios && <button className="gestion__borrar" aria-label={"Eliminar "+p.nombre} disabled={ocupado || precios.length > 0}
                        title={precios.length ? "Tiene precios registrados" : "Eliminar producto"} onClick={() => eliminar(p)}><Icono nombre="Eliminar"/></button>}</td>
            </tr>)}</tbody>
        </table>
        {!filas.length && <p role="status">No hay coincidencias.</p>}
        <div className="paginador-admin"><span>{lista.length} {lista.length === 1 ? "producto" : "productos"}</span>
            <button disabled={actual === 1} onClick={() => ir(actual-1)}>Anterior</button>
            {actual} / {total}<button disabled={actual === total} onClick={() => ir(actual+1)}>Siguiente</button></div>
    </section>;
}

export function Editor({ cerrar, ocupado, children }) {
    const ref = useRef(null);
    useEffect(() => {
        const dialogo = ref.current;
        dialogo.showModal();
        return () => dialogo.close();
    }, []);
    return <dialog ref={ref} aria-label="Edición de catálogo" onCancel={e => { e.preventDefault(); if (!ocupado) cerrar(); }}>
        <button className="cerrar-editor" disabled={ocupado} onClick={cerrar}>Cerrar ×</button>
        {children}
    </dialog>;
}
