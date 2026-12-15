import { useEffect, useRef, useState } from "react";
import FotoCesta from "../components/FotoCesta";
import { marcaPorFuente } from "../utils/equivalencias";
import { formatearFecha, formatearFormato, formatearPrecio as euros } from "../utils/formato";
import { resumenPrecios, iconos, nombreSinPrecio } from "../utils/comparador";
import "./Comparador.css";

function Indicador({ titulo, valor, dibujo }) {
    return <div>
        <svg viewBox="0 0 24 24" aria-hidden="true"><path d={dibujo}/></svg>
        <div>{titulo}<strong>{valor}</strong></div>
    </div>;
}

function Desglose({ tienda, productos }) {
    return <section className="desglose" id="desglose">
        {tienda.productosSinPrecio.map(item => <p key={item.productoId ?? item}>
            Sin precio · {nombreSinPrecio(item, productos)}
        </p>)}
        {tienda.incidencias.map(i => <p key={i.productoId + i.codigo}>
            {nombreSinPrecio(i.productoId, productos)} · {i.mensaje}
        </p>)}
        {!!tienda.observaciones.length && <>
            <div className="linea-precio columnas" aria-hidden="true"><span>Producto</span><span>Cantidad</span><span>Precio unitario</span><span>Subtotal</span></div>
            {tienda.observaciones.map(o => {
                const producto = productos.find(p => p.id === o.productoId);
                const marca = marcaPorFuente(producto, o.fuenteUrl);
                const nombre = nombreSinPrecio(o.productoId, productos);
                return <div className="linea-precio" key={o.productoId}>
                    <div className="referencia"><FotoCesta producto={producto}/>
                        <div>{nombre}
                            {producto && <small>{marca ? "Equivalente · " + marca : producto.marca} · {formatearFormato(producto)}</small>}
                        </div>
                    </div>
                    <span><small>Cantidad </small>{o.cantidad}</span>
                    <span><small>Unidad </small>{euros(o.precioUnitario)}</span>
                    <strong><small>Subtotal </small>{euros(o.subtotal)}</strong>
                    <details>
                        <summary title="Fecha y fuente" aria-label={"Fecha y fuente de " + nombre}>ⓘ</summary>
                        {formatearFecha(o.fechaConsulta)}
                        {/^https?:\/\//i.test(o.fuenteUrl) && <a href={o.fuenteUrl} target="_blank" rel="noreferrer">Fuente ↗</a>}
                        {o.multiploCompra > 1 && <span>Múltiplos de {o.multiploCompra}</span>}
                    </details>
                </div>;
            })}
        </>}
    </section>;
}

export default function Comparador({ resultados, cesta, productos, volver, encontrar }) {
    const { minimo, ahorro, porcentaje } = resumenPrecios(resultados);
    const [abierta, setAbierta] = useState(resultados.find(r => r.total === minimo) ?? resultados[0]);
    const titulo = useRef(null);
    const detalle = useRef(null);
    useEffect(() => { titulo.current.focus({ preventScroll: true }); }, []);
    const exceso = minimo - cesta.presupuesto;
    const ayuda = exceso > 0 && cesta.productos.length <= 20;

    return <section className="comparador">
        <button className="regresar" onClick={() => volver(true)}>← Volver a mi cesta</button>
        <header><h1 ref={titulo} tabIndex={-1}>Comparar precios</h1>
            <span>Presupuesto · <b>{euros(cesta.presupuesto)}</b></span>
        </header>
        {minimo === null ? <p role="status">Ninguna tienda cubre toda la cesta.</p> :
            <div className="indicadores">
                <Indicador titulo="Mejor precio" valor={euros(minimo)} dibujo="M2 14 14 2h8v8L10 22z M17 7h.1"/>
                <Indicador titulo="Ahorro máximo" valor={ahorro === null ? "—" : euros(ahorro)} dibujo="M4 10Q8 3 16 7L20 4v5l2 2v5h-3l-2 4h-3v-2H9v2H6l-1-4Q1 14 4 10M4 11Q1 11 1 8M9 9h4m4 2h.1"/>
                <Indicador titulo="Ahorro" valor={porcentaje === null ? "—" : porcentaje.toLocaleString("es-ES", { style:"percent", maximumFractionDigits:1 })}
                    dibujo="M4 20 20 4M10 7a3 3 0 1 1-6 0 3 3 0 1 1 6 0M20 17a3 3 0 1 1-6 0 3 3 0 1 1 6 0"/>
            </div>}
        <div className="cadenas">
            {resultados.map(r => {
                const mejor = minimo !== null && r.total === minimo;
                const visible = abierta === r;
                return <article key={r.supermercado} className={mejor ? "ganadora" : ""}>
                    <h2>{iconos[r.supermercado] && <img alt="" src={iconos[r.supermercado]}/>}{r.supermercado}
                        {mejor && <small>★ Mejor precio</small>}
                    </h2>
                    {r.total === null ? <b>Cesta incompleta</b> : <>
                        <strong>{euros(r.total)}</strong>
                        <span>{mejor ? (exceso > 0 ? euros(exceso) + " sobre presupuesto" : "Dentro del presupuesto")
                            : "+" + euros(r.total - minimo) + " frente al mejor"}</span>
                    </>}
                    <button aria-expanded={visible} aria-label={(visible ? "Ocultar" : "Ver") + " desglose de " + r.supermercado}
                        onClick={() => {
                            setAbierta(visible ? null : r);
                            if (!visible) requestAnimationFrame(() => detalle.current?.focus());
                        }}>{visible ? "Ocultar desglose ⌃" : "Ver desglose ⌄"}</button>
                    <button className="buscar-cadena" aria-label={"Encontrar tienda de " + r.supermercado}
                        onClick={() => encontrar(r.supermercado)}>Encontrar tienda ↗</button>
                </article>;
            })}
        </div>
        <header>
            {abierta && <h2 tabIndex={-1} ref={detalle}>Desglose · {abierta.supermercado}</h2>}
            {ayuda && <button className="ahorrar" onClick={() => volver("ahorro")}>✦ Ayúdame a ahorrar</button>}
        </header>
        {abierta && <Desglose key={abierta.supermercado} tienda={abierta} productos={productos}/>}
    </section>;
}
