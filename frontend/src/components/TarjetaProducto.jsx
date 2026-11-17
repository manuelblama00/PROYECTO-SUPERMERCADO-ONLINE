import { useState } from "react";
import { formatearFormato } from "../utils/formato";
import PreciosProducto from "./PreciosProducto";
import "./TarjetaProducto.css";

// La tarjeta no decide si está abierta: se lo dice Catalogo (props "abierta"),
// porque solo puede haber una ficha abierta a la vez en toda la pantalla.
function TarjetaProducto({ producto, abierta, onAlternarPrecios, enLista, onAlternarLista }) {
    const [imagenRota, setImagenRota] = useState(false);
    const idSeccion = `precios-${producto.id}`;
    const hayImagen = producto.imagenUrl && !imagenRota;

    return (
        <article className={`tarjeta-producto${abierta ? " tarjeta-producto--abierta" : ""}`}>
            <div className="tarjeta-producto__imagen">
                {hayImagen ? (
                    <img
                        src={producto.imagenUrl}
                        alt={producto.nombre}
                        loading="lazy"
                        onError={() => setImagenRota(true)}
                    />
                ) : (
                    // Sin imagen o si no carga: icono de cesta en su lugar.
                    <svg viewBox="0 0 24 24" aria-hidden="true">
                        <path d="M5 9h14l-1.4 9.1a2 2 0 0 1-2 1.7H8.4a2 2 0 0 1-2-1.7L5 9Z" />
                        <path d="M9 9 11 4M15 9l-2-5M3.5 9h17" />
                        <path d="M10 13v3M14 13v3" />
                    </svg>
                )}
            </div>

            <p className="tarjeta-producto__marca">{producto.marca}</p>
            <h2 className="tarjeta-producto__nombre">{producto.nombre}</h2>
            <p className="tarjeta-producto__formato">{formatearFormato(producto)}</p>

            <button
                type="button"
                className={`tarjeta-producto__lista${enLista ? " tarjeta-producto__lista--activa" : ""}`}
                onClick={() => onAlternarLista(producto.id)}
                aria-pressed={enLista}
            >
                {enLista ? "✓ En la lista · Quitar" : "Añadir a la lista"}
            </button>

            <button
                type="button"
                className="tarjeta-producto__boton"
                onClick={() => onAlternarPrecios(producto.id)}
                aria-expanded={abierta}
                aria-controls={idSeccion}
            >
                {abierta ? "Ocultar precios" : "Ver precios"}
            </button>

            {abierta && <PreciosProducto id={idSeccion} productoId={producto.id} />}
        </article>
    );
}

export default TarjetaProducto;
