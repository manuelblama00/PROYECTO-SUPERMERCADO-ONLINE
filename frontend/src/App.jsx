import Comparador from "./pages/Comparador";
import Cabecera from "./components/Cabecera";
import Planificador from "./pages/Planificador";
import { useEffect, useState } from "react";
import Gestion from "./pages/Gestion";
import Catalogo from "./pages/Catalogo";
import BuscadorSupermercados from "./components/BuscadorSupermercados";
import "./App.css";

function App() {
    const [vista, setVista] = useState("catalogo");
    const [cadena, setCadena] = useState("");
    const [comparacion, setComparacion] = useState(null);
    const [cesta, setCesta] = useState(false);
    const [busqueda, setBusqueda] = useState("");
    const [lista, setLista] = useState([]);
    const [compra, setCompra] = useState({ version: 0, presupuesto: "" });

    useEffect(() => {
        if (window.location.pathname.startsWith("/admin")) return;
        const titulos = { catalogo:"Catálogo", plan:"Planificador", comparador:"Comparar precios", tiendas:"Tiendas cercanas" };
        document.title = titulos[vista] + " · Supermercado";
    }, [vista]);

    function aplicarMenu(items, presupuesto) {
        const lista = items.map(({ productoId, cantidad }) => ({ productoId, cantidad: String(cantidad) }));
        setLista(lista);
        setCesta(true);
        setBusqueda("");
        setCompra(anterior => ({ version: anterior.version + 1, presupuesto }));
        setVista("catalogo");
        window.scrollTo(0, 0);
    }

    if (window.location.pathname.replace(/\/+$/, "") === "/admin") {
        return <Gestion seccion={vista.startsWith("gestion-") ? vista : "gestion-resumen"} navegar={setVista} />;
    }

    return (
        <>
            <a className="saltar" href="#contenido">Saltar al contenido</a>
            <Cabecera vista={vista} navegar={setVista} busqueda={busqueda} buscar={texto => {
                setBusqueda(texto);
                setVista("catalogo");
                window.scrollTo(0, 0);
            }} cantidad={lista.length} abrirCesta={() => {
                setVista("catalogo");
                setCesta(true);
            }} />

            <main id="contenido" tabIndex={-1} className="contenido">
                {vista === "comparador" && <Comparador {...comparacion} encontrar={nombre => {
                    setCadena(nombre);
                    setVista("tiendas");
                    window.scrollTo(0, 0);
                }} volver={destino => {
                    setVista("catalogo");
                    setCesta(destino);
                }}/>}
                <div hidden={vista !== "tiendas"}><BuscadorSupermercados visible={vista === "tiendas"} cadena={cadena} filtrar={setCadena} /></div>
                <div hidden={vista !== "catalogo"}>
                    <Catalogo comparar={datos => {
                        setComparacion(datos);
                        setVista("comparador");
                        window.scrollTo(0, 0);
                    }} lista={lista} setLista={setLista} key={compra.version} compra={compra} abrirCesta={cesta}
                        cerrarCesta={() => setCesta(false)} busqueda={busqueda} limpiar={() => setBusqueda("")}
                        planificar={() => { setVista("plan"); window.scrollTo(0, 0); }} />
                </div>
                <div hidden={vista !== "plan"}><Planificador lista={lista} setLista={setLista} onAplicar={aplicarMenu} /></div>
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
