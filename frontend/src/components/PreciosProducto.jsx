import { useEffect, useState } from "react";
import { obtenerPrecios } from "../api/precios";
import { formatearFecha, formatearPrecio } from "../utils/formato";
import "./PreciosProducto.css";

// Este componente solo existe mientras la sección está abierta.
// Al cerrarla o abrir otra tarjeta se desmonta y su estado desaparece,
// así nunca se mezclan los precios de dos productos.
function PreciosProducto({ productoId, id }) {
    const [precios, setPrecios] = useState([]);
    const [cargando, setCargando] = useState(true);
    const [error, setError] = useState(false);

    useEffect(() => {
        async function cargarPrecios() {
            try {
                const datos = await obtenerPrecios(productoId);
                setPrecios(datos);
            } catch (excepcion) {
                console.error("No se pudieron cargar los precios:", excepcion);
                setError(true);
            } finally {
                setCargando(false);
            }
        }

        cargarPrecios();
    }, [productoId]);

    function mostrarContenido() {
        if (cargando) {
            return <p className="precios__aviso" role="status">Cargando precios...</p>;
        }

        if (error) {
            return (
                <p className="precios__aviso precios__aviso--error" role="alert">
                    No se pudieron cargar los precios
                </p>
            );
        }

        if (precios.length === 0) {
            return (
                <p className="precios__aviso" role="status">
                    Todavía no hay precios para este producto
                </p>
            );
        }

        return (
            <ul className="precios__lista">
                {precios.map((precio, indice) => (
                    <li key={`${precio.supermercado}-${precio.fechaConsulta}-${indice}`} className="precios__fila">
                        <span className="precios__supermercado">{precio.supermercado}</span>
                        <span className="precios__importe">{formatearPrecio(precio.precio)}</span>
                        <span className="precios__fecha">{formatearFecha(precio.fechaConsulta)}</span>
                    </li>
                ))}
            </ul>
        );
    }

    return (
        <section id={id} className="precios" aria-label="Precios por supermercado">
            {mostrarContenido()}
        </section>
    );
}

export default PreciosProducto;
