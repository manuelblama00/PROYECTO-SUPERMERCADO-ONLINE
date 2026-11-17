import { useState } from "react";
import { buscarSupermercadosCercanos } from "../api/supermercados";
import { formatearDistancia } from "../utils/formato";
import "./BuscadorSupermercados.css";

const RADIOS = [
    { metros: 1000, etiqueta: "1 km" },
    { metros: 3000, etiqueta: "3 km" },
    { metros: 5000, etiqueta: "5 km" },
    { metros: 10000, etiqueta: "10 km" },
];

// Las cadenas que muestra la búsqueda, en el orden en que aparecen.
const CADENAS = ["Mercadona", "DIA", "El Corte Inglés"];

function enlaceMapa(supermercado) {
    const { latitud, longitud } = supermercado;
    // Formato oficial de enlaces de Google Maps: abre la app o la web con un marcador en esas coordenadas.
    return `https://www.google.com/maps/search/?api=1&query=${latitud},${longitud}`;
}

function BuscadorSupermercados() {
    const [codigoPostal, setCodigoPostal] = useState("");
    const [radio, setRadio] = useState(3000);
    // "inicial" | "cargando" | "error" | "listo"
    const [estado, setEstado] = useState("inicial");
    const [resultado, setResultado] = useState(null);
    const [mensajeError, setMensajeError] = useState("");

    function cambiarCodigoPostal(evento) {
        // Solo cifras y como máximo 5: al pegar "41 010" o "41010 Sevilla" se limpia el texto.
        // (Se hace aquí y no con maxLength, porque maxLength recorta antes de limpiar.)
        setCodigoPostal(evento.target.value.replace(/\D/g, "").slice(0, 5));
    }

    async function buscar(evento) {
        evento.preventDefault();
        if (estado === "cargando") {
            return;
        }

        // El backend vuelve a validarlo; aquí se evita una petición inútil.
        if (!/^\d{5}$/.test(codigoPostal)) {
            setMensajeError("Introduce un código postal de 5 cifras.");
            setEstado("error");
            return;
        }

        setEstado("cargando");
        try {
            const datos = await buscarSupermercadosCercanos(codigoPostal, radio);
            setResultado(datos);
            setEstado("listo");
        } catch (excepcion) {
            console.error("No se pudieron buscar los supermercados:", excepcion);
            setMensajeError(excepcion.message);
            setEstado("error");
        }
    }

    function mostrarResultado() {
        if (estado === "cargando") {
            return (
                <div className="buscador__aviso" role="status">
                    <span className="buscador__spinner" aria-hidden="true" />
                    <p>Buscando supermercados…</p>
                </div>
            );
        }

        if (estado === "error") {
            return (
                <div className="buscador__aviso buscador__aviso--error" role="alert">
                    <p className="buscador__aviso-titulo">{mensajeError}</p>
                </div>
            );
        }

        if (estado !== "listo") {
            return null;
        }

        const distancia = formatearDistancia(resultado.radioMetros);

        if (resultado.supermercados.length === 0) {
            return (
                <div className="buscador__aviso" role="status">
                    <p className="buscador__aviso-titulo">
                        No hay ningún Mercadona, DIA ni El Corte Inglés a menos de {distancia} de este código postal.
                    </p>
                    <p>Prueba con un radio mayor.</p>
                </div>
            );
        }

        return (
            <div className="buscador__resultado">
                <p className="buscador__zona">
                    Cerca de <strong>{resultado.zona}</strong> · radio de {distancia}
                </p>
                <div className="buscador__cadenas">
                    {CADENAS.map(cadena => {
                        const tiendas = resultado.supermercados.filter(tienda => tienda.cadena === cadena);
                        return (
                            <section key={cadena} className="buscador__cadena" aria-label={cadena}>
                                <h3 className="buscador__cadena-nombre">
                                    {cadena}
                                    <span className="buscador__cadena-total">{tiendas.length}</span>
                                </h3>
                                {tiendas.length === 0 ? (
                                    <p className="buscador__vacio">Ninguno a menos de {distancia}.</p>
                                ) : (
                                    <ul className="buscador__lista">
                                        {tiendas.map(tienda => (
                                            <li
                                                key={`${tienda.latitud}-${tienda.longitud}`}
                                                className="buscador__tienda"
                                            >
                                                <div className="buscador__tienda-datos">
                                                    <span className="buscador__tienda-nombre">{tienda.nombre}</span>
                                                    <span className="buscador__tienda-direccion">
                                                        {tienda.direccion ?? "Dirección no disponible"}
                                                    </span>
                                                    <a
                                                        className="buscador__tienda-mapa"
                                                        href={enlaceMapa(tienda)}
                                                        target="_blank"
                                                        rel="noreferrer"
                                                    >
                                                        Ver en el mapa
                                                    </a>
                                                </div>
                                                <span className="buscador__tienda-distancia">
                                                    {formatearDistancia(tienda.distanciaMetros)}
                                                </span>
                                            </li>
                                        ))}
                                    </ul>
                                )}
                            </section>
                        );
                    })}
                </div>
            </div>
        );
    }

    return (
        <section className="buscador" aria-labelledby="buscador-titulo">
            <h2 id="buscador-titulo" className="buscador__titulo">
                Supermercados cerca de ti
            </h2>
            <p className="buscador__descripcion">
                Escribe tu código postal y te mostramos los Mercadona, DIA y El Corte Inglés (incluido Hipercor) de la zona.
            </p>

            <form className="buscador__formulario" onSubmit={buscar} noValidate>
                <div className="buscador__campo">
                    <label htmlFor="codigo-postal">Código postal</label>
                    <input
                        id="codigo-postal"
                        name="codigoPostal"
                        type="text"
                        inputMode="numeric"
                        autoComplete="postal-code"
                        placeholder="41010"
                        value={codigoPostal}
                        onChange={cambiarCodigoPostal}
                    />
                </div>

                <div className="buscador__campo">
                    <label htmlFor="radio-busqueda">Distancia máxima</label>
                    <select
                        id="radio-busqueda"
                        name="radio"
                        value={radio}
                        onChange={evento => setRadio(Number(evento.target.value))}
                    >
                        {RADIOS.map(opcion => (
                            <option key={opcion.metros} value={opcion.metros}>
                                {opcion.etiqueta}
                            </option>
                        ))}
                    </select>
                </div>

                <button type="submit" className="buscador__boton" disabled={estado === "cargando"}>
                    {estado === "cargando" ? "Buscando…" : "Buscar"}
                </button>
            </form>

            {mostrarResultado()}

            {/* La licencia de OpenStreetMap (ODbL) obliga a citar la fuente. */}
            <p className="buscador__fuente">
                Datos de tiendas y ubicación: ©{" "}
                <a href="https://www.google.com/intl/es-419_ALL/help/terms_maps/" target="_blank" rel="noreferrer">
                    colaboradores de Google Maps
                </a>
            </p>
        </section>
    );
}

export default BuscadorSupermercados;
