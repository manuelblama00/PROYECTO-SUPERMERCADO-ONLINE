import { useState } from "react";
import { compararCesta } from "../api/comparaciones";
import { formatearFormato } from "../utils/formato";
import ResultadosComparacion from "./ResultadosComparacion";
import AsistenteAhorro from "./AsistenteAhorro";
import "./ListaCompra.css";

import {
    esCantidadValida, leerPresupuesto, esCodigoPostalValido, MAX_PRODUCTOS_CESTA, MAX_CANTIDAD,
} from "../utils/cesta";

function ListaCompra({ revision = "0", lista, productos, onCambiarCantidad, onQuitar, onAplicarPropuesta }) {
    const [presupuestoTexto, setPresupuestoTexto] = useState("");
    const [codigoPostal, setCodigoPostal] = useState("41010");
    // "inicial" | "cargando" | "error" | "listo"
    const [estado, setEstado] = useState("inicial");
    const [resultados, setResultados] = useState([]);
    const [mensajeError, setMensajeError] = useState("");
    // Cesta que se comparó por última vez (como texto), para detectar cambios posteriores.
    const [cestaComparada, setCestaComparada] = useState("");
    const [revisionComparada, setRevisionComparada] = useState(revision);

    const presupuesto = leerPresupuesto(presupuestoTexto);
    const cantidadesValidas = lista.every(elemento => esCantidadValida(elemento.cantidad));
    const puedeComparar = lista.length > 0 && lista.length <= MAX_PRODUCTOS_CESTA
        && cantidadesValidas && presupuesto !== null && esCodigoPostalValido(codigoPostal);

    // Cuerpo exacto que espera POST /api/comparaciones.
    const cesta = {
        presupuesto,
        codigoPostal: codigoPostal.trim(),
        productos: lista.map(elemento => ({
            productoId: elemento.productoId,
            cantidad: Number(elemento.cantidad),
        })),
    };
    const resultadosDesactualizados = estado === "listo" && (JSON.stringify(cesta) !== cestaComparada || revision !== revisionComparada);

    function buscarProducto(productoId) {
        return productos.find(producto => producto.id === productoId);
    }

    function cambiarPresupuesto(evento) {
        setPresupuestoTexto(evento.target.value);
    }

    function cambiarCantidad(productoId, texto) {
        onCambiarCantidad(productoId, texto);
    }

    function sumarCantidad(elemento, incremento) {
        const actual = esCantidadValida(elemento.cantidad) ? Number(elemento.cantidad) : 1;
        onCambiarCantidad(elemento.productoId, String(Math.min(MAX_CANTIDAD, Math.max(1, actual + incremento))));
    }

    async function comparar(evento) {
        evento.preventDefault();
        if (!puedeComparar || estado === "cargando") {
            return;
        }

        setEstado("cargando");
        try {
            const datos = await compararCesta(cesta);
            setResultados(datos);
            setCestaComparada(JSON.stringify(cesta));
            setRevisionComparada(revision);
            setEstado("listo");
        } catch (excepcion) {
            console.error("No se pudo comparar la cesta:", excepcion);
            setMensajeError(excepcion.message);
            setEstado("error");
        }
    }

    function mostrarResultados() {
        if (estado === "cargando") {
            return <p className="lista-compra__aviso" role="status">Comparando precios...</p>;
        }

        if (estado === "error") {
            return (
                <div className="lista-compra__aviso lista-compra__aviso--error" role="alert">
                    <p className="lista-compra__aviso-titulo">No se pudo comparar la cesta</p>
                    <p>{mensajeError}</p>
                </div>
            );
        }

        if (estado === "listo") {
            return (
                <>
                    {resultadosDesactualizados && (
                        <p className="lista-compra__aviso lista-compra__aviso--nota" role="status">
                            La lista, el presupuesto, la zona o los datos del catálogo han cambiado. Pulsa Comparar para actualizar.
                        </p>
                    )}
                    <ResultadosComparacion
                        resultados={resultados}
                        presupuesto={JSON.parse(cestaComparada).presupuesto}
                        productos={productos}
                    />
                </>
            );
        }

        return null;
    }

    return (
        <section className="lista-compra" aria-labelledby="titulo-lista">
            <h2 id="titulo-lista" className="lista-compra__titulo">
                Mi lista de la compra
                {lista.length > 0 && <span className="lista-compra__contador">{lista.length}</span>}
            </h2>

            {lista.length === 0 ? (
                <p className="lista-compra__vacia">
                    Añade productos desde el catálogo con el botón «Añadir a la lista».
                </p>
            ) : (
                <ul className="lista-compra__productos">
                    {lista.map(elemento => {
                        const producto = buscarProducto(elemento.productoId);
                        const valida = esCantidadValida(elemento.cantidad);
                        const idCantidad = `cantidad-${elemento.productoId}`;

                        return (
                            <li key={elemento.productoId} className="lista-compra__fila">
                                <div className="lista-compra__producto">
                                    <span className="lista-compra__nombre">{producto.nombre}</span>
                                    <span className="lista-compra__detalle">
                                        {producto.marca} · {formatearFormato(producto)}
                                    </span>
                                </div>

                                <div className="lista-compra__cantidad">
                                    <button
                                        type="button"
                                        onClick={() => sumarCantidad(elemento, -1)}
                                        disabled={valida && Number(elemento.cantidad) <= 1}
                                        aria-label={`Quitar una unidad de ${producto.nombre}`}
                                    >
                                        −
                                    </button>
                                    <label className="lista-compra__oculto" htmlFor={idCantidad}>
                                        Cantidad de {producto.nombre}
                                    </label>
                                    <input
                                        id={idCantidad}
                                        type="text"
                                        inputMode="numeric"
                                        maxLength={16}
                                        value={elemento.cantidad}
                                        onChange={evento => cambiarCantidad(elemento.productoId, evento.target.value)}
                                        aria-invalid={!valida}
                                    />
                                    <button
                                        type="button"
                                        onClick={() => sumarCantidad(elemento, 1)}
                                        disabled={valida && Number(elemento.cantidad) >= MAX_CANTIDAD}
                                        aria-label={`Añadir una unidad de ${producto.nombre}`}
                                    >
                                        +
                                    </button>
                                </div>

                                <button
                                    type="button"
                                    className="lista-compra__quitar"
                                    onClick={() => onQuitar(elemento.productoId)}
                                    aria-label={`Quitar ${producto.nombre} de la lista`}
                                >
                                    ×
                                </button>

                                {!valida && (
                                    <p className="lista-compra__error-campo">
                                        Indica una cantidad entera entre 1 y 999.
                                    </p>
                                )}
                            </li>
                        );
                    })}
                </ul>
            )}

            <form className="lista-compra__formulario" onSubmit={comparar}>
                <label htmlFor="codigo-postal-comparacion">Código postal de los precios</label>
                <input
                    id="codigo-postal-comparacion"
                    type="text"
                    inputMode="numeric"
                    maxLength={5}
                    value={codigoPostal}
                    onChange={evento => setCodigoPostal(evento.target.value)}
                    aria-invalid={!esCodigoPostalValido(codigoPostal)}
                />
                {!esCodigoPostalValido(codigoPostal) && (
                    <p className="lista-compra__error-campo">Introduce un código postal español de cinco cifras.</p>
                )}
                <label htmlFor="presupuesto">Presupuesto (€)</label>
                <div className="lista-compra__fila-formulario">
                    <input
                        id="presupuesto"
                        type="text"
                        inputMode="decimal"
                        maxLength={16}
                        placeholder="12,00"
                        value={presupuestoTexto}
                        onChange={cambiarPresupuesto}
                        aria-invalid={presupuestoTexto !== "" && presupuesto === null}
                    />
                    <button type="submit" disabled={!puedeComparar || estado === "cargando"}>
                        Comparar
                    </button>
                </div>
                {presupuestoTexto !== "" && presupuesto === null && (
                    <p className="lista-compra__error-campo">Escribe un importe entre 0,01 y 9.999.999,99 €, con hasta dos decimales.</p>
                )}
                {lista.length > MAX_PRODUCTOS_CESTA && (
                    <p className="lista-compra__error-campo">La cesta admite hasta 100 productos distintos.</p>
                )}
                <p className="lista-compra__ayuda">
                    Se compara cada unidad de venta del catálogo; un pack cuenta como una unidad.
                    La muestra de precios corresponde a 41010.
                </p>
            </form>

            {puedeComparar && lista.length <= 20 && <AsistenteAhorro
                key={`${JSON.stringify(cesta)}-${revision}`}
                cesta={cesta} productos={productos} onAplicar={onAplicarPropuesta} />}
            {lista.length > 20 && <p>El asistente de IA admite hasta 20 productos; la comparación habitual admite 100.</p>}
            {mostrarResultados()}
        </section>
    );
}

export default ListaCompra;
