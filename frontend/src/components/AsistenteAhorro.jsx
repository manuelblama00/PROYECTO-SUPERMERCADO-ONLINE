import { useEffect, useRef, useState } from "react";
import { solicitarAhorro } from "../api/gestion";
import { cambiosPropuesta, verificarPreciosPropuesta } from "../utils/asistente";
import ResultadosComparacion from "./ResultadosComparacion";
import "./AsistenteAhorro.css";
import { formatearPrecio } from "../utils/formato";

const euros = formatearPrecio;

export function PropuestaAhorro({ cesta, propuesta, productos, ocupado, onAplicar }) {
    return <div className="asistente__propuesta">
        <p>Mejor total original: <strong>{euros(propuesta.totalOriginal)}</strong>.
            Nuevo mejor total: <strong>{euros(propuesta.totalPropuesto)}</strong>.
            Ahorro: <strong>{euros(propuesta.ahorro)}</strong>.</p>
        <p>{propuesta.dentroPresupuesto ? "La propuesta entra en tu presupuesto." : "La propuesta ahorra, pero todavía supera tu presupuesto."}</p>
        <ul>{cambiosPropuesta(cesta, propuesta).map(cambio => <li key={cambio.productoId}>
            {productos.find(p => p.id === cambio.productoId)?.nombre ?? `Producto ${cambio.productoId}`}:
            {" "}{cambio.antes} → {cambio.despues === 0 ? "retirar" : cambio.despues}
        </li>)}</ul>
        <p>Explicación generada por IA (puede equivocarse): {propuesta.explicacion}</p>
        <p>Los importes anteriores los calcula la aplicación con precios registrados, que pueden ser antiguos.
            El ahorro puede incluir un cambio de supermercado. Revisa las fechas y fuentes.</p>
        <ResultadosComparacion resultados={propuesta.resultados} presupuesto={cesta.presupuesto} productos={productos} />
        <button type="button" disabled={ocupado} onClick={onAplicar}>
            {ocupado ? "Consultando…" : "Confirmar y aplicar a mi lista"}
        </button>
        <p>Solo cambia tu lista en este navegador. Después pulsa Comparar para actualizarla.</p>
    </div>;
}

function AsistenteAhorro({ cesta, productos, onAplicar }) {
    const [imprescindibles, setImprescindibles] = useState([]);
    const [consentimiento, setConsentimiento] = useState(false);
    const [ocupado, setOcupado] = useState(false);
    const [respuesta, setRespuesta] = useState(null);
    const [error, setError] = useState("");
    const activo = useRef(true);
    // ListaCompra remonta este componente al cambiar cesta/CP/presupuesto/revisión.
    // Las respuestas antiguas no pueden aplicarse a la nueva cesta.
    useEffect(() => { activo.current = true; return () => { activo.current = false; }; }, []);

    function cambiarImprescindible(id) {
        setImprescindibles(actual => actual.includes(id) ? actual.filter(valor => valor !== id) : [...actual, id]);
        setRespuesta(null);
    }

    async function solicitar() {
        if (ocupado || !consentimiento) return;
        setOcupado(true); setError(""); setRespuesta(null);
        try {
            const datos = await solicitarAhorro({ cesta, imprescindibles, consentimiento });
            if (activo.current) setRespuesta(datos);
        } catch (excepcion) {
            if (activo.current) setError(excepcion.estado === 401
                ? "Inicia sesión en Gestión y vuelve a Catálogo para usar el asistente gratuito."
                : excepcion.message);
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
        <h3>Ayúdame a ahorrar</h3>
        <p>Asistente gratuito para hasta 20 productos. Requiere iniciar sesión en Gestión.
            Reducirá cantidades; marca lo que deba conservar exactamente.</p>
        <fieldset disabled={ocupado}>
            <legend>Productos imprescindibles</legend>
            {cesta.productos.map(item => <label key={item.productoId}>
                <input type="checkbox" checked={imprescindibles.includes(item.productoId)}
                    onChange={() => cambiarImprescindible(item.productoId)} />
                {productos.find(p => p.id === item.productoId)?.nombre ?? `Producto ${item.productoId}`}
                {" "}(mantener {item.cantidad})
            </label>)}
        </fieldset>
        <label><input type="checkbox" checked={consentimiento} disabled={ocupado}
            onChange={evento => { setConsentimiento(evento.target.checked); setRespuesta(null); }} />
            Acepto enviar esta cesta, presupuesto y precios públicos a OpenRouter y al proveedor gratuito seleccionado.
            No se enviarán mi código postal ni las credenciales. No incluyas datos personales en los productos.
        </label>
        <p>La disponibilidad y el tratamiento de datos dependen del proveedor.
            {" "}<a href="https://openrouter.ai/privacy" target="_blank" rel="noreferrer">Privacidad de OpenRouter</a>.
            Hasta 50 intentos diarios por servidor, con pausas; sin cambio automático a pago.</p>
        <button type="button" disabled={!consentimiento || ocupado} onClick={solicitar}>
            {ocupado ? "Consultando…" : "Solicitar propuesta gratuita"}
        </button>
        {ocupado && <p role="status">Consultando. Tu lista no se modificará automáticamente.</p>}
        {error && <p role="alert">{error}</p>}
        {respuesta && <p role="status">{respuesta.mensaje}</p>}
        {respuesta?.propuesta && <PropuestaAhorro cesta={cesta} propuesta={respuesta.propuesta}
            productos={productos} ocupado={ocupado} onAplicar={aplicar} />}
    </section>;
}
export default AsistenteAhorro;
