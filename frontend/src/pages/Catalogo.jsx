import { useEffect, useState } from "react";
import { obtenerProductos } from "../api/productos";
import TarjetaProducto from "../components/TarjetaProducto";
import ListaCompra from "../components/ListaCompra";
import "./Catalogo.css";

function Catalogo({ revision = 0 }) {
    const [productos, setProductos] = useState([]);
    const [cargando, setCargando] = useState(true);
    const [error, setError] = useState(false);
    // id del producto con los precios abiertos; null si no hay ninguno.
    // Vive aquí y no en cada tarjeta para que solo pueda haber una abierta.
    const [productoAbiertoId, setProductoAbiertoId] = useState(null);

    // Lista de la compra: [{ productoId: 1, cantidad: "2" }, ...].
    // La cantidad se guarda como texto para poder editarla libremente en el campo;
    // ListaCompra la valida antes de comparar. Vive aquí porque la usan las tarjetas
    // (añadir y quitar) y ListaCompra (cantidades y comparación).
    const [lista, setLista] = useState([]);
    const [aviso, setAviso] = useState("");
    const [recarga, setRecarga] = useState(0);

    function alternarPrecios(productoId) {
        if (productoAbiertoId === productoId) {
            setProductoAbiertoId(null);
        } else {
            setProductoAbiertoId(productoId);
        }
    }

    function estaEnLista(productoId) {
        return lista.some(elemento => elemento.productoId === productoId);
    }

    function alternarEnLista(productoId) {
        if (estaEnLista(productoId)) {
            quitarDeLista(productoId);
        } else {
            setLista([...lista, { productoId, cantidad: "1" }]);
        }
    }

    function quitarDeLista(productoId) {
        setLista(lista.filter(elemento => elemento.productoId !== productoId));
    }

    function cambiarCantidad(productoId, cantidad) {
        setLista(lista.map(elemento =>
            elemento.productoId === productoId ? { ...elemento, cantidad } : elemento,
        ));
    }

    // [] → la petición se lanza una sola vez, al montar la pantalla.
    // useEffect no admite una función async directamente, por eso se declara
    // una función interna async y se llama justo después.
    useEffect(() => {
        let activo = true;
        async function cargarProductos() {
            try {
                const datos = await obtenerProductos();
                if (!activo) return;
                setProductos(datos);
                setError(false);
                setProductoAbiertoId(null);
                setLista(actual => {
                    const conservada = actual.filter(item => datos.some(p => p.id === item.productoId));
                    return conservada;
                });
                if (revision > 0) setAviso("Catálogo actualizado. Los productos eliminados se retiran de la lista; vuelve a comparar los precios.");
            } catch (excepcion) {
                console.error("No se pudo cargar el catálogo:", excepcion);
                if (activo) setError(true);
            } finally {
                if (activo) setCargando(false);
            }
        }

        cargarProductos();
        return () => { activo = false; };
    }, [revision, recarga]);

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
                        Comprueba que el servidor está en marcha y vuelve a cargar la página.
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
                <div className="catalogo__rejilla">
                    {productos.map(producto => (
                        <TarjetaProducto
                            key={producto.id}
                            producto={producto}
                            abierta={producto.id === productoAbiertoId}
                            onAlternarPrecios={alternarPrecios}
                            enLista={estaEnLista(producto.id)}
                            onAlternarLista={alternarEnLista}
                        />
                    ))}
                </div>

                <aside className="catalogo__lista">
                    <ListaCompra
                        revision={`${revision}-${recarga}`}
                        lista={lista}
                        productos={productos}
                        onCambiarCantidad={cambiarCantidad}
                        onQuitar={quitarDeLista}
                        onAplicarPropuesta={nueva => {
                            setLista(nueva.map(item => ({ ...item, cantidad: String(item.cantidad) })));
                            setAviso("Propuesta aplicada a tu lista. Pulsa Comparar para actualizar los resultados.");
                        }}
                    />
                </aside>
            </div>
        );
    }

    const hayProductos = !cargando && !error && productos.length > 0;

    return (
        <section className="catalogo">
            <header className="catalogo__cabecera">
                <h1>Catálogo de productos</h1>
                {hayProductos && (
                    <p className="catalogo__total">
                        {productos.length} {productos.length === 1 ? "producto" : "productos"}
                    </p>
                )}
            </header>

            <button type="button" onClick={() => setRecarga(actual => actual + 1)}>Actualizar catálogo</button>
            {aviso && <p role="status">{aviso}</p>}
            {mostrarContenido()}
        </section>
    );
}

export default Catalogo;
