import { useEffect, useMemo, useRef, useState } from "react";
import { buscarSupermercadosCercanos } from "../api/supermercados";
import { buscarPorUbicacion } from "../api/gestion";
import { formatearDistancia } from "../utils/formato";
import { esCodigoPostalValido } from "../utils/cesta";
import { iconos } from "../utils/comparador";
import { indicaciones, posicionActual, tiendasVisibles } from "../utils/tiendas";
import MapaTiendas from "./MapaTiendas";
import "./BuscadorSupermercados.css";

export default function BuscadorSupermercados({ visible, cadena, filtrar }) {
    const [cp, setCp] = useState("");
    const [radio, setRadio] = useState(3000);
    const [resultado, setResultado] = useState(null);
    const [buscando, setBuscando] = useState(false);
    const [error, setError] = useState("");
    const [elegida, seleccionar] = useState(null);
    const lista = useRef(null);
    const tiendas = useMemo(() => tiendasVisibles(resultado?.supermercados ?? [], cadena), [resultado, cadena]);
    const seleccion = tiendas.includes(elegida) ? elegida : null;

    useEffect(() => {
        if (!visible || !seleccion) return;
        const fila = lista.current.querySelector('[aria-pressed="true"]');
        if (fila) lista.current.scrollTop = fila.offsetTop - lista.current.clientHeight / 3;
    }, [seleccion, visible]);

    async function buscar(gps, metros = radio) {
        if (buscando) return;
        setError("");
        seleccionar(null);
        if (!gps && !esCodigoPostalValido(cp)) {
            setError("Introduce un código postal español válido.");
            return;
        }
        if (!gps && resultado?.codigoPostal === cp && resultado.radioMetros === metros) return;
        setResultado(null);
        setBuscando(true);
        try {
            const datos = gps
                ? await buscarPorUbicacion({ ...await posicionActual(), radio:metros })
                : await buscarSupermercadosCercanos(cp, metros);
            if (gps) setCp("");
            setResultado(datos);
            lista.current.scrollTop = 0;
        } catch (e) {
            setResultado(null);
            setError(e.message?.includes("Usa el código postal") ? e.message : "No se pudo buscar. Revisa la zona e inténtalo de nuevo.");
        } finally {
            setBuscando(false);
        }
    }

    return <section className="localizador">
        <header><h1>Tiendas cercanas</h1>
            <select aria-label="Radio de búsqueda" value={radio} disabled={buscando} onChange={e => {
                const metros = Number(e.target.value);
                setRadio(metros);
                if (resultado) buscar(!resultado.codigoPostal, metros);
            }}>
                {[1,3,5,10].map(km => <option key={km} value={km*1000}>Radio · {km} km</option>)}
            </select>
        </header>
        <div className="tiendas-grid">
            <div className="controles-zona">
                <form onSubmit={e => { e.preventDefault(); buscar(false); }}>
                    <input aria-label="Código postal" placeholder="Código postal" inputMode="numeric"
                        autoComplete="postal-code" disabled={buscando} value={cp} onChange={e => {
                            setCp(e.target.value.replace(/\D/g, "").slice(0,5));
                            setResultado(null); seleccionar(null); setError("");
                        }}/>
                    <button aria-label="Buscar" disabled={buscando}>
                        <svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="10" cy="10" r="7"/><path d="m15 15 6 6"/></svg>
                    </button>
                </form>
                <button className="usar-posicion" disabled={buscando} onClick={() => buscar(true)}>◎ Usar mi ubicación</button>
                <div role="group" aria-label="Filtrar por cadena">
                    {["", "Mercadona", "DIA", "El Corte Inglés"].map(nombre => <button key={nombre} aria-pressed={nombre === cadena}
                        onClick={() => { seleccionar(null); filtrar(nombre); lista.current.scrollTop = 0; }}>{nombre || "Todos"}</button>)}
                </div>
                {error && <p role="alert">{error}</p>}
                {buscando && <p role="status">Buscando tiendas…</p>}
            </div>
            <MapaTiendas visible={visible} resultado={resultado} tiendas={tiendas} seleccion={seleccion} seleccionar={seleccionar}/>
            <div className="zona-listado" hidden={!resultado || buscando}>
                <div role="status">{tiendas.length} {tiendas.length === 1 ? "tienda" : "tiendas"} · {resultado?.zona}
                    <small>Más cercanas ↓</small></div>
                {!tiendas.length && <p>Prueba otra cadena o amplía el radio.</p>}
                <div ref={lista} className="lista-zona">
                    {tiendas.map(t => <article key={[t.cadena,t.latitud,t.longitud,t.nombre].join("-")}>
                        <button aria-pressed={seleccion === t} onClick={() => {
                            seleccionar(t);
                            if (window.matchMedia("(max-width: 840px)").matches)
                                document.querySelector(".mapa-tiendas[data-activo=true]")?.scrollIntoView({block:"start"});
                        }}>
                            <img src={iconos[t.cadena]} alt=""/>
                            <span><b>{t.nombre}</b>{t.direccion || "Sin dirección"}</span>
                            <strong>{formatearDistancia(t.distanciaMetros)}</strong>
                        </button>
                        <a aria-label={"Cómo llegar a " + t.nombre} href={indicaciones(t)} target="_blank" rel="noreferrer">Cómo llegar ↗</a>
                    </article>)}
                </div>
                <small>Distancias en línea recta · {resultado?.proveedor === "osm"
                    ? <a href="https://www.openstreetmap.org/copyright">© OpenStreetMap</a>
                    : <a href="https://maps.google.com/">Google Maps</a>}</small>
            </div>
        </div>
    </section>;
}
