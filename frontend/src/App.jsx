import { useState } from "react";
import Gestion from "./pages/Gestion";
import Catalogo from "./pages/Catalogo";
import BuscadorSupermercados from "./components/BuscadorSupermercados";
import "./App.css";

function App() {
    const [vista, setVista] = useState("catalogo");
    const [revision, setRevision] = useState(0);
    return (
        <>
            <header className="cabecera">
                <div className="cabecera__contenido">
                    <svg className="cabecera__logo" viewBox="0 0 24 24" aria-hidden="true">
                        <path d="M5 9h14l-1.4 9.1a2 2 0 0 1-2 1.7H8.4a2 2 0 0 1-2-1.7L5 9Z" />
                        <path d="M9 9 11 4M15 9l-2-5M3.5 9h17" />
                        <path d="M10 13v3M14 13v3" />
                    </svg>
                    <div>
                        <p className="cabecera__nombre">Supermercado inteligente</p>
                        <p className="cabecera__lema">Compara y planifica tu compra semanal</p>
                    </div>
                </div>
            </header>

            <main className="contenido">
                <nav aria-label="Secciones" className="navegacion">
                    <button aria-pressed={vista === "catalogo"} onClick={() => setVista("catalogo")}>Catálogo</button>
                    <button aria-pressed={vista === "gestion"} onClick={() => setVista("gestion")}>Gestión</button>
                </nav>
                <div hidden={vista !== "catalogo"}>
                    <BuscadorSupermercados />
                    <Catalogo revision={revision} />
                </div>
                {vista === "gestion" && <Gestion onCambio={() => setRevision(actual => actual + 1)} />}
            </main>

            {/* La licencia CC BY-SA de las fotos obliga a citar la fuente. */}
            <footer className="pie">
                <p>
                    Imágenes de productos:{" "}
                    <a href="https://es.openfoodfacts.org" target="_blank" rel="noreferrer">
                        Open Food Facts
                    </a>{" "}
                    (CC BY-SA) y Mercadona
                </p>
            </footer>
        </>
    );
}

export default App;
