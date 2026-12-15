import { useEffect, useState, useRef } from "react";
import { obtenerProductos } from "../api/productos";
import TarjetaProducto from "../components/TarjetaProducto";
import ListaCompra from "../components/ListaCompra";
import { obtenerPreciosActuales } from "../api/precios";
import { MAX_PRODUCTOS_CESTA } from "../utils/cesta";
import { categoriaDe, filtrarProductos, conPrecios, ordenarProductos } from "../utils/catalogo";
import "./Catalogo.css";

// Orden de las fotos en la lámina local de cuatro columnas.
const fotos = ["Lácteos", "Panadería", "Frutas y verduras", "Carnes y pescados",
    "Despensa", "Desayunos", "Bebidas", "Dulces y aperitivos",
    "Higiene personal", "Limpieza", "Bebidas alcohólicas", "Sin categoría"];

function fotoCategoria(nombre) {
    const i = fotos.includes(nombre) ? fotos.indexOf(nombre) : 11;
    return { backgroundPosition: ((i % 4) * 100 / 3) + "% " + Math.floor(i / 4) * 50 + "%" };
}

const BLOQUE = 20;

function Catalogo({ comparar, abrirCesta, cerrarCesta, busqueda, limpiar, planificar, revision = 0, compra, lista, setLista }) {
    const [productos, setProductos] = useState([]);
    const [cargando, setCargando] = useState(true);
    const [error, setError] = useState(false);
    const [orden, setOrden] = useState("menor");
    const [limite, setLimite] = useState(BLOQUE);
    const [errorPrecios, setErrorPrecios] = useState(false);

    const panel = useRef(null);
    const [filtros, setFiltros] = useState(false);
    const [economicos, setEconomicos] = useState(false);
    const [categoria, setCategoria] = useState("");
    const categorias = [...new Set(productos.map(categoriaDe))].sort((a,b) => a.localeCompare(b, "es"));
    const resultados = filtrarProductos(productos, busqueda, categoria);
    const visibles = ordenarProductos(economicos && !errorPrecios
        ? resultados.filter(p => p.precios[0]?.precio <= 2) : resultados, orden);
    const [recarga, setRecarga] = useState(0);

    useEffect(() => {
        if (abrirCesta && panel.current && !panel.current.open) {
            panel.current.showModal();
            panel.current.scrollTop = 0;
            panel.current.querySelector(".cerrar-cesta")?.focus({ preventScroll:true });
        }
    }, [abrirCesta, cargando, productos]);

    function reintentar() {
        setCargando(true);
        setError(false);
        setRecarga(n => n + 1);
    }

    function cambiarFiltro(actualizar, valor) {
        if (window.scrollY > 100) window.scrollTo(0, 0);
        actualizar(valor);
        setLimite(BLOQUE);
    }

    function ajustar(id, cantidad) {
        if (cantidad === 0) quitarDeLista(id);
        else if (lista.some(item => item.productoId === id)) cambiarCantidad(id, String(cantidad));
        else if (lista.length < MAX_PRODUCTOS_CESTA) {
            setLista([...lista, { productoId: id, cantidad: "1" }]);
        }
    }

    function quitarDeLista(productoId) {
        setLista(lista.filter(elemento => elemento.productoId !== productoId));
    }

    function cambiarCantidad(productoId, cantidad, protegido) {
        setLista(lista.map(elemento =>
            elemento.productoId === productoId ? { ...elemento, cantidad, protegido: protegido ?? elemento.protegido } : elemento,
        ));
    }

    // [] → la petición se lanza una sola vez, al montar la pantalla.
    // useEffect no admite una función async directamente, por eso se declara
    // una función interna async y se llama justo después.
    useEffect(() => {
        let activo = true;
        async function cargarProductos() {
            try {
                const [datos, precios] = await Promise.all([
                    obtenerProductos(),
                    obtenerPreciosActuales().catch(() => null),
                ]);
                if (!activo) return;
                setProductos(conPrecios(datos, precios ?? []));
                setErrorPrecios(precios === null);
                if (!precios) setOrden("catalogo");
                setCategoria(actual => datos.some(p => categoriaDe(p) === actual) ? actual : "");
                setError(false);
                setLista(actual => {
                    const conservada = actual.filter(item => datos.some(p => p.id === item.productoId));
                    return conservada;
                });
            } catch (excepcion) {
                console.error("No se pudo cargar el catálogo:", excepcion);
                if (activo) setError(true);
            } finally {
                if (activo) setCargando(false);
            }
        }

        cargarProductos();
        return () => { activo = false; };
    }, [revision, recarga, setLista]);

    function mostrarContenido() {
        if (cargando) {
            return (
                <div className="catalogo__aviso" role="status">
                    <span className="catalogo__spinner" aria-hidden="true" />
                    <p>Cargando productos…</p>
                </div>
            );
        }

        if (error) {
            return (
                <div className="catalogo__aviso catalogo__aviso--error" role="alert">
                    <p className="catalogo__aviso-titulo">No se pudo cargar el catálogo.</p>
                    <p className="catalogo__aviso-detalle">
                        Comprueba tu conexión.
                    </p>
                </div>
            );
        }

        if (productos.length === 0) {
            return (
                <div className="catalogo__aviso" role="status">
                    <p className="catalogo__aviso-titulo">Todavía no hay productos en el catálogo.</p>
                </div>
            );
        }

        return (
            <div className="catalogo__cuerpo">
                <div className="catalogo__seleccion">
                    {!busqueda.trim() && !categoria && <div className="portada-catalogo">
                        <strong>Planifica tu semana</strong>
                        <button onClick={planificar}>Crear menú →</button>
                    </div>}
                    <div className="familias" role="group" aria-label="Categorías">
                        {["", ...categorias].map(nombre => (
                            <button key={nombre} aria-pressed={categoria === nombre}
                                onClick={() => cambiarFiltro(setCategoria, nombre)}>
                                <span aria-hidden="true" style={nombre ? fotoCategoria(nombre) : {}}>
                                    {!nombre && <svg viewBox="0 0 24 24"><path d="M2 2h8v8H2zM14 2h8v8h-8zM2 14h8v8H2zM14 14h8v8h-8z"/></svg>}
                                </span>{nombre || "Todo"}
                            </button>
                        ))}
                    </div>
                    <div className="acciones-catalogo">
                        <h1>Productos</h1>
                        <span className="solo-lectura" role="status">{visibles.length} productos encontrados</span>
                        <button aria-expanded={filtros} onClick={() => setFiltros(!filtros)}>
                            Filtros{economicos && !errorPrecios ? " (1)" : ""}
                        </button>
                            <select className="orden" aria-label="Ordenar catálogo" value={orden}
                                onChange={e => cambiarFiltro(setOrden, e.target.value)}>
                                <option value="catalogo">Orden inicial</option>
                                <option value="nombre">Nombre A–Z</option>
                                <option value="menor" disabled={errorPrecios}>Menor precio</option>
                                <option value="mayor" disabled={errorPrecios}>Mayor precio</option>
                            </select>
                    </div>
                    {filtros && <div className="opciones-catalogo">
                        <label><input type="checkbox" checked={economicos && !errorPrecios} disabled={errorPrecios}
                            onChange={e => cambiarFiltro(setEconomicos, e.target.checked)} /> Hasta 2 €</label>
                        <button onClick={() => { limpiar(); setCategoria(""); setEconomicos(false); setLimite(BLOQUE); }}>Limpiar filtros</button>
                    </div>}
                    {errorPrecios && <p role="alert">No se han podido consultar los precios. <button onClick={reintentar}>Reintentar</button></p>}
                    {lista.length >= MAX_PRODUCTOS_CESTA && <p role="status">La cesta está llena. Quita un producto para añadir otro.</p>}
                    {visibles.length === 0 && <div className="catalogo__aviso" role="status">
                        <strong>No hay coincidencias</strong>
                        <button onClick={() => { limpiar(); setEconomicos(false); setCategoria(""); setLimite(BLOQUE); }}>Limpiar filtros</button>
                    </div>}
                    <div className="catalogo__rejilla">
                        {visibles.slice(0, limite).map(producto => (
                            <TarjetaProducto
                                key={producto.id}
                                producto={producto}
                                cantidad={lista.find(item => item.productoId === producto.id)?.cantidad}
                                onCantidad={ajustar}
                                llena={lista.length >= MAX_PRODUCTOS_CESTA}
                                errorPrecios={errorPrecios}
                            />
                        ))}
                    </div>
                    {limite < visibles.length &&
                        <button className="ver-mas" onClick={() => setLimite(n => n + BLOQUE)}>
                            Ver más · {limite} de {visibles.length}
                        </button>}
                </div>
                <dialog className="catalogo__lista" ref={panel} onClose={cerrarCesta} aria-label="Mi cesta">

                    <div id="panel-cesta">
                        <ListaCompra comparar={datos => {
                                panel.current.close();
                                comparar(datos);
                            }} abierta={abrirCesta} cerrar={() => panel.current.close()} vaciar={() => setLista([])}
                            presupuestoInicial={compra?.presupuesto}
                            revision={`${revision}-${recarga}`}
                            lista={lista}
                            productos={productos}
                            onCambiarCantidad={cambiarCantidad}
                            onQuitar={quitarDeLista}
                            onAplicarPropuesta={nueva => {
                                setLista(nueva.map(item => ({ ...item, protegido: lista.find(p => p.productoId === item.productoId)?.protegido, cantidad: String(item.cantidad) })));

                            }}
                        />
                    </div>
                </dialog>
            </div>
        );
    }

    return (
        <section className="catalogo">
            {mostrarContenido()}
            {!cargando && (error || !productos.length) &&
                <button className="ver-mas" onClick={reintentar}>Reintentar</button>}
        </section>
    );
}

export default Catalogo;
