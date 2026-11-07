import { formatearFormato } from "../utils/formato";
import "./TarjetaProducto.css";

function TarjetaProducto({ producto }) {
    return (
        <article className="tarjeta-producto">
            <p className="tarjeta-producto__marca">{producto.marca}</p>
            <h2 className="tarjeta-producto__nombre">{producto.nombre}</h2>
            <p className="tarjeta-producto__formato">{formatearFormato(producto)}</p>
        </article>
    );
}

export default TarjetaProducto;
