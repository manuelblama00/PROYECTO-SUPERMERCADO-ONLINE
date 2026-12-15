import { iconos } from "../utils/comparador";
import { marcaPorFuente } from "../utils/equivalencias";
import { formatearFecha, formatearPrecio } from "../utils/formato";
import "./PreciosProducto.css";

export default function PreciosProducto({ producto, precios, error }) {
    if (error) return <p role="alert">Precios no disponibles. Vuelve a intentarlo más tarde.</p>;
    if (!precios.length) return <p>Sin precios registrados para este producto.</p>;

    return <ul className="precios-lista" aria-label="Últimos precios por cadena">
        {precios.map(p => {
            const mejor = p.precio === precios[0].precio;
            return <li key={p.supermercado} className={mejor ? "precios-fila mejor" : "precios-fila"}>
                {iconos[p.supermercado] ? <img alt="" src={iconos[p.supermercado]} /> :
                    <span className="sigla" aria-hidden="true">{p.supermercado[0]}</span>}
                <div>
                    <b>{p.supermercado}</b>
                    {producto?.marca === "Equivalente" && <small>{marcaPorFuente(producto, p.fuenteUrl)}</small>}
                    <small>{formatearFecha(p.fechaConsulta)}
                        {/^https?:\/\//i.test(p.fuenteUrl) &&
                            <> · <a href={p.fuenteUrl} target="_blank" rel="noreferrer">Fuente</a></>}
                    </small>
                    {p.multiploCompra > 1 && <small>Compra en múltiplos de {p.multiploCompra}</small>}
                </div>
                <strong>{formatearPrecio(p.precio)}
                    {mejor && precios.length > 1 && <small>Menor precio</small>}
                </strong>
            </li>;
        })}
    </ul>;
}
