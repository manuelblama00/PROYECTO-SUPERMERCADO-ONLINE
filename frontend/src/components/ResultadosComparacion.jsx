import { formatearFecha, formatearPrecio } from "../utils/formato";

// La API puede indicar los productos sin precio por su nombre o por su id.
// Si llega un id, se busca su nombre en el catálogo.
function nombreSinPrecio(elemento, productos) {
    if (typeof elemento === "number") {
        const producto = productos.find(p => p.id === elemento);
        return producto ? producto.nombre : `Producto ${elemento}`;
    }
    if (typeof elemento === "object" && elemento !== null) {
        return elemento.nombre ?? `Producto ${elemento.productoId ?? elemento.id}`;
    }
    return elemento;
}

function ResultadosComparacion({ resultados, presupuesto, productos }) {
    // El más barato solo se marca entre las cestas completas (total distinto de null).
    const totales = resultados.filter(r => r.total !== null).map(r => r.total);
    const masBarato = totales.length > 0 ? Math.min(...totales) : null;

    if (resultados.length === 0) {
        return <p role="status">Todavía no hay supermercados registrados para comparar.</p>;
    }

    return (
        <ul className="resultados">
            {resultados.map(resultado => {
                const incompleta = resultado.total === null;
                // Ojo: sin el "!incompleta", con masBarato null una cesta incompleta
                // también cumpliría null === null y saldría marcada como la más barata.
                const esMasBarato = !incompleta && resultado.total === masBarato;
                // Se redondea a céntimos para evitar restos como 1.0999999 al restar decimales.
                const exceso = incompleta ? 0 : Math.round((resultado.total - presupuesto) * 100) / 100;

                return (
                    <li
                        key={resultado.supermercado}
                        className={`resultados__tienda${esMasBarato ? " resultados__tienda--mejor" : ""}`}
                    >
                        <div className="resultados__cabecera">
                            <span className="resultados__nombre">{resultado.supermercado}</span>
                            {esMasBarato && (
                                <span className="resultados__etiqueta">Más barato</span>
                            )}
                        </div>

                        {incompleta ? (
                            <>
                                <p className="resultados__total resultados__total--incompleta">Cesta incompleta</p>
                                {resultado.productosSinPrecio.length > 0 && (
                                    <p className="resultados__detalle">
                                        Sin precio en este código postal:{" "}
                                        {resultado.productosSinPrecio.map(e => nombreSinPrecio(e, productos)).join(", ")}
                                    </p>
                                )}
                                {resultado.incidencias.map(incidencia => (
                                    <p key={`${incidencia.productoId}-${incidencia.codigo}`} className="resultados__detalle">
                                        {nombreSinPrecio(incidencia.productoId, productos)}: {incidencia.mensaje}
                                    </p>
                                ))}
                            </>
                        ) : (
                            <>
                                <p className="resultados__total">{formatearPrecio(resultado.total)}</p>
                                <p
                                    className={`resultados__presupuesto${resultado.superaPresupuesto ? " resultados__presupuesto--supera" : ""}`}
                                >
                                    {resultado.superaPresupuesto
                                        ? `Supera el presupuesto en ${formatearPrecio(exceso)}`
                                        : "Dentro del presupuesto"}
                                </p>
                            </>
                        )}
                        {resultado.observaciones.length > 0 && (
                            <details className="resultados__fuentes">
                                <summary>Ver precios y fuentes</summary>
                                <p>Precios de referencia con su fecha de consulta. Los formatos corresponden al catálogo.</p>
                                <ul>
                                    {resultado.observaciones.map(observacion => (
                                        <li key={observacion.productoId}>
                                            <strong>{nombreSinPrecio(observacion.productoId, productos)}</strong>
                                            <span>
                                                {observacion.cantidad} × {formatearPrecio(observacion.precioUnitario)}
                                                {" = "}{formatearPrecio(observacion.subtotal)}
                                                {" · "}{formatearFecha(observacion.fechaConsulta)}
                                            </span>
                                            {/^https?:\/\//i.test(observacion.fuenteUrl) && (
                                                <a href={observacion.fuenteUrl} target="_blank" rel="noreferrer">
                                                    Consultar fuente de {nombreSinPrecio(observacion.productoId, productos)}
                                                </a>
                                            )}
                                        </li>
                                    ))}
                                </ul>
                            </details>
                        )}
                    </li>
                );
            })}
        </ul>
    );
}

export default ResultadosComparacion;
