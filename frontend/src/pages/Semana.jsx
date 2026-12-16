import { useState } from "react";
import Receta from "./Receta";
import { fotoReceta } from "../utils/fotoReceta";
import { formatearPrecio } from "../utils/formato";

const dias = ["Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo"];

export default function Semana({ menu, personas, presupuesto, generar, editar, onAplicar, lista, setLista }) {
    const [dia, setDia] = useState(null);
    if (dia !== null) return <Receta menu={menu} dia={dia} personas={personas} lista={lista} setLista={setLista}
        volver={() => {
            setDia(null);
            window.requestAnimationFrame(() => document.getElementById("dia-" + dia)?.focus());
        }} />;

    return <section className="semana" aria-label="Menú semanal">
        <header>
            <h1>Tu menú semanal</h1>
            <span>{personas} {personas === 1 ? "persona" : "personas"} · {menu.conIa ? "Con IA" : "Sin IA"}</span>
            <button onClick={editar}>Editar preferencias</button>
        </header>
        {!menu.dentroPresupuesto
            ? <p role="status">No hemos encontrado una semana dentro del límite. Esta opción lo supera en {formatearPrecio(menu.precios[0].total - Number(presupuesto))}.</p>
            : menu.ajustado && <p role="status">Hemos cambiado algunos platos para ajustar la compra a tu presupuesto.</p>}
        {!menu.conIa && menu.disponibles > 7 && (
            <div className="semanas-locales" role="group" aria-label="Cambiar semana local">
                {Array.from({ length: Math.min(6, Math.ceil(menu.disponibles / 7)) }, (_, i) =>
                    <button key={i} aria-pressed={menu.semanaLocal === i}
                        onClick={() => generar(false, i)}>Semana {i + 1}</button>)}
            </div>
        )}
        <div className="platos">
            {menu.dias.map((plato, i) => <button key={dias[i]} id={"dia-" + i} onClick={() => setDia(i)}>
                    <img src={fotoReceta(plato.nombre)} alt="" />
                    <b>{dias[i]}</b>
                    <strong>{plato.nombre}</strong>
                    <span><mark>{formatearPrecio(menu.costePorRacion[i])} / ración</mark> {plato.minutos} min</span>
            </button>)}
            <article className="balance">
                <h2>Compra semanal</h2>
                <strong>{formatearPrecio(menu.precios[0].total)}</strong>
                <span>de {formatearPrecio(Number(presupuesto))} · {menu.precios[0].supermercado}</span>
                <progress aria-label="Presupuesto utilizado" value={menu.precios[0].total} max={presupuesto} />
                <b>{menu.dentroPresupuesto ? "Dentro del presupuesto" : "Superas el presupuesto"}</b>
                <button className="principal" onClick={() => document.getElementById("compra-plan").focus()}>Revisar cesta →</button>
            </article>
        </div>
        <p>Abre cada día para ver la preparación. Se presupone agua en casa. Sigue las instrucciones del envase y revisa los alérgenos. Esta selección no cubre toda la alimentación semanal.</p>
        <h2 tabIndex="-1" id="compra-plan">Compra para {personas} {personas === 1 ? "persona" : "personas"}</h2>
        {menu.compra.map(c => <div className="envase" key={c.productoId}>
            <span>{c.nombre} · {c.necesario} {c.unidad}</span>
            <b>{c.cantidad} {c.unidadesPack > 1
                ? (c.cantidad === 1 ? "pack de " : "packs de ") + c.unidadesPack + " × "
                : "× "}{c.formato} {c.unidad}</b>
        </div>)}
        <p>Precios registrados por envases completos. La marca de los básicos cambia según la cadena.</p>
        {menu.precios.map(r => <div key={r.supermercado} className="envase">
            <span>{r.supermercado}</span><b>{formatearPrecio(r.total)}</b>
        </div>)}
        <p>Solo se muestran cadenas con compra completa. Al aplicar se sustituirán tu cesta y tu presupuesto. Pulsa Comparar en la cesta para actualizar precios y consultar fuentes.</p>
        <button className="principal" onClick={() => {
            if (window.confirm("¿Sustituir la cesta actual por los envases de esta semana?")) onAplicar(menu.compra, presupuesto);
        }}>Sustituir mi cesta por esta compra</button>
    </section>;
}
