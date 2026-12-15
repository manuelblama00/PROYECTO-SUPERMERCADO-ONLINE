import { useEffect, useRef, useState } from "react";
import { reloj } from "../utils/receta";

function avisar(audio) {
    if (!audio) return;
    for (const retraso of [0, 0.35, 0.7]) {
        const tono = audio.createOscillator();
        const volumen = audio.createGain();
        volumen.gain.value = 0.1;
        tono.connect(volumen).connect(audio.destination);
        const inicio = audio.currentTime + retraso;
        tono.start(inicio);
        tono.stop(inicio + 0.22);
    }
}

export default function Temporizador({ paso, numero, avisarFin }) {
    const [visible, setVisible] = useState(paso.minutos > 0);
    const [minutos, setMinutos] = useState(String(paso.minutos || 1));
    const [restante, setRestante] = useState(null);
    const [fin, setFin] = useState(null);
    const audio = useRef(null);
    const segundos = Math.round(Number(minutos) * 60);
    const valido = segundos >= 1 && segundos <= 14400;

    useEffect(() => () => { audio.current?.close(); }, []);
    useEffect(() => {
        if (!fin) return;
        const id = setInterval(() => {
            const quedan = Math.max(0, Math.ceil((fin - Date.now()) / 1000));
            setRestante(quedan);
            if (!quedan) {
                clearInterval(id);
                setFin(null);
                avisarFin("Tiempo cumplido · " + paso.titulo);
                avisar(audio.current);
            }
        }, 250);
        return () => clearInterval(id);
    }, [fin, avisarFin, paso.titulo]);

    function iniciar() {
        if (window.AudioContext) {
            audio.current ??= new window.AudioContext();
            audio.current.resume().catch(() => {});
        }
        avisarFin("");
        const duracion = restante || segundos;
        setRestante(duracion);
        setFin(Date.now() + duracion * 1000);
    }

    if (!visible) return <button className="ancho" onClick={() => setVisible(true)}>Añadir temporizador</button>;

    return <div className="temporizador">
        <label>Recordatorio · paso {numero}
            <input aria-label={"Minutos del paso " + numero} type="number" min="0.02" max="240" step="0.01"
                value={minutos} disabled={restante !== null} onChange={e => setMinutos(e.target.value)} /> min
        </label>
        <div className="fila-receta">
            <strong role="timer">{valido ? reloj(restante ?? segundos) : "--:--"}</strong>
            <button className="principal" disabled={!valido} onClick={fin ? () => setFin(null) : iniciar}>
                {fin ? "Pausar" : restante ? "Reanudar" : "Iniciar"}
            </button>
            <button aria-label="Reiniciar" onClick={() => {
                setFin(null);
                avisarFin("");
                setRestante(null);
                setMinutos(String(paso.minutos || 1));
            }}>↺</button>
        </div>
        <small>Tiempo orientativo. Ajústalo según el envase y tu equipo.</small>
        {restante === 0 && <b> · Terminado</b>}
    </div>;
}
