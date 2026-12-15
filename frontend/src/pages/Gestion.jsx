import { obtenerPreciosActuales } from "../api/precios";
import { Icono, Actividad, ResumenGestion, TablaGestion, Editor } from "../components/PanelGestion";
import FotoCesta from "../components/FotoCesta";
import ImportacionCsv from "../components/ImportacionCsv";
import { useCallback, useEffect, useState } from "react";
import {
    categoriasGestion, sesionGestion, entrarGestion, salirGestion, productosGestion, tiendasGestion, preciosGestion,
    guardarProductoGestion, borrarProductoGestion, guardarPrecioGestion, borrarPrecioGestion, cambiosGestion,
} from "../api/gestion";
import { formatearPrecio, formatearFecha } from "../utils/formato";
import "./Gestion.css";

const apartados = {
    "gestion-resumen": "Resumen", "gestion-productos": "Productos",
    "gestion-precios": "Precios", "gestion-csv": "Importar CSV", "gestion-registro": "Actividad",
};

const productoVacio = () => ({ nombre: "", marca: "", contenido: "", unidadMedida: "g", unidadesPack: 1, ean: "", imagenUrl: "" });
const fechaMadrid = () => new Intl.DateTimeFormat("sv-SE", { timeZone: "Europe/Madrid" }).format(new Date());
const precioVacio = () => ({ tiendaId: "", precio: "", fechaConsulta: fechaMadrid(), fuenteUrl: "", multiploCompra: 1 });

export default function Gestion({ navegar, onCambio = () => {}, seccion = "gestion-resumen" }) {
    const esRegistro = seccion === "gestion-registro";
    const esCsv = seccion === "gestion-csv";
    const esResumen = seccion === "gestion-resumen";
    const esPrecios = seccion === "gestion-precios";
    const [editor, abrir] = useState(null);
    const [actuales, setActuales] = useState(null);
    const [categorias, setCategorias] = useState([]);
    const [sesion, setSesion] = useState(null);
    const [usuario, setUsuario] = useState("");
    const [mostrar, setMostrar] = useState(false);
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
            abrir(null); setActuales(null);
            setSesion(actual => ({ ...actual, autenticado: false }));
            setProductos([]); setPrecios([]); setProducto(productoVacio()); setPrecio(precioVacio()); setHistorial(null);
        }
    }
    const cargarCatalogo = useCallback(async () => {
        if (esCsv) return;
        if (esRegistro) {
            setHistorial(await cambiosGestion(0));
            return;
        }
        const [p, t, opciones, preciosActuales] = await Promise.all([
            productosGestion(), tiendasGestion(), categoriasGestion(), obtenerPreciosActuales().catch(() => null),
        ]);
        setActuales(preciosActuales);
        setCategorias(opciones);
        setProductos(p); setTiendas(t);
        if (esResumen) setHistorial(await cambiosGestion(0));
    }, [esCsv, esRegistro, esResumen]);
    useEffect(() => {
        let activo = true;
        sesionGestion().then(async datos => {
            if (!activo) return;
            setSesion(datos);
            if (datos.autenticado) await cargarCatalogo();
        }).catch(ex => { if (activo) fallo(ex); }).finally(() => { if (activo) setOcupado(false); });
        return () => { activo = false; };
    }, [cargarCatalogo]);

    async function ejecutar(accion) {
        setOcupado(true); setError(""); setAviso("");
        try { await accion(); } catch (ex) { fallo(ex); } finally { setOcupado(false); }
    }
    async function acceder(e) {
        e.preventDefault();
        await ejecutar(async () => {
            try {
                const datos = await entrarGestion(usuario, clave); setSesion(datos); await cargarCatalogo();
            } finally { setClave(""); setMostrar(false); }
        });
    }
    async function seleccionar(dato, tipo = esPrecios ? "precio" : "producto") {
        await ejecutar(async () => {
            const observaciones = dato.id ? await preciosGestion(dato.id) : [];
            abrir(tipo); setProducto(dato); setPrecios(observaciones); setPrecio(precioVacio()); setHistorial(null);
        });
    }
    async function guardarProducto(e) {
        e.preventDefault();
        await ejecutar(async () => {
            const guardado = await guardarProductoGestion({ ...producto,
                contenido: Number(producto.contenido), unidadesPack: Number(producto.unidadesPack) });
            onCambio(); await cargarCatalogo(); setProducto(guardado); abrir(null); setAviso("Producto guardado.");
        });
    }
    async function eliminarProducto(dato) {
        if (!window.confirm(`¿Eliminar «${dato.nombre}»? Solo se permite si no tiene precios.`)) return;
        await ejecutar(async () => {
            await borrarProductoGestion(dato); abrir(null); onCambio(); setProducto(productoVacio()); setPrecios([]); setPrecio(precioVacio());
            await cargarCatalogo(); setAviso("Producto eliminado. Su registro de cambios se conserva.");
        });
    }
    async function guardarPrecio(e) {
        e.preventDefault();
        await ejecutar(async () => {
            await guardarPrecioGestion(producto.id, { ...precio,
                tiendaId: Number(precio.tiendaId), precio: Number(precio.precio), multiploCompra: Number(precio.multiploCompra) });
            onCambio(); setPrecios(await preciosGestion(producto.id)); await cargarCatalogo(); setPrecio(precioVacio()); setAviso("Observación de precio guardada.");
        });
    }
    async function eliminarPrecio(dato) {
        if (!window.confirm(`¿Eliminar el precio de ${dato.supermercado}, ${formatearFecha(dato.fechaConsulta)}? El cambio quedará registrado.`)) return;
        await ejecutar(async () => {
            await borrarPrecioGestion(dato); onCambio(); setPrecio(precioVacio());
            setPrecios(await preciosGestion(producto.id)); await cargarCatalogo(); setAviso("Observación eliminada. La comparación utilizará los precios que queden disponibles.");
        });
    }
    async function actualizar() {
        await ejecutar(async () => {
            await cargarCatalogo();
            if (esRegistro || esResumen) return;
            setProducto(productoVacio()); setPrecios([]); setPrecio(precioVacio()); setHistorial(null);
            onCambio(); setAviso("Datos actualizados. Selecciona de nuevo el producto para editarlo.");
        });
    }
    const campoProducto = e => setProducto({ ...producto, [e.target.name]: e.target.value });
    const campoPrecio = e => setPrecio({ ...precio, [e.target.name]: e.target.value });
    const formatoProtegido = precios.length > 0;

    function cambiar(id) {
        setError(""); setAviso(""); setHistorial(null); abrir(null); navegar(id);
    }
    const mensajes = <>
        {ocupado && <p role="status">Procesando…</p>}
        {error && <p className="gestion__error" role="alert">{error}</p>}
        {aviso && <p role="status" className="gestion__aviso">{aviso}</p>}
    </>;
    if (!sesion?.autenticado) return <main className="acceso">
        <img src="/images/acceso.webp" alt="" />
        <section>
            <a href="/">← Volver a la tienda</a>
            <div>
                <strong>Supermercado</strong>
                <h1>Administración</h1>
                {sesion && !sesion.disponible ? <p>Acceso temporalmente no disponible.</p> :
                    <form onSubmit={acceder}>
                        <fieldset disabled={ocupado}>
                            <label htmlFor="usuario">Usuario</label>
                            <div className="acceso-campo"><svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="12" cy="7" r="4"/><path d="M4 21a8 8 0 0 1 16 0"/></svg>
                            <input id="usuario" autoComplete="username" maxLength={100} required value={usuario} onChange={e => setUsuario(e.target.value)} /></div>
                            <label htmlFor="clave">Contraseña</label>
                            <div className="acceso-clave acceso-campo">
                                <svg viewBox="0 0 24 24" aria-hidden="true"><rect x="4" y="10" width="16" height="12" rx="2"/><path d="M7 10V7a5 5 0 0 1 10 0v3"/></svg>
                                <input id="clave" type={mostrar ? "text" : "password"} autoComplete="current-password" required value={clave} onChange={e => setClave(e.target.value)} />
                                <button type="button" aria-label={mostrar ? "Ocultar contraseña" : "Mostrar contraseña"} onClick={() => setMostrar(!mostrar)}>
                                    <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.7" aria-hidden="true">
                                        <path d="M2 12Q12 -3 22 12Q12 27 2 12Z"/><circle cx="12" cy="12" r="3"/>
                                        {mostrar && <path d="M3 3L21 21"/>}
                                    </svg>
                                </button>
                            </div>
                            <button type="submit">Iniciar sesión →</button>
                        </fieldset>
                    </form>}
                {error && <p role="alert">{error}</p>}
            </div>
        </section>
    </main>;

    return <div className="gestion">
        <aside className="lateral-admin">
            <strong>Supermercado</strong><small>Administración</small>
            <nav aria-label="Administración">
                {Object.entries(apartados).map(([id,nombre]) =>
                    <button key={id} disabled={ocupado} aria-pressed={id === seccion} onClick={() => cambiar(id)}>
                        <Icono nombre={nombre}/>{nombre}
                    </button>)}
            </nav>
            <a href="/">← Volver a la tienda</a>
                <button disabled={ocupado} onClick={() => ejecutar(async () => {
                    await salirGestion(); setActuales(null); setUsuario(""); navegar("gestion-resumen"); setSesion({ disponible: sesion.disponible, autenticado: false }); setProductos([]); setPrecios([]);
                    setProducto(productoVacio()); setPrecio(precioVacio()); setHistorial(null);
                })}>Cerrar sesión</button>

        </aside>
        <main>
            <div className="perfil-admin"><b>{sesion.usuario?.[0]?.toUpperCase()}</b>{sesion.usuario}</div>
            <div className="titulo-panel"><h1>{apartados[seccion]}</h1>
                {!esCsv && <button aria-label="Actualizar datos" title="Actualizar datos" disabled={ocupado} onClick={actualizar}>↻</button>}
                {(esResumen || seccion === "gestion-productos") && <button className="alta-admin" disabled={ocupado} onClick={() => seleccionar(productoVacio())}>＋ Nuevo producto</button>}
            </div>
            {!editor && mensajes}
            {!esCsv && !esRegistro && !actuales && !ocupado && <p>Precios no disponibles. Pulsa ↻ para reintentar.</p>}
            {esResumen && <ResumenGestion productos={productos} tiendas={tiendas} actuales={actuales} historial={historial}
                actividad={() => cambiar("gestion-registro")} />}
            {(esPrecios || seccion === "gestion-productos") && <TablaGestion productos={productos} actuales={actuales}
                tiendas={tiendas} seleccionar={seleccionar} eliminar={eliminarProducto} ocupado={ocupado}
                seleccionado={editor && producto.id} esPrecios={esPrecios} />}
            {esCsv && <ImportacionCsv deshabilitado={ocupado} onActividad={setOcupado}
                onErrorSesion={fallo} onImportado={onCambio} />}
            {editor && <Editor ocupado={ocupado} cerrar={() => {abrir(null); setError("");}}>
                {mensajes}
                {editor === "producto" ? <>
                    <form onSubmit={guardarProducto}>
                        <fieldset disabled={ocupado}>
                            <legend>{producto.id ? `Editar producto #${producto.id}` : "Crear producto"}</legend>
                            <FotoCesta producto={producto} />
                            <div className="gestion__campos">
                                <label>Nombre<input name="nombre" maxLength={150} required value={producto.nombre} onChange={campoProducto} /></label>
                                <label>Marca<input name="marca" maxLength={100} required value={producto.marca} onChange={campoProducto} /></label>
                                <label>Categoría
                                    <select name="categoria" value={producto.categoria ?? ""} onChange={campoProducto}>
                                        <option value="">Sin categoría</option>
                                        {categorias.map(nombre => <option key={nombre}>{nombre}</option>)}
                                    </select>
                                </label>
                                <label>Contenido<input name="contenido" type="number" min="0.001" max="9999999.999" step="0.001" required disabled={formatoProtegido} value={producto.contenido} onChange={campoProducto} /></label>
                                <label>Unidad<select name="unidadMedida" disabled={formatoProtegido} value={producto.unidadMedida} onChange={campoProducto}><option value="g">Gramos</option><option value="ml">Mililitros</option><option value="ud">Unidades</option></select></label>
                                <label>Envases por pack<input name="unidadesPack" type="number" min="1" max="2147483647" step="1" required disabled={formatoProtegido} value={producto.unidadesPack} onChange={campoProducto} /></label>
                                <label>EAN (opcional)<input name="ean" inputMode="numeric" pattern="([0-9]{8}|[0-9]{13})" maxLength={13} value={producto.ean ?? ""} onChange={campoProducto} /></label>
                                <label>URL de imagen (opcional)<input name="imagenUrl" type="url" maxLength={500} value={producto.imagenUrl ?? ""} onChange={campoProducto} /></label>
                            </div>
                            {formatoProtegido && <p>Con precios registrados, el formato se conserva. Crea otro producto si cambia el envase.</p>}
                            <div className="gestion__acciones"><button>Guardar producto</button>{producto.id && <button type="button" className="gestion__borrar" disabled={formatoProtegido} aria-describedby={formatoProtegido ? "bloqueo-borrado-producto" : undefined} onClick={() => eliminarProducto(producto)}>Eliminar producto</button>}</div>
                        </fieldset>
                    </form>
                    {producto.id && formatoProtegido && <p id="bloqueo-borrado-producto">No se puede eliminar este producto mientras conserve observaciones de precio.</p>}
                </> : (
                    <section aria-labelledby="titulo-observaciones">
                        <h2 id="titulo-observaciones">{producto.nombre}</h2>
                        <p>Cada precio se aplica a toda la cadena. Para otra fecha, crea una observación.</p>
                        <div className="gestion__tabla"><table><caption>Precios de {producto.nombre}</caption><thead><tr><th>Cadena</th><th>Fecha</th><th>Precio</th><th>Múltiplo</th><th>Acciones</th></tr></thead>
                            <tbody>{precios.map(p => <tr key={p.id}><td data-label="Cadena">{p.supermercado}</td><td data-label="Fecha">{formatearFecha(p.fechaConsulta)}</td><td data-label="Precio">{formatearPrecio(p.precio)}</td><td data-label="Múltiplo">{p.multiploCompra}</td><td>
                                <button disabled={ocupado} onClick={() => setPrecio(p)}>Corregir precio</button>{" "}<button className="gestion__borrar" disabled={ocupado} onClick={() => eliminarPrecio(p)}>Eliminar precio</button>
                            </td></tr>)}</tbody></table></div>
                        {precios.length === 0 && <p>Todavía no hay precios para este producto.</p>}
                        <form onSubmit={guardarPrecio}>
                            <fieldset disabled={ocupado}>
                                <legend>{precio.id ? `Corregir observación #${precio.id}` : "Nueva observación"}</legend>
                                <div className="gestion__campos">
                                    <label>Tienda<select name="tiendaId" required disabled={!!precio.id} value={precio.tiendaId} onChange={campoPrecio}><option value="">Selecciona una tienda</option>{tiendas.map(t => <option key={t.id} value={t.id}>{t.nombre}</option>)}</select></label>
                                    <label>Fecha de consulta<input name="fechaConsulta" type="date" required max={fechaMadrid()} disabled={!!precio.id} value={precio.fechaConsulta} onChange={campoPrecio} /></label>
                                    <label>Precio (€)<input name="precio" type="number" min="0.01" max="999999.99" step="0.01" required value={precio.precio} onChange={campoPrecio} /></label>
                                    <label>Múltiplo de compra<input name="multiploCompra" type="number" min="1" max="999" step="1" required value={precio.multiploCompra} onChange={campoPrecio} /></label>
                                    <label>URL de la fuente<input name="fuenteUrl" type="url" maxLength={500} required value={precio.fuenteUrl} onChange={campoPrecio} /></label>
                                </div>
                                <div className="gestion__acciones"><button>Guardar precio</button>{precio.id && <button type="button" onClick={() => setPrecio(precioVacio())}>Cancelar corrección</button>}</div>
                            </fieldset>
                        </form>
                    </section>
                )}
            </Editor>}
            {esRegistro && historial && <section className="panel-admin" aria-label="Actividad reciente">
                <Actividad cambios={historial.elementos} />
                <div className="gestion__acciones"><button disabled={ocupado || historial.pagina === 0} onClick={() => ejecutar(async () => setHistorial(await cambiosGestion(historial.pagina - 1)))}>Anterior</button>
                    <span>Página {historial.pagina + 1}</span><button disabled={ocupado || !historial.hayMas} onClick={() => ejecutar(async () => setHistorial(await cambiosGestion(historial.pagina + 1)))}>Siguiente</button></div>
            </section>}
        </main>
    </div>;
}
