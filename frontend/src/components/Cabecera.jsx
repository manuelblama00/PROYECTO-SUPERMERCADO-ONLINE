const rutas = [
    ["catalogo", "Catálogo", "M3 3h7v7H3z M14 3h7v7h-7z M3 14h7v7H3z M14 14h7v7h-7z"],
    ["plan", "Planificador IA", "M4 5h16v16H4z M8 3v4m8-4v4M4 10h16m-11 5 2 2 4-4"],
    ["tiendas", "Tiendas cercanas", "M20 10c0 6-8 12-8 12S4 16 4 10a8 8 0 1 1 16 0M15 10a3 3 0 1 1-6 0 3 3 0 1 1 6 0"]
];
function Icono({ trazo }) {
    return <svg viewBox="0 0 24 24" aria-hidden="true"><path d={trazo} /></svg>;
}

export default function Cabecera({ vista, navegar, cantidad = 0, abrirCesta, busqueda, buscar }) {
    function ir(id) {
        navegar(id);
        window.scrollTo(0, 0);
    }

    return <header className="cabecera">
        <nav className="barra" aria-label="Secciones">
            <button className="marca" onClick={() => ir("catalogo")} aria-label="Inicio">
                <Icono trazo="M11 21C10 10 14 4 23 2Q23 15 11 16M10 19Q1 19 1 7Q10 8 10 19" />
                <span>Supermercado</span>
            </button>
            <div className="rutas">
                {rutas.map(([id, texto, trazo]) =>
                    <button key={id} aria-pressed={vista === id} onClick={() => ir(id)}>
                        <Icono trazo={trazo} />{texto}
                    </button>)}
            </div>
            <label className="buscar-tienda">
                <Icono trazo="M17 10a7 7 0 1 1-14 0 7 7 0 0 1 14 0m-2 5 6 6" />
                <input type="search" aria-label="Buscar por producto o marca" placeholder="Buscar productos"
                    value={busqueda} onChange={e => buscar(e.target.value)} />
            </label>
            <button className="mi-cesta" aria-haspopup="dialog" onClick={abrirCesta}>
                <Icono trazo="M3 4h3l3 12h10l2-8H7M10 20h1m6 0h1" />
                Mi cesta <b aria-live="polite">{cantidad}</b>
            </button>
        </nav>
    </header>;
}
