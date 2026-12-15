import { useEffect, useRef, useState } from "react";
import { formatearFormato, formatearPrecio } from "../utils/formato";
import { esCantidadValida, MAX_CANTIDAD } from "../utils/cesta";
import PreciosProducto from "./PreciosProducto";
import "./TarjetaProducto.css";

function Cantidad({ producto, cantidad, onCantidad, llena, detalle = false }) {
    function ajustar(evento, siguiente) {
        const zona = evento.currentTarget.closest(".pie-producto, dialog");
        onCantidad(producto.id, siguiente);
        // El botón original desaparece al añadir o quitar la última unidad.
        if (cantidad == null || siguiente === 0 || siguiente === MAX_CANTIDAD) {
            requestAnimationFrame(() => zona?.querySelector(siguiente === 0
                ? ".tarjeta-producto__lista" : siguiente === MAX_CANTIDAD
                    ? ".cantidad button:first-child" : ".cantidad button:last-child")?.focus({ preventScroll:true }));
        }
    }
    const n = esCantidadValida(cantidad) ? Number(cantidad) : 0;
    if (cantidad == null) {
        return <button type="button" className="tarjeta-producto__lista" disabled={llena}
            aria-label={"Añadir " + producto.nombre} onClick={e => ajustar(e, 1)}>
            {detalle ? "Añadir" : "+"}
        </button>;
    }
    return <div className="cantidad" role="group" aria-label={"Cantidad de " + producto.nombre}>
        <button aria-label={n <= 1 ? "Quitar de la cesta" : "Restar una unidad"}
            onClick={e => ajustar(e, Math.max(0, n - 1))}>−</button>
        <strong aria-live="polite">{n || "—"}</strong>
        <button aria-label="Sumar una unidad" disabled={n >= MAX_CANTIDAD}
            onClick={e => ajustar(e, n + 1)}>+</button>
    </div>;
}

export default function TarjetaProducto({ producto, cantidad, onCantidad, llena, errorPrecios }) {
    const [cargada, setCargada] = useState(null);
    const [imagenRota, setImagenRota] = useState(null);
    const dialogo = useRef(null);
    const [abierto, setAbierto] = useState(false);
    useEffect(() => {
        if (abierto) dialogo.current.showModal();
    }, [abierto]);

    const minimo = producto.precios[0];
    const foto = <div className="tarjeta-producto__imagen" aria-busy={!!producto.imagenUrl && cargada !== producto.imagenUrl && imagenRota !== producto.imagenUrl}>
        {producto.imagenUrl && imagenRota !== producto.imagenUrl ?
            <img src={producto.imagenUrl} alt={producto.nombre} loading={abierto ? "eager" : "lazy"}
                onLoad={() => setCargada(producto.imagenUrl)} onError={() => setImagenRota(producto.imagenUrl)} /> :
            <svg viewBox="0 0 24 24" aria-hidden="true">
                <path d="M5 9h14l-2 11H7z M9 9l2-5m4 5-2-5M3 9h18" />
            </svg>}
    </div>;
    const control = <Cantidad producto={producto} cantidad={cantidad} onCantidad={onCantidad} llena={llena} />;
    return <article className={cantidad == null ? "tarjeta-producto" : "tarjeta-producto seleccionada"}>
        <button className="abrir-producto" aria-haspopup="dialog" aria-label={`Ver precios de ${producto.nombre}, ${producto.marca}, ${formatearFormato(producto)}`}
            onClick={e => { e.currentTarget.focus(); setAbierto(true); }}>
            {foto}
            <strong>{producto.nombre}</strong>
            <small>{producto.marca} · {formatearFormato(producto)}</small>
        </button>
        <div className="pie-producto">
            {minimo ? <div>
                <strong>{formatearPrecio(minimo.precio)}</strong>
                <small data-cadena={minimo.supermercado}>{minimo.supermercado}</small>
                {minimo.multiploCompra > 1 && <small>Múltiplos de {minimo.multiploCompra}</small>}
            </div> : <small>{errorPrecios ? "Precio no disponible" : "Sin precio"}</small>}
            {control}
        </div>
        <dialog onClose={() => setAbierto(false)} ref={dialogo} className="detalle-precios" aria-labelledby={"detalle-" + producto.id}>
            {abierto && <>
                <button className="cerrar-precios" aria-label="Cerrar precios" onClick={() => dialogo.current.close()}>×</button>
                <header>{foto}<div>
                    <span>{producto.marca} · {formatearFormato(producto)}</span>
                    <h2 id={"detalle-" + producto.id}>{producto.nombre}</h2>
                </div></header>
                {producto.marca === "Equivalente" && (
                    <small>La marca cambia según la tienda. Foto orientativa.</small>
                )}
                <PreciosProducto producto={producto} precios={producto.precios} error={errorPrecios} />
                <Cantidad detalle producto={producto} cantidad={cantidad} onCantidad={onCantidad} llena={llena}/>
            </>}
        </dialog>
    </article>;
}
