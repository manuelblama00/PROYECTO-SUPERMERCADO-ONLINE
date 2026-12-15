import FotoCesta from "./FotoCesta";
import { useEffect, useState } from "react";
import { compararCesta } from "../api/comparaciones";
import { formatearPrecio, formatearFormato } from "../utils/formato";
import AsistenteAhorro from "./AsistenteAhorro";
import "./ListaCompra.css";

import {
    esCantidadValida, leerPresupuesto, MAX_PRODUCTOS_CESTA, MAX_CANTIDAD,
} from "../utils/cesta";

function ListaCompra({ comparar, abierta, cerrar, vaciar, presupuestoInicial = "", revision = "0", lista, productos, onCambiarCantidad, onQuitar, onAplicarPropuesta }) {
    const [presupuestoTexto, setPresupuestoTexto] = useState(presupuestoInicial);
    const protegidos = lista.filter(item => item.protegido).map(item => item.productoId);
    const presupuesto = leerPresupuesto(presupuestoTexto);
    const cantidadesValidas = lista.every(elemento => esCantidadValida(elemento.cantidad));
    const puedeComparar = lista.length > 0 && lista.length <= MAX_PRODUCTOS_CESTA
        && cantidadesValidas && presupuesto !== null;

    // Cuerpo exacto que espera POST /api/comparaciones.
    const cesta = {
        presupuesto,
        productos: lista.map(elemento => ({
            productoId: elemento.productoId,
            cantidad: Number(elemento.cantidad),
        })),
    };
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

    return (
        <section className="lista-compra" aria-labelledby="titulo-lista">
            {abierta && <CabeceraCesta cantidad={lista.length} cerrar={cerrar} vaciar={vaciar}/>}
            {lista.length === 0 ? (
                <p className="lista-compra__vacia">
                    Pulsa + para añadir productos.
                </p>
            ) : (
                <ul className="lista-compra__productos">
                    {lista.map(elemento => {
                        const producto = buscarProducto(elemento.productoId);
                        const valida = esCantidadValida(elemento.cantidad);
                        const idCantidad = `cantidad-${elemento.productoId}`;

                        return (
                            <li key={elemento.productoId} className="lista-compra__fila">
                                <FotoCesta producto={producto}/>
                                <div className="lista-compra__producto">
                                    <span className="lista-compra__nombre">{producto.nombre}</span>
                                    <span className="lista-compra__detalle">
                                        {producto.marca} · {formatearFormato(producto)}
                                    </span>
                                </div>

                                <button aria-pressed={!!elemento.protegido} title="Mantener cantidad al ahorrar"
                                    aria-label={"Mantener cantidad de " + producto.nombre + " al ahorrar"}
                                    onClick={() => onCambiarCantidad(producto.id, elemento.cantidad, !elemento.protegido)}>
                                    <svg viewBox="0 0 24 24" aria-hidden="true">
                                        <rect x="5" y="10" width="14" height="11" rx="2"/>
                                        <path d={elemento.protegido ? "M8 10V7a4 4 0 0 1 8 0v3" : "M8 10V7a4 4 0 0 1 8 0"}/>
                                    </svg>
                                </button>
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
                                    onClick={evento => {
                                        const fila = evento.currentTarget.closest("li");
                                        const vecina = fila.nextElementSibling ?? fila.previousElementSibling;
                                        const destino = vecina?.querySelector("input") ?? fila.closest("dialog").querySelector(".cerrar-cesta");
                                        onQuitar(elemento.productoId);
                                        destino.focus();
                                    }}
                                    aria-label={`Quitar ${producto.nombre} de la lista`}
                                >
                                    <Papelera />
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

            {!!lista.length && <>
                <label className="presupuesto-cesta">Presupuesto (€)
                    <input inputMode="decimal" maxLength={16} placeholder="12,00" value={presupuestoTexto}
                        onChange={cambiarPresupuesto} aria-invalid={presupuestoTexto !== "" && presupuesto === null}/>
                </label>
                {presupuesto === null && <p role="status">Indica un presupuesto entre 0,01 y 9.999.999,99 €.</p>}
                {lista.length > MAX_PRODUCTOS_CESTA && <p>Máximo 100 productos.</p>}
                {abierta && puedeComparar && <Resumen comparar={comparar} key={JSON.stringify(cesta) + revision} cesta={cesta} productos={productos}>
                    {lista.length <= 20 ? <AsistenteAhorro enfocar={abierta === "ahorro"} key={JSON.stringify(protegidos)} imprescindibles={protegidos}
                        cesta={cesta} productos={productos} onAplicar={onAplicarPropuesta}/> : <p>Ahorro con IA disponible hasta 20 productos.</p>}
                </Resumen>}
            </>}
        </section>
    );
}

function CabeceraCesta({ cantidad, cerrar, vaciar }) {
    const [confirmar, setConfirmar] = useState(false);
    return <>
            <header>
                <h2 id="titulo-lista">Mi cesta <small>{cantidad}</small></h2>
                {!!cantidad && <button aria-label="Vaciar cesta" aria-expanded={confirmar} onClick={() => setConfirmar(true)}><Papelera /></button>}
                <button className="cerrar-cesta" aria-label="Cerrar cesta" onClick={() => { setConfirmar(false); cerrar(); }}>×</button>
            </header>
            {confirmar && !!cantidad && <div className="confirmar">
                ¿Vaciar la cesta?
                <button onClick={evento => {
                    evento.currentTarget.closest("dialog").querySelector("header [aria-expanded]").focus();
                    setConfirmar(false);
                }}>Cancelar</button>
                <button onClick={evento => {
                    evento.currentTarget.closest("dialog").querySelector(".cerrar-cesta").focus();
                    vaciar();
                    setConfirmar(false);
                }}>Vaciar</button>
            </div>}
    </>;
}

function Papelera() {
    return <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor"
                                        strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
                                        <path d="M3 6h18M9 6V3h6v3M5 6l1 15h12l1-15M10 10v7m4-7v7" />
                                    </svg>;
}

// Cada cambio de cesta remonta el resumen y cancela la espera anterior.
function Resumen({ comparar, cesta: inicial, productos, children }) {
    const [cesta] = useState(inicial);
    const [datos, setDatos] = useState(null);
    const [error, setError] = useState(false);
    const [intento, setIntento] = useState(0);
    useEffect(() => {
        let activo = true;
        const espera = setTimeout(async () => {
            try {
                const respuesta = await compararCesta(cesta);
                if (activo) setDatos(respuesta);
            } catch {
                if (activo) setError(true);
            }
        }, 350);
        return () => { activo = false; clearTimeout(espera); };
    }, [intento, cesta]); // La clave del componente incluye la cesta completa.
    if (error) return <p role="alert">Precios no disponibles. <button onClick={() => {
        setError(false); setIntento(n => n + 1);
    }}>Reintentar</button></p>;
    if (!datos) return <p role="status">Calculando…</p>;
    const totales = datos.map(r => r.total).filter(Number.isFinite);
    const total = Math.min(...totales);
    const diferencia = Math.round((cesta.presupuesto - total) * 100) / 100;
    return <>
        {totales.length ? <div className="estimacion" role="status">
            <strong>Total estimado <span>{formatearPrecio(total)}</span></strong>
            <div className={diferencia < 0 ? "exceso" : ""}><span style={{width: Math.min(total / cesta.presupuesto, cesta.presupuesto / total) * 100 + "%"}}/></div>
            <small>{diferencia < 0 ? formatearPrecio(-diferencia) + " por encima" : "Te quedan " + formatearPrecio(diferencia)}</small>
        </div> : <p>Ninguna tienda cubre toda la cesta.</p>}
        {children}
        <div className="comparar-pie">
            <button onClick={() => comparar({ resultados: datos, cesta, productos })}>Comparar precios →</button>
        </div>
    </>;
}

export default ListaCompra;
