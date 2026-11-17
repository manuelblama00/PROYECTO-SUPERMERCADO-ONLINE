import { formatearPrecio } from "../utils/formato";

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
    const masBarato = totales.length > 1 ? Math.min(...totales) : null;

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
                                <p className="resultados__detalle">
                                    Sin precio:{" "}
                                    {resultado.productosSinPrecio.map(e => nombreSinPrecio(e, productos)).join(", ")}
                                </p>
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
                    </li>
                );
            })}
        </ul>
    );
}

export default ResultadosComparacion;
