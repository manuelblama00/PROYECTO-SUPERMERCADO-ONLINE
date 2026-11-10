import { useEffect, useState } from "react";
import { obtenerProductos } from "../api/productos";
import TarjetaProducto from "../components/TarjetaProducto";
import "./Catalogo.css";

function Catalogo() {
    const [productos, setProductos] = useState([]);
    const [cargando, setCargando] = useState(true);
    const [error, setError] = useState(false);
    // id del producto con los precios abiertos; null si no hay ninguno.
    // Vive aquí y no en cada tarjeta para que solo pueda haber una abierta.
    const [productoAbiertoId, setProductoAbiertoId] = useState(null);

    function alternarPrecios(productoId) {
        if (productoAbiertoId === productoId) {
            setProductoAbiertoId(null);
        } else {
            setProductoAbiertoId(productoId);
        }
    }

    // [] → la petición se lanza una sola vez, al montar la pantalla.
    // useEffect no admite una función async directamente, por eso se declara
    // una función interna async y se llama justo después.
    useEffect(() => {
        async function cargarProductos() {
            try {
                const datos = await obtenerProductos();
                setProductos(datos);
            } catch (excepcion) {
                console.error("No se pudo cargar el catálogo:", excepcion);
                setError(true);
            } finally {
                setCargando(false);
            }
        }

        cargarProductos();
    }, []);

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
            <div className="catalogo__rejilla">
                {productos.map(producto => (
                    <TarjetaProducto
                        key={producto.id}
                        producto={producto}
                        abierta={producto.id === productoAbiertoId}
                        onAlternarPrecios={alternarPrecios}
                    />
                ))}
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

            {mostrarContenido()}
        </section>
    );
}

export default Catalogo;
