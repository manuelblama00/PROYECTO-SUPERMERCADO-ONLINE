import { errorAsistente } from "../api/gestion";
import GenerarMenu from "./GenerarMenu";
import { useState } from "react";
import "./Planificador.css";
import { solicitarMenu } from "../api/gestion";
import { formatearPrecio } from "../utils/formato";

import Semana from "./Semana";

const cadenas = ["Comparar las tres", "Mercadona", "DIA", "El Corte Inglés"];

const aparatos = [
    ["Microondas", 17, 17, 28, 17],
    ["Batidora", 88, 15, 16, 24],
    ["Freidora de aire", 16, 47, 21, 21],
    ["Placa", 50, 55, 40, 8],
    ["Robot de cocina", 85, 46, 22, 24],
    ["Horno", 50, 81, 39, 36],
];
const todos = [...aparatos.map(([nombre]) => nombre), "Frigorífico"];
const clave = "planificador.cocina.v1";

function leerCocina() {
    try {
        const lista = JSON.parse(localStorage.getItem(clave));
        if (Array.isArray(lista) && lista.every(n => todos.includes(n)))
            return todos.filter(n => lista.includes(n));
    } catch { /* El navegador puede bloquear el almacenamiento. */ }
    return todos;
}

function Cocina({ equipos, cambiar, ocupado }) {
    function alternar(nombre) {
        cambiar(equipos.includes(nombre) ? equipos.filter(n => n !== nombre) : [...equipos, nombre]);
    }
    return <section className="cocina" aria-label="Mi cocina">
        <div className="cocina__foto">
            <img src="/cocina.png" alt="" width="1024" height="1024" />
            {aparatos.map(([nombre, x, y, ancho, alto]) => {
                const activo = equipos.includes(nombre);
                return <button key={nombre} disabled={ocupado} aria-label={nombre} title={nombre}
                    aria-pressed={activo} onClick={() => alternar(nombre)}
                    style={{ left: x + "%", top: y + "%", width: ancho + "%", height: alto + "%" }}>
                    <span aria-hidden="true">{activo ? "✓" : "+"}</span>
                    <small>{nombre}</small>
                </button>;
            })}
        </div>
    </section>;
}

function enfocarPlan() {
    window.requestAnimationFrame(() => {
        const panel = document.getElementById("flujo-plan");
        if (panel?.offsetWidth) {
            panel.focus({ preventScroll: true });
            panel.scrollIntoView({ block: "start" });
        }
    });
}

function Mesa({ personas }) {
    return <div className="mesa" aria-hidden="true">
        <img src="/images/planificador/mesa.webp" alt="" />
        {Array.from({ length: personas }, (_, i) =>
            <img key={i} className="vajilla" src="/images/planificador/plato.webp" alt=""
                style={{ transform: "rotate(" + (360 * i / personas) + "deg) translateY(122%)" }} />)}
    </div>;
}

export default function Planificador({ onAplicar, lista, setLista }) {
    const [paso, setPaso] = useState(1);
    function ir(n) {
        limpiar();
        setPaso(n);
        enfocarPlan();
    }
    const [equipos, setEquipos] = useState(leerCocina);
    function cambiarCocina(lista) {
        limpiar();
        setEquipos(lista);
        try { localStorage.setItem(clave, JSON.stringify(lista)); }
        catch { /* La selección sigue activa durante esta sesión. */ }
    }
    const [personas, setPersonas] = useState(2);
    const [presupuesto, setPresupuesto] = useState("60");
    const [cadena, setCadena] = useState(cadenas[0]);

    const [menu, setMenu] = useState(null);
    const [acepta, setAcepta] = useState(false);
    const [ocupado, setOcupado] = useState(false);
    const [error, setError] = useState("");

    function limpiar() {
        setMenu(null);
        setError("");
    }

    async function generar(usarIa, semanaLocal = 0) {
        setError("");
        setOcupado(true);
        setPaso(4);
        setMenu(null);
        try {
            setMenu(await solicitarMenu({ electrodomesticos: equipos, personas, presupuesto: importe, cadena, usarIa, semanaLocal, consentimiento: usarIa && acepta }));
        } catch (e) {
            setMenu(null);
            setError(errorAsistente(e) + (usarIa ? " Puedes crear un menú clásico." : ""));
        } finally {
            setOcupado(false);
            enfocarPlan();
        }
    }

    const importe = Number(presupuesto);
    const valido = importe > 0 && importe <= 9999999.99 && Number(importe.toFixed(2)) === importe;

    const comensales = personas + (personas === 1 ? " persona" : " personas");
    const titulos = ["¿Para cuántas personas?", "Presupuesto semanal", "¿Qué tienes en la cocina?",
        ocupado ? "Preparamos tu menú" : "¿Cómo creamos tu menú?"];

    return <section className="plan" id="flujo-plan" tabIndex="-1" aria-label="Planificador semanal">
        {menu ? <Semana lista={lista} setLista={setLista} menu={menu} personas={personas} presupuesto={presupuesto}
            generar={generar} editar={() => ir(1)} onAplicar={onAplicar} /> :
            <div className="flujo-menu">
                {paso === 1 && <Mesa personas={personas} />}
                {paso === 2 && <img src="/images/planificador/bolsa.webp" alt="" />}
                {paso === 3 && <Cocina equipos={equipos} cambiar={cambiarCocina} ocupado={ocupado} />}
                {paso === 4 && <div className={ocupado ? "carrito cargando" : "carrito"}>
                    <img src="/images/planificador/carrito.webp" alt="" />
                    {ocupado && ["🍅", "🥕", "🥦"].map(alimento =>
                        <span key={alimento} aria-hidden="true">{alimento}</span>)}
                </div>}
                <div className="preferencias">
                    <b>Paso {paso} de 4</b>
                    <progress aria-label="Configuración" value={paso} max="4" />
                    <h1>{titulos[paso - 1]}</h1>
                    {paso === 1 && <div className="contador">
                        <button aria-label="Quitar persona" disabled={personas === 1} onClick={() => setPersonas(personas - 1)}>−</button>
                        <output>{comensales}</output>
                        <button aria-label="Añadir persona" disabled={personas === 6} onClick={() => setPersonas(personas + 1)}>+</button>
                    </div>}
                    {paso === 2 && <>
                        <label className="importe"><input aria-label="Presupuesto en euros" type="number" step="0.01"
                            min="0.01" max="9999999.99" value={presupuesto} aria-invalid={!valido}
                            onChange={e => setPresupuesto(e.target.value)} /> €</label>
                        <input aria-label="Ajustar presupuesto" type="range" min="1" max="300"
                            value={Math.min(300, Math.max(1, importe))} onChange={e => setPresupuesto(e.target.value)} />
                        <output>{valido ? formatearPrecio(importe / personas) + " por persona" : "Indica entre 0,01 y 9.999.999,99 € (máximo dos decimales)."}</output>
                        <label>Supermercado
                            <select value={cadena} onChange={e => setCadena(e.target.value)}>
                                {cadenas.map(nombre => <option key={nombre}>{nombre}</option>)}
                            </select>
                        </label>
                    </>}
                    {paso === 3 && <>
                        <p>Elige tus electrodomésticos.</p>
                        <div className="equipos">{equipos.filter(n => n !== "Frigorífico").map(n => <span key={n}>{n} ✓</span>)}</div>
                        <div className="cocina__pie">
                            <label><input type="checkbox" disabled={ocupado} checked={equipos.includes("Frigorífico")}
                                onChange={() => cambiarCocina(equipos.includes("Frigorífico") ? equipos.filter(n => n !== "Frigorífico") : [...equipos, "Frigorífico"])} /> Frigorífico</label>
                            <span role="status">{equipos.length} de {todos.length}</span>
                            <button disabled={ocupado} onClick={() => cambiarCocina(equipos.length ? [] : todos)}>
                                {equipos.length ? "Quitar todos" : "Marcar todos"}
                            </button>
                        </div>
                    </>}
                    {paso === 4 && <>
                        <p>{comensales} · {formatearPrecio(importe)} · 7 días</p>
                        <p>{cadena} · {equipos.length} {equipos.length === 1 ? "aparato" : "aparatos"}</p>
                        <GenerarMenu ocupado={ocupado} acepta={acepta} setAcepta={setAcepta}
                            generar={generar} error={error} />
                    </>}
                    {!ocupado && <div className="acciones">
                        {paso > 1 && <button onClick={() => ir(paso - 1)}>← Atrás</button>}
                        {paso < 4 && <button className="principal" disabled={!valido} onClick={() => ir(paso + 1)}>Continuar →</button>}
                    </div>}
                </div>
            </div>}
    </section>;
}
