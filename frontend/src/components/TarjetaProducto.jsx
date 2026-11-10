import { formatearFormato } from "../utils/formato";
import PreciosProducto from "./PreciosProducto";
import "./TarjetaProducto.css";

// La tarjeta no decide si está abierta: se lo dice Catalogo (props "abierta"),
// porque solo puede haber una ficha abierta a la vez en toda la pantalla.
function TarjetaProducto({ producto, abierta, onAlternarPrecios }) {
    const idSeccion = `precios-${producto.id}`;

    return (
        <article className={`tarjeta-producto${abierta ? " tarjeta-producto--abierta" : ""}`}>
            <p className="tarjeta-producto__marca">{producto.marca}</p>
            <h2 className="tarjeta-producto__nombre">{producto.nombre}</h2>
            <p className="tarjeta-producto__formato">{formatearFormato(producto)}</p>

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
