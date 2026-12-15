import { useEffect, useRef, useState } from "react";
import { iconos } from "../utils/comparador";
import { indicaciones } from "../utils/tiendas";
import { formatearDistancia } from "../utils/formato";

const claveWeb = import.meta.env.VITE_GOOGLE_MAPS_BROWSER_KEY;
let carga;

function cargarMapa() {
    if (!carga) carga = new Promise((resolve, reject) => {
        const script = document.createElement("script");
        const parametros = new URLSearchParams({
            key: claveWeb, callback: "iniciarMapaTiendas", language: "es", loading: "async", libraries: "marker"
        });
        window.iniciarMapaTiendas = () => resolve(window.google.maps);
        script.onerror = reject;
        script.async = true;
        script.src = "https://maps.googleapis.com/maps/api/js?" + parametros;
        document.head.appendChild(script);
    });
    return carga;
}

const punto = t => ({ lat: t.latitud, lng: t.longitud });

export default function MapaTiendas({ visible, resultado, tiendas, seleccion, seleccionar }) {
    const contenedor = useRef(null);
    const [mapa, setMapa] = useState(null);
    const [fallo, setFallo] = useState(false);
    const marcas = useRef([]);
    const listo = Number.isFinite(resultado?.latitud) && Number.isFinite(resultado?.longitud);

    useEffect(() => {
        if (!visible || !listo || !claveWeb || mapa || fallo) return;
        let activo = true;
        const error = () => { if (activo) setFallo(true); };
        const espera = setTimeout(error, 15000);
        cargarMapa().then(maps => {
            if (!activo) return;
            clearTimeout(espera);
            setMapa(new maps.Map(contenedor.current, {
                center:punto(resultado), zoom:14, mapId:import.meta.env.VITE_GOOGLE_MAP_ID || "DEMO_MAP_ID",
                mapTypeControl:false, streetViewControl:false, fullscreenControl:false, zoomControl:true
            }));
        }).catch(error);
        return () => { activo = false; clearTimeout(espera); };
    }, [visible, listo, mapa, fallo, resultado]);

    useEffect(() => {
        if (!visible || !listo || !claveWeb) return;
        window.gm_authFailure = () => setFallo(true);
        return () => { delete window.gm_authFailure; };
    }, [visible, listo]);

    useEffect(() => {
        if (!mapa || !visible || !listo || fallo) return;
        const maps = window.google.maps;
        const limites = new maps.LatLngBounds();
        marcas.current = [resultado, ...tiendas].map(t => {
            const origen = t === resultado;
            const nodo = document.createElement("div");
            nodo.className = origen ? "punto-origen" : "pin-tienda";
            if (!origen) {
                const logo = document.createElement("img");
                logo.src = iconos[t.cadena];
                logo.alt = "";
                nodo.appendChild(logo);
            }
            const posicion = punto(t);
            limites.extend(posicion);
            const marca = new maps.marker.AdvancedMarkerElement({
                map: mapa, position:posicion, title: origen ? resultado.zona : t.nombre, gmpClickable: !origen
            });
            marca.appendChild(nodo);
            if (!origen) marca.addEventListener("gmp-click", () => seleccionar(t));
            return { marca, activar(activa) {
                nodo.classList.toggle("pin-activo", activa);
                marca.zIndex = activa ? 10 : 1;
            }, tienda:t };
        });
        if (tiendas.length) mapa.fitBounds(limites, {top:125, bottom:48, left:46, right:46});
        else { mapa.setCenter(punto(resultado)); mapa.setZoom(14); }
        return () => {
            marcas.current.forEach(({ marca }) => { marca.map = null; });
            marcas.current = [];
        };
    }, [mapa, visible, listo, fallo, resultado, tiendas, seleccionar]);

    useEffect(() => {
        if (!mapa || !visible || fallo) return;
        for (const { activar, tienda } of marcas.current) activar(tienda === seleccion);
        if (seleccion) mapa.panTo(punto(seleccion));
    }, [mapa, seleccion, visible, tiendas, fallo]);

    const disponible = listo && claveWeb && !fallo;
    return <div className="mapa-tiendas" data-activo={!!disponible}>
        <div ref={contenedor} className="mapa-lienzo" hidden={!disponible} />
        {!disponible && <div className="mapa-aviso">
            <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M20 10c0 6-8 12-8 12S4 16 4 10a8 8 0 1 1 16 0M15 10a3 3 0 1 1-6 0 3 3 0 1 1 6 0"/></svg>
            {resultado ? "Mapa no disponible" : "Elige una ubicación"}
        </div>}
        {disponible && !mapa && <span role="status">Cargando mapa…</span>}
        {disponible && mapa && <>
            <button className="centrar" aria-label="Centrar en el origen" onClick={() => {
                seleccionar(null); mapa.panTo(punto(resultado));
            }}>◎</button>
            {seleccion && <div className="mapa-ficha">
                <img alt="" src={iconos[seleccion.cadena]}/>
                <div><b>{seleccion.nombre}</b> · {formatearDistancia(seleccion.distanciaMetros)}
                    <a href={indicaciones(seleccion)} target="_blank" rel="noreferrer">Cómo llegar ↗</a>
                </div>
                <button aria-label="Cerrar ficha" onClick={() => seleccionar(null)}>×</button>
            </div>}
        </>}
    </div>;
}
