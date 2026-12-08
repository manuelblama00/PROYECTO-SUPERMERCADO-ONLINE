import ImportacionCsv from "../components/ImportacionCsv";
import { useEffect, useState } from "react";
import {
    sesionGestion, entrarGestion, salirGestion, productosGestion, tiendasGestion, preciosGestion,
    guardarProductoGestion, borrarProductoGestion, guardarPrecioGestion, borrarPrecioGestion, cambiosGestion,
} from "../api/gestion";
import { formatearPrecio, formatearFecha } from "../utils/formato";
import "./Gestion.css";

const productoVacio = () => ({ nombre: "", marca: "", contenido: "", unidadMedida: "g", unidadesPack: 1, ean: "", imagenUrl: "" });
const fechaMadrid = () => new Intl.DateTimeFormat("sv-SE", { timeZone: "Europe/Madrid" }).format(new Date());
const precioVacio = () => ({ tiendaId: "", precio: "", fechaConsulta: fechaMadrid(), codigoPostal: "41010", fuenteUrl: "", multiploCompra: 1 });

export default function Gestion({ onCambio }) {
    const [sesion, setSesion] = useState(null);
    const [usuario, setUsuario] = useState("");
    const [clave, setClave] = useState("");
    const [ocupado, setOcupado] = useState(true);
    const [error, setError] = useState("");
    const [aviso, setAviso] = useState("");
    const [productos, setProductos] = useState([]);
    const [tiendas, setTiendas] = useState([]);
    const [producto, setProducto] = useState(productoVacio);
    const [precios, setPrecios] = useState([]);
    const [precio, setPrecio] = useState(precioVacio);
    const [historial, setHistorial] = useState(null);

    function fallo(ex) {
        setError(ex.message);
        if (ex.estado === 401) {
            setSesion(actual => ({ ...actual, autenticado: false }));
            setProductos([]); setPrecios([]); setProducto(productoVacio()); setPrecio(precioVacio()); setHistorial(null);
        }
    }
    async function cargarCatalogo() {
        const [p, t] = await Promise.all([productosGestion(), tiendasGestion()]);
        setProductos(p); setTiendas(t);
    }
    useEffect(() => {
        let activo = true;
        sesionGestion().then(async datos => {
            if (!activo) return;
            setSesion(datos);
            if (datos.autenticado) await cargarCatalogo();
        }).catch(ex => { if (activo) fallo(ex); }).finally(() => { if (activo) setOcupado(false); });
        return () => { activo = false; };
    }, []);

    async function ejecutar(accion) {
        setOcupado(true); setError(""); setAviso("");
        try { await accion(); } catch (ex) { fallo(ex); } finally { setOcupado(false); }
    }
    async function acceder(e) {
        e.preventDefault();
        await ejecutar(async () => {
            try {
                const datos = await entrarGestion(usuario, clave); setSesion(datos); await cargarCatalogo();
            } finally { setClave(""); }
        });
    }
    async function seleccionar(dato) {
        await ejecutar(async () => {
            const observaciones = dato.id ? await preciosGestion(dato.id) : [];
            setProducto(dato); setPrecios(observaciones); setPrecio(precioVacio()); setHistorial(null);
        });
    }
    async function guardarProducto(e) {
        e.preventDefault();
        await ejecutar(async () => {
            const guardado = await guardarProductoGestion({ ...producto,
                contenido: Number(producto.contenido), unidadesPack: Number(producto.unidadesPack) });
            onCambio(); await cargarCatalogo(); setProducto(guardado); setAviso("Producto guardado.");
        });
    }
    async function eliminarProducto() {
        if (!window.confirm(`¿Eliminar «${producto.nombre}»? Solo se permite si no tiene precios.`)) return;
        await ejecutar(async () => {
            await borrarProductoGestion(producto); onCambio(); setProducto(productoVacio()); setPrecios([]); setPrecio(precioVacio());
            await cargarCatalogo(); setAviso("Producto eliminado. Su registro de cambios se conserva.");
        });
    }
    async function guardarPrecio(e) {
        e.preventDefault();
        await ejecutar(async () => {
            await guardarPrecioGestion(producto.id, { ...precio,
                tiendaId: Number(precio.tiendaId), precio: Number(precio.precio), multiploCompra: Number(precio.multiploCompra) });
            onCambio(); setPrecios(await preciosGestion(producto.id)); setPrecio(precioVacio()); setAviso("Observación de precio guardada.");
        });
    }
    async function eliminarPrecio(dato) {
        if (!window.confirm(`¿Eliminar el precio de ${dato.supermercado}, ${formatearFecha(dato.fechaConsulta)}, CP ${dato.codigoPostal}? El cambio quedará registrado.`)) return;
        await ejecutar(async () => {
            await borrarPrecioGestion(dato); onCambio(); setPrecio(precioVacio());
            setPrecios(await preciosGestion(producto.id)); setAviso("Observación eliminada. La comparación utilizará los precios que queden disponibles.");
        });
    }
    async function actualizar() {
        await ejecutar(async () => {
            await cargarCatalogo(); setProducto(productoVacio()); setPrecios([]); setPrecio(precioVacio()); setHistorial(null);
            onCambio(); setAviso("Datos actualizados. Selecciona de nuevo el producto para editarlo.");
        });
    }
    const campoProducto = e => setProducto({ ...producto, [e.target.name]: e.target.value });
    const campoPrecio = e => setPrecio({ ...precio, [e.target.name]: e.target.value });
    const formatoProtegido = precios.length > 0;

    return <section className="gestion" aria-labelledby="titulo-gestion">
        <h1 id="titulo-gestion">Gestión del catálogo</h1>
        {ocupado && <p role="status">Procesando…</p>}
        {error && <p className="gestion__error" role="alert">{error}</p>}
        {aviso && <p role="status" className="gestion__aviso">{aviso}</p>}
        {!sesion?.autenticado ? <>
            <p>Acceso reservado al administrador del equipo.</p>
            {sesion && !sesion.disponible
                ? <p>La gestión aún no está configurada. Define ADMIN_USER y ADMIN_PASSWORD al iniciar el backend.</p>
                : <form onSubmit={acceder} className="gestion__acceso">
                    <fieldset disabled={ocupado}>
                        <legend>Iniciar sesión</legend>
                        <label>Usuario<input autoComplete="username" maxLength={100} required value={usuario} onChange={e => setUsuario(e.target.value)} /></label>
                        <label>Contraseña<input type="password" autoComplete="current-password" required value={clave} onChange={e => setClave(e.target.value)} /></label>
                        <button>Entrar</button>
                    </fieldset>
                </form>}
        </> : <>
            <div className="gestion__acciones">
                <span>Sesión de {sesion.usuario}</span>
                <button disabled={ocupado} onClick={actualizar}>Actualizar datos</button>
                <button disabled={ocupado} onClick={() => ejecutar(async () => setHistorial(await cambiosGestion(0)))}>Ver registro de cambios</button>
                <button disabled={ocupado} onClick={() => ejecutar(async () => {
                    await salirGestion(); setSesion({ ...sesion, autenticado: false }); setProductos([]); setPrecios([]);
                    setProducto(productoVacio()); setPrecio(precioVacio()); setHistorial(null);
                })}>Cerrar sesión</button>
            </div>
            <ImportacionCsv deshabilitado={ocupado} onActividad={setOcupado} onErrorSesion={fallo} onImportado={async () => {
                onCambio();
                const actualizados = await productosGestion(); setProductos(actualizados); setHistorial(null);
                if (producto.id) {
                    const actual = actualizados.find(p => p.id === producto.id);
                    setProducto(actual ?? productoVacio()); setPrecio(precioVacio());
                    setPrecios(actual ? await preciosGestion(actual.id) : []);
                }
            }} />
            <p>Las ediciones quedan registradas. Ante un conflicto, actualiza los datos antes de volver a guardar.</p>
            <div className="gestion__columnas">
                <aside>
                    <h2>Productos</h2>
                    <button disabled={ocupado} onClick={() => seleccionar(productoVacio())}>Nuevo producto</button>
                    <ul className="gestion__productos">{productos.map(p => <li key={p.id}>
                        <button aria-pressed={p.id === producto.id} disabled={ocupado} onClick={() => seleccionar(p)}>{p.nombre} · {p.marca}</button>
                    </li>)}</ul>
                </aside>
                <div>
                    <form onSubmit={guardarProducto}>
                        <fieldset disabled={ocupado}>
                            <legend>{producto.id ? `Editar producto #${producto.id}` : "Crear producto"}</legend>
                            <div className="gestion__campos">
                                <label>Nombre<input name="nombre" maxLength={150} required value={producto.nombre} onChange={campoProducto} /></label>
                                <label>Marca<input name="marca" maxLength={100} required value={producto.marca} onChange={campoProducto} /></label>
                                <label>Contenido<input name="contenido" type="number" min="0.001" max="9999999.999" step="0.001" required disabled={formatoProtegido} value={producto.contenido} onChange={campoProducto} /></label>
                                <label>Unidad<select name="unidadMedida" disabled={formatoProtegido} value={producto.unidadMedida} onChange={campoProducto}><option value="g">Gramos</option><option value="ml">Mililitros</option><option value="ud">Unidades</option></select></label>
                                <label>Envases por pack<input name="unidadesPack" type="number" min="1" max="2147483647" step="1" required disabled={formatoProtegido} value={producto.unidadesPack} onChange={campoProducto} /></label>
                                <label>EAN (opcional)<input name="ean" inputMode="numeric" pattern="([0-9]{8}|[0-9]{13})" maxLength={13} value={producto.ean ?? ""} onChange={campoProducto} /></label>
                                <label>URL de imagen (opcional)<input name="imagenUrl" type="url" maxLength={500} value={producto.imagenUrl ?? ""} onChange={campoProducto} /></label>
                            </div>
                            {formatoProtegido && <p>Con precios registrados, el formato se conserva. Crea otro producto si cambia el envase.</p>}
                            <div className="gestion__acciones"><button>Guardar producto</button>{producto.id && <button type="button" className="gestion__borrar" disabled={formatoProtegido} aria-describedby={formatoProtegido ? "bloqueo-borrado-producto" : undefined} onClick={eliminarProducto}>Eliminar producto</button>}</div>
                        </fieldset>
                    </form>
                    {producto.id && formatoProtegido && <p id="bloqueo-borrado-producto">No se puede eliminar este producto mientras conserve observaciones de precio.</p>}
                    {producto.id && <section aria-labelledby="titulo-observaciones">
                        <h2 id="titulo-observaciones">Observaciones de precio</h2>
                        <p>Una fecha o zona diferente se registra como una observación nueva.</p>
                        <div className="gestion__tabla"><table><caption>Precios de {producto.nombre}</caption><thead><tr><th>Tienda / zona</th><th>Fecha</th><th>Precio</th><th>Múltiplo</th><th>Acciones</th></tr></thead>
                            <tbody>{precios.map(p => <tr key={p.id}><td>{p.supermercado}<br />{p.codigoPostal}</td><td>{formatearFecha(p.fechaConsulta)}</td><td>{formatearPrecio(p.precio)}</td><td>{p.multiploCompra}</td><td>
                                <button disabled={ocupado} onClick={() => setPrecio(p)}>Corregir precio</button>{" "}<button disabled={ocupado} onClick={() => eliminarPrecio(p)}>Eliminar precio</button>
                            </td></tr>)}</tbody></table></div>
                        {precios.length === 0 && <p>Todavía no hay precios para este producto.</p>}
                        <form onSubmit={guardarPrecio}>
                            <fieldset disabled={ocupado}>
                                <legend>{precio.id ? `Corregir observación #${precio.id}` : "Nueva observación"}</legend>
                                <div className="gestion__campos">
                                    <label>Tienda<select name="tiendaId" required disabled={!!precio.id} value={precio.tiendaId} onChange={campoPrecio}><option value="">Selecciona una tienda</option>{tiendas.map(t => <option key={t.id} value={t.id}>{t.nombre}</option>)}</select></label>
                                    <label>Fecha de consulta<input name="fechaConsulta" type="date" required max={fechaMadrid()} disabled={!!precio.id} value={precio.fechaConsulta} onChange={campoPrecio} /></label>
                                    <label>Código postal<input name="codigoPostal" inputMode="numeric" pattern="(0[1-9]|[1-4][0-9]|5[0-2])[0-9]{3}" maxLength={5} required disabled={!!precio.id} value={precio.codigoPostal} onChange={campoPrecio} /></label>
                                    <label>Precio (€)<input name="precio" type="number" min="0.01" max="999999.99" step="0.01" required value={precio.precio} onChange={campoPrecio} /></label>
                                    <label>Múltiplo de compra<input name="multiploCompra" type="number" min="1" max="999" step="1" required value={precio.multiploCompra} onChange={campoPrecio} /></label>
                                    <label>URL de la fuente<input name="fuenteUrl" type="url" maxLength={500} required value={precio.fuenteUrl} onChange={campoPrecio} /></label>
                                </div>
                                <div className="gestion__acciones"><button>Guardar precio</button>{precio.id && <button type="button" onClick={() => setPrecio(precioVacio())}>Cancelar corrección</button>}</div>
                            </fieldset>
                        </form>
                    </section>}
                </div>
            </div>
            {historial && <section aria-labelledby="titulo-cambios">
                <h2 id="titulo-cambios">Registro de cambios</h2>
                <p>Se conserva la información anterior y posterior, incluso al eliminar.</p>
                {historial.elementos.length === 0 && <p>Aún no hay cambios registrados.</p>}
                <ol className="gestion__historial">{historial.elementos.map(c => <li key={c.id}>
                    <details><summary>{c.accion} · {c.entidad} #{c.entidadId} · {c.usuario} · {new Date(c.instante).toLocaleString("es-ES")}</summary>
                        <p>Antes</p><pre>{c.anterior ?? "Sin registro"}</pre><p>Después</p><pre>{c.posterior ?? "Registro eliminado"}</pre>
                    </details>
                </li>)}</ol>
                <div className="gestion__acciones"><button disabled={ocupado || historial.pagina === 0} onClick={() => ejecutar(async () => setHistorial(await cambiosGestion(historial.pagina - 1)))}>Anterior</button>
                    <span>Página {historial.pagina + 1}</span><button disabled={ocupado || !historial.hayMas} onClick={() => ejecutar(async () => setHistorial(await cambiosGestion(historial.pagina + 1)))}>Siguiente</button></div>
            </section>}
        </>}
    </section>;
}
