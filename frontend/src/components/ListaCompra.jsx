import { useState } from "react";
import { compararCesta } from "../api/comparaciones";
import { formatearFormato } from "../utils/formato";
import ResultadosComparacion from "./ResultadosComparacion";
import "./ListaCompra.css";

// Los precios de la primera muestra son de Sevilla; la guía pide probar con este código postal.
const CODIGO_POSTAL = "41010";

// Cantidad: solo cifras y mayor que cero ("2" sí; "", "0", "1,5" no).
function esCantidadValida(texto) {
    return /^\d+$/.test(texto) && Number(texto) > 0;
}

// Presupuesto: admite coma o punto y hasta dos decimales ("12", "12,5", "12.50").
function leerPresupuesto(texto) {
    if (!/^\d+([.,]\d{1,2})?$/.test(texto)) {
        return null;
    }
    const importe = Number(texto.replace(",", "."));
    return importe > 0 ? importe : null;
}

function ListaCompra({ lista, productos, onCambiarCantidad, onQuitar }) {
    const [presupuestoTexto, setPresupuestoTexto] = useState("");
    // "inicial" | "cargando" | "error" | "listo"
    const [estado, setEstado] = useState("inicial");
    const [resultados, setResultados] = useState([]);
    const [mensajeError, setMensajeError] = useState("");
    // Cesta que se comparó por última vez (como texto), para detectar cambios posteriores.
    const [cestaComparada, setCestaComparada] = useState("");

    const presupuesto = leerPresupuesto(presupuestoTexto);
    const cantidadesValidas = lista.every(elemento => esCantidadValida(elemento.cantidad));
    const puedeComparar = lista.length > 0 && cantidadesValidas && presupuesto !== null;

    // Cuerpo exacto que espera POST /api/comparaciones.
    const cesta = {
        presupuesto,
        codigoPostal: CODIGO_POSTAL,
        productos: lista.map(elemento => ({
            productoId: elemento.productoId,
            cantidad: Number(elemento.cantidad),
        })),
    };
    const resultadosDesactualizados = estado === "listo" && JSON.stringify(cesta) !== cestaComparada;

    function buscarProducto(productoId) {
        return productos.find(producto => producto.id === productoId);
    }

    function cambiarPresupuesto(evento) {
        // Solo cifras y un separador decimal.
        setPresupuestoTexto(evento.target.value.replace(/[^\d.,]/g, ""));
    }

    function cambiarCantidad(productoId, texto) {
        // Solo cifras: así nunca se cuela un decimal o un signo negativo.
        onCambiarCantidad(productoId, texto.replace(/\D/g, ""));
    }

    function sumarCantidad(elemento, incremento) {
        const actual = esCantidadValida(elemento.cantidad) ? Number(elemento.cantidad) : 1;
        onCambiarCantidad(elemento.productoId, String(Math.max(1, actual + incremento)));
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
                            Has cambiado la lista o el presupuesto. Pulsa Comparar para actualizar.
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
                                        value={elemento.cantidad}
                                        onChange={evento => cambiarCantidad(elemento.productoId, evento.target.value)}
                                        aria-invalid={!valida}
                                    />
                                    <button
                                        type="button"
                                        onClick={() => sumarCantidad(elemento, 1)}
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
                                        Indica una cantidad entera mayor que cero.
                                    </p>
                                )}
                            </li>
                        );
                    })}
                </ul>
            )}

            <form className="lista-compra__formulario" onSubmit={comparar}>
                <label htmlFor="presupuesto">Presupuesto (€)</label>
                <div className="lista-compra__fila-formulario">
                    <input
                        id="presupuesto"
                        type="text"
                        inputMode="decimal"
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
                    <p className="lista-compra__error-campo">Escribe un importe mayor que cero, por ejemplo 12,50.</p>
                )}
                <p className="lista-compra__ayuda">Precios de Sevilla (código postal {CODIGO_POSTAL}).</p>
            </form>

            {mostrarResultados()}
        </section>
    );
}

export default ListaCompra;
