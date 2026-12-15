import FotoCesta from "./FotoCesta";
import { errorAsistente } from "../api/gestion";
import { useEffect, useRef, useState } from "react";
import { solicitarAhorro } from "../api/gestion";
import { cambiosPropuesta, verificarPreciosPropuesta } from "../utils/asistente";
import ResultadosComparacion from "./ResultadosComparacion";
import "./AsistenteAhorro.css";
import { formatearPrecio } from "../utils/formato";

const euros = formatearPrecio;

export function PropuestaAhorro({ cesta, propuesta, productos, ocupado, onAplicar, descartar }) {
    return <div className="asistente__propuesta">
        <div className="importes"><s>{euros(propuesta.totalOriginal)}</s> → <strong>{euros(propuesta.totalPropuesto)}</strong>
            <b>−{Number((100 * propuesta.ahorro / propuesta.totalOriginal).toFixed(1)).toLocaleString("es-ES")} %</b>
        </div>
        <strong>Ahorras {euros(propuesta.ahorro)}</strong>
        {!propuesta.dentroPresupuesto && <p>La cesta todavía supera tu presupuesto.</p>}
        {cambiosPropuesta(cesta, propuesta).map(cambio => {
            const producto = productos.find(p => p.id === cambio.productoId);
            return <div className="cambio" key={cambio.productoId}>
                <FotoCesta producto={producto}/>
                <span>{producto?.nombre ?? "Producto " + cambio.productoId}</span>
                <b>{cambio.antes} → {cambio.despues || "retirar"}</b>
            </div>;
        })}
        <details><summary>Ver detalles</summary>
            <p>IA · {propuesta.explicacion}</p>
            <p>Estimación con precios registrados. El ahorro puede incluir un cambio de tienda.</p>
            <ResultadosComparacion resultados={propuesta.resultados} presupuesto={cesta.presupuesto} productos={productos}/>
        </details>
        <div className="decision">
            <button disabled={ocupado} onClick={descartar}>Descartar</button>
            <button className="aplicar" disabled={ocupado} onClick={onAplicar} aria-label="Aplicar ahorro · Confirmar y aplicar a mi lista">
                {ocupado ? "Verificando…" : "Aplicar ahorro"}
            </button>
        </div>
    </div>;
}

function AsistenteAhorro({ enfocar, cesta, productos, onAplicar, imprescindibles }) {
    const [consentimiento, setConsentimiento] = useState(false);
    const [ocupado, setOcupado] = useState(false);
    const [respuesta, setRespuesta] = useState(null);
    const [error, setError] = useState("");
    const titulo = useRef(null);
    useEffect(() => {
        if (enfocar) titulo.current?.focus();
    }, [enfocar]);
    const activo = useRef(true);
    // ListaCompra remonta este componente al cambiar cesta/CP/presupuesto/revisión.
    // Las respuestas antiguas no pueden aplicarse a la nueva cesta.
    useEffect(() => { activo.current = true; return () => { activo.current = false; }; }, []);

    async function solicitar() {
        if (ocupado || !consentimiento) return;
        setOcupado(true); setError(""); setRespuesta(null);
        try {
            const datos = await solicitarAhorro({ cesta, imprescindibles, consentimiento });
            if (activo.current) setRespuesta(datos);
        } catch (excepcion) {
            if (activo.current) setError(errorAsistente(excepcion));
        } finally { if (activo.current) setOcupado(false); }
    }

    async function aplicar() {
        if (ocupado || !respuesta?.propuesta || !consentimiento) return;
        setOcupado(true); setError("");
        try {
            await verificarPreciosPropuesta(cesta, respuesta.propuesta);
            if (activo.current) onAplicar(respuesta.propuesta.productos);
        } catch (excepcion) {
            if (activo.current) { setError(excepcion.message); setRespuesta(null); }
        } finally { if (activo.current) setOcupado(false); }
    }

    return <section className="asistente" aria-label="Asistente de ahorro con IA">
        <h3 ref={titulo} tabIndex={-1}>✦ Ahorro con IA</h3>
        {!respuesta?.propuesta && <>
            <details>
                <summary>Cómo funciona y privacidad</summary>
                <p>Cierra el candado para mantener una cantidad. La IA propone reducir o retirar otros productos.</p>
                <p>OpenRouter y su proveedor reciben la cesta, el presupuesto y los precios públicos. No se enviarán mi código postal ni mis credenciales. Evita datos personales.
                    {" "}<a href="https://openrouter.ai/privacy" target="_blank" rel="noreferrer">Privacidad</a></p>
            </details>
            <label><input type="checkbox" checked={consentimiento} disabled={ocupado}
                onChange={e => setConsentimiento(e.target.checked)}/>
                Acepto enviar esta cesta, presupuesto y precios a OpenRouter y su proveedor.</label>
            <button className="aplicar" disabled={!consentimiento || ocupado} onClick={solicitar}>
                {ocupado ? "Consultando…" : "Buscar ahorro"}
            </button>
        </>}
        {error && <p role="alert">{error}</p>}
        {respuesta && !respuesta.propuesta && <p role="status">{respuesta.mensaje}</p>}
        {respuesta?.propuesta && <PropuestaAhorro cesta={cesta} propuesta={respuesta.propuesta}
            productos={productos} ocupado={ocupado} onAplicar={aplicar} descartar={() => setRespuesta(null)}/>}
    </section>;
}
export default AsistenteAhorro;
