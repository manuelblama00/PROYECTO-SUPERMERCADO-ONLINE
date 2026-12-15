import { useEffect, useRef, useState } from "react";
import { fotoReceta } from "../utils/fotoReceta";
import { formatearPrecio } from "../utils/formato";
import { completarCesta } from "../utils/receta";
import { pasosDe } from "../utils/pasos";
import Temporizador from "./Temporizador";
import "./Receta.css";

function FotoIngrediente({ ingrediente }) {
    const [fallo, setFallo] = useState(false);
    return ingrediente.imagenUrl && !fallo
        ? <img src={ingrediente.imagenUrl} alt="" onError={() => setFallo(true)} />
        : <span aria-hidden="true" className="inicial">{ingrediente.nombre[0]}</span>;
}

export default function Receta({ menu, dia, personas, volver, lista, setLista }) {
    const plato = menu.dias[dia];
    const [raciones, setRaciones] = useState(personas);
    const [despensa, setDespensa] = useState([]);
    const [aviso, setAviso] = useState("");
    const [actual, setActual] = useState(0);
    const [cocinar, setCocinar] = useState(false);
    const [pantalla, setPantalla] = useState(false);
    const panel = useRef(null);
    const pasos = pasosDe(plato);
    const paso = pasos[actual];
    const ingredientes = menu.ingredientesPorDia?.[dia]?.map(item => ({ ...item, ...item.raciones[raciones - 1] })) ?? [];
    const faltan = ingredientes.filter(item => !despensa.includes(item.productoId));

    useEffect(() => {
        const cambio = () => setPantalla(document.fullscreenElement === panel.current);
        document.addEventListener("fullscreenchange", cambio);
        return () => document.removeEventListener("fullscreenchange", cambio);
    }, []);
    useEffect(() => {
        panel.current.focus({ preventScroll: true });
        panel.current.scrollTop = 0;
        panel.current.scrollIntoView({ block: "start" });
    }, [cocinar, actual]);

    function agregar() {
        try {
            setLista(completarCesta(lista, faltan));
            setAviso("Cesta actualizada. Puedes revisarla en el catálogo.");
        } catch (error) {
            setAviso(error.message);
        }
    }

    function salir(finalizar) {
        if (document.fullscreenElement) document.exitFullscreen();
        setAviso("");
        if (finalizar) volver();
        else setCocinar(false);
    }

    return <article className="receta" ref={panel} tabIndex="-1" aria-label={plato.nombre}>
        <div className="fila-receta">
            <button onClick={() => salir(!cocinar)}>← {cocinar ? "Volver a la receta" : "Volver al menú semanal"}</button>
            {cocinar && document.fullscreenEnabled && <button onClick={async () => {
                try {
                    if (pantalla) await document.exitFullscreen();
                    else await panel.current.requestFullscreen();
                } catch { setAviso("Pantalla completa no disponible."); }
            }}>{pantalla ? "Salir de pantalla completa" : "Pantalla completa"}</button>}
        </div>
        {!cocinar ? <div className="receta-grid">
            <img className="protagonista" src={fotoReceta(plato.nombre)} alt={plato.nombre} />
            <section>
                <h1>{plato.nombre}</h1>
                <p>{plato.minutos} min · {plato.dificultad} · {formatearPrecio(menu.costePorRacion[dia])} / ración · {menu.cadenaReferencia}</p>
                <p>{plato.electrodomesticos.join(" · ") || "Sin electrodomésticos"}</p>
                <div className="fila-receta">
                    <h2>Ingredientes</h2>
                    <button aria-label="Quitar ración" disabled={raciones === 1} onClick={() => { setRaciones(raciones - 1); setAviso(""); }}>−</button>
                    <output>{raciones} {raciones === 1 ? "persona" : "personas"}</output>
                    <button aria-label="Añadir ración" disabled={raciones === 6} onClick={() => { setRaciones(raciones + 1); setAviso(""); }}>+</button>
                </div>
                {!ingredientes.length && <p role="alert">Faltan ingredientes. Vuelve a generar el menú.</p>}
                <p>Marca lo que ya tienes en casa.</p>
                {ingredientes.map(item => <label key={item.productoId} className="ingrediente">
                    <FotoIngrediente ingrediente={item} />
                    <span>{item.nombre}</span>
                    <b>{item.necesario} {item.unidad}</b>
                    <input type="checkbox" checked={despensa.includes(item.productoId)} onChange={e => {
                        setDespensa(e.target.checked ? [...despensa, item.productoId] : despensa.filter(id => id !== item.productoId));
                        setAviso("");
                    }} />
                </label>)}
                {Object.keys(plato.porPersona).some(n => n.startsWith("Alubias")) &&
                    <p>Peso en seco. Sigue el remojo y la cocción indicados en el envase.</p>}
                <button className="ancho" disabled={!faltan.length} onClick={agregar}>
                    {faltan.length ? "Completar cesta · " + faltan.length + (faltan.length === 1 ? " ingrediente" : " ingredientes") : "Tienes todos los ingredientes"}
                </button>
                <small>Solo se añaden los envases que faltan. Se conserva tu compra.</small>
                <button className="principal ancho" onClick={() => { setAviso(""); setCocinar(true); }}>Empezar a cocinar →</button>
            </section>
        </div> : <>
            <div className="fila-receta"><h1>{plato.nombre}</h1><b>Paso {actual + 1} de {pasos.length}</b></div>
            <progress aria-label="Elaboración" max={pasos.length} value={actual + 1} />
            <div className="receta-grid">
                <img className="accion" src={paso.foto} alt={paso.titulo} />
                <section>
                    <h2 aria-live="polite">{paso.titulo}</h2>
                    <p>{paso.texto}</p>
                    <b role="status">{aviso}</b>
                    {pasos.map((p, i) => <div key={i} hidden={i !== actual}>
                        <Temporizador avisarFin={setAviso} paso={p} numero={i + 1} />
                    </div>)}
                    <div className="fila-receta">
                        <button disabled={!actual} onClick={() => setActual(actual - 1)}>← Anterior</button>
                        {actual + 1 < pasos.length ?
                            <button className="principal" onClick={() => setActual(actual + 1)}>Siguiente →</button> :
                            <button className="principal" onClick={() => salir(true)}>Finalizar receta</button>}
                    </div>
                </section>
            </div>
            <nav aria-label="Pasos de la receta">
                {pasos.map((p, i) => <button key={i} aria-current={actual === i ? "step" : undefined} onClick={() => setActual(i)}>
                    <img src={p.foto} alt="" />{i + 1}. {p.titulo}
                </button>)}
            </nav>
        </>}
        {!cocinar && <p role="status">{aviso}</p>}
    </article>;
}
