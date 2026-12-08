# Comparación real de cestas

Identificador: COMP-001.
Fecha: 8 de diciembre de 2026.
Estado: especificación y plan aprobados por Manuel el 8 de diciembre de 2026 con «apruebo». Implementación y verificación automatizada superadas. Manuel confirmó las cestas de referencia en React con «coincide». Revisión independiente pendiente. Ver validation.md.
Requisitos relacionados: FUN-02, FUN-03, WEB-02, API-01, API-03, AD-03 y SEC-01 de ../../docs/REQUIREMENTS.md.

## 1. Objetivo

Una persona prepara una cesta en React, introduce un presupuesto y solicita la comparación. Spring Boot calcula su importe en cada supermercado con las observaciones guardadas en MySQL. La respuesta identifica precios ausentes y cantidades que la tienda vende en otros múltiplos. El recorrido sustituye la respuesta de ejemplo actualmente activa.

## 2. Alcance y dependencias

Reutilizar Java 21, Spring Boot, JDBC, MySQL, Validation y los componentes React existentes. La entrega es una consulta de cálculo. La cesta continúa en memoria de React y se pierde al recargar la página. Guardar cestas en cuentas de usuario se evaluará en una entrega posterior.

La comparación usa los datos almacenados y conserva sus fechas y fuentes. La búsqueda geográfica mantiene su aplazamiento. La solicitud carece de llamadas a servicios externos o IA. La lista de supermercados procede de la tabla tienda e incluye El Corte Inglés.

La especificación propone ampliar las observaciones de precio con un múltiplo de compra. Este cambio de estructura y datos queda incluido en el alcance que debe aprobarse antes de implementar. La entrega conserva el catálogo y las condiciones documentadas de los productos existentes; las equivalencias de envase conocidas se presentarán como limitaciones del catálogo.

## 3. Entrada propuesta

POST /api/comparaciones, Content-Type application/json.

```json
{
  "presupuesto": 12.00,
  "codigoPostal": "41010",
  "productos": [
    {"productoId": 1, "cantidad": 1},
    {"productoId": 2, "cantidad": 2}
  ]
}
```

Los identificadores anteriores ilustran el contrato. Las pruebas recuperarán las identidades de sus propios datos de prueba.

| Campo | Regla propuesta |
| --- | --- |
| presupuesto | Obligatorio, positivo, entre 0,01 y 9.999.999,99 euros; como máximo dos decimales. |
| codigoPostal | Obligatorio, texto de cinco cifras, provincia española entre 01 y 52. La comparación consulta ese código exacto. |
| productos | Lista obligatoria de 1 a 100 productos distintos, sin elementos nulos. |
| productoId | Identificador entero positivo y existente. |
| cantidad | Entero entre 1 y 999, sin decimales ni conversión silenciosa de fracciones a enteros. |

Los límites de 100 productos y 999 unidades son propuestas de control de tamaño y esfuerzo, pendientes de aprobación. Cantidad 1 significa una unidad de venta del catálogo. Para un producto definido como pack de seis envases, cantidad 1 compra un pack entero.

Un producto repetido en la solicitud se rechaza con 400 para evitar interpretaciones distintas entre las capas. El backend calcula importes usando los precios de MySQL y trata como datos no autoritativos cualquier total añadido por el cliente.

## 4. Selección de precios y cálculo

| ID | Comportamiento propuesto |
| --- | --- |
| COMP-01 | Cuando la petición sea válida, comparar la misma selección y cantidades para todos los supermercados registrados. Una tabla tienda vacía produce 200 con una lista vacía y un aviso de interfaz. |
| COMP-02 | Para cada producto y supermercado, seleccionar la observación más reciente de ese código postal cuya fecha sea igual o anterior a la fecha de ejecución en Europe/Madrid. Usar una única fecha de referencia durante toda la petición. |
| COMP-03 | Mantener separadas las zonas y las fechas. Una observación antigua puede usarse con su fecha visible; su antigüedad carece de una caducidad aprobada en esta entrega. Las observaciones futuras quedan excluidas. |
| COMP-04 | Calcular subtotal = precio unitario de venta por cantidad y total = suma de subtotales mediante BigDecimal. Con precios de dos decimales y cantidades enteras se obtiene un importe exacto de dos decimales. Cualquier conversión adicional deberá conservar esa precisión. |
| COMP-05 | total mayor que presupuesto implica superaPresupuesto=true. La igualdad implica false. El frontend muestra la condición y el exceso a partir de los datos de la respuesta. |
| COMP-06 | Cuando falte un precio seleccionado, devolver total=null y superaPresupuesto=null para esa tienda, con los identificadores de productosSinPrecio. Las demás tiendas siguen comparándose. |
| COMP-07 | Respetar el múltiplo de compra de cada observación. Una cantidad incompatible deja la cesta de esa tienda sin total y añade una incidencia explicativa. Mantener la cantidad solicitada. |
| COMP-08 | Identificar las cestas completas más baratas por su total, incluyendo empates, y conservar separadas las incompletas. Ordenar completas por total y nombre, e incompletas por nombre, para obtener resultados deterministas. |
| COMP-09 | Devolver por cada observación usada productoId, precioUnitario, cantidad, subtotal, fechaConsulta, fuenteUrl y multiploCompra, para contrastar el cálculo y presentar su procedencia. |
| COMP-10 | La operación mantiene una vista consistente de productos, tiendas y observaciones durante el cálculo. Acceso con PreparedStatement y cierre de recursos; evitar consultas por cada combinación de producto y tienda. |
| COMP-11 | Una petición con un producto inexistente devuelve 404 y un mensaje comprensible que identifica las referencias inválidas. Validar todas las referencias antes de calcular y devolver una respuesta completa. |
| COMP-12 | React envía la cesta real, conserva carga y errores, presenta la ausencia de resultados y avisa cuando se cambia la cesta después de comparar. Las pruebas deben detectar el uso accidental de una respuesta fija. |

## 5. Condiciones de venta y ejemplo verificado de catálogo

La documentación de datos indica que Font Vella de El Corte Inglés se vende en múltiplos de seis botellas aunque se haya guardado el precio por botella. La propuesta conserva ese dato mediante multiplo_compra=6 en esa observación del catálogo inicial. Para observaciones existentes sin otra condición conocida, el valor de compatibilidad es 1, con ese supuesto documentado.

Cada nueva condición deberá quedar asociada a la observación correspondiente. Evitar reglas de cálculo que dependan de nombres de marcas o supermercados escritos en Java. La actualización del dato inicial identificará producto, formato, tienda, fecha y código postal.

Con el catálogo guardado, 1 Nocilla, 2 Saimaza y 1 Font Vella con presupuesto de 12 euros dan Mercadona 11,62 y DIA 13,10. En El Corte Inglés, esa cantidad de Font Vella provoca una incidencia de venta por múltiplos de seis. Una cifra anterior de 17,16 euros representa la suma aritmética por botella y carece de compatibilidad con esa condición de venta para esta cesta.

Para 1 Nocilla, 2 Saimaza y 6 Font Vella, los totales esperados son Mercadona 15,47, DIA 16,75 y El Corte Inglés 21,01 euros, según las observaciones guardadas. Se comprobarán estos valores con datos de prueba independientes y MySQL. Son referencias históricas del catálogo de noviembre.

## 6. Respuesta propuesta

Se conserva la lista que espera el frontend y se añaden incidencias y observaciones. Ejemplo de una cesta con una Nocilla en Mercadona:

```json
[
  {
    "supermercado": "Mercadona",
    "total": 2.95,
    "superaPresupuesto": false,
    "productosSinPrecio": [],
    "incidencias": [],
    "observaciones": [
      {
        "productoId": 1,
        "precioUnitario": 2.95,
        "cantidad": 1,
        "subtotal": 2.95,
        "fechaConsulta": "2026-11-06",
        "fuenteUrl": "https://tienda.mercadona.es/product/16264/crema-cacao-con-avellanas-nocilla-original-bote",
        "multiploCompra": 1
      }
    ]
  }
]
```

La respuesta real incluye los demás supermercados registrados. Para un múltiplo incompatible, incidencias contendrá productoId, codigo="MULTIPLO_COMPRA" y un mensaje como "Este producto se vende en múltiplos de 6 unidades". Un fallo de cantidad y un precio ausente conservan categorías diferentes en la respuesta y en los textos visibles.

| Estado HTTP | Situación y respuesta |
| --- | --- |
| 200 | Petición válida, incluso con cestas incompletas o sin supermercados. |
| 400 | JSON o datos inválidos, cantidades fraccionarias, productos repetidos o límites excedidos. Mensaje y campos cuando corresponda. |
| 404 | Alguna referencia de producto es inexistente. |
| 503 | Fallo de acceso a MySQL, con mensaje sin detalles internos ni credenciales. |

## 7. Seguridad y consistencia

La comparación consulta datos y realiza cálculos con entradas limitadas. Mantener las credenciales en configuración local y el control de CORS existente. Comprobar la entrada en backend aunque React ya la valide. Evitar registrar solicitudes completas o secretos.

Añadir el campo de múltiplo con valor por defecto 1 y restricción positiva. Verificar actualización desde la base existente y ejecución repetida de los scripts con datos sintéticos. Conservar precios, imágenes, formatos y cambios de usuario ajenos a la migración. Los scripts actuales de carga conservan su incidencia de sobrescritura, registrada en el marco; resolverla se coordinará con la entrega de gestión de datos.

## 8. Plan propuesto de implementación

| Paso | Archivos o área prevista | Comprobación |
| --- | --- | --- |
| 1 | DTO de petición y respuesta de comparación; contrato de errores. | Casos válidos y datos inválidos, incluyendo números fraccionarios. |
| 2 | Script SQL de condición de compra y registro en application.properties. | Actualización desde datos anteriores, restricciones, repetición e integridad de registros. |
| 3 | ComparacionDao y ComparacionService con reglas y precisión monetaria. | Selección de precios, cantidades, fechas, zonas y fallos, con vista consistente de datos. |
| 4 | ComparacionController en POST /api/comparaciones y ampliación del manejador de errores según necesidad. | Estados 200, 400, 404 y 503. |
| 5 | api/comparaciones.js, ListaCompra y ResultadosComparacion con sus estilos si se necesitan. | Petición real, validación de límites, datos incompletos, condiciones y procedencia visibles. |
| 6 | Pruebas y documentación de la entrega; actualización de requisitos y memoria. | Informe de resultados identificando simulaciones, integración real y pendientes. |

Reutilizar las dependencias actuales. Cualquier necesidad nueva se comunicará antes de incorporarla. Los nombres concretos podrán ajustarse al implementar conservando las responsabilidades y los contratos aprobados.

## 9. Criterios de aceptación

| ID | Escenario y resultado esperado |
| --- | --- |
| AC-01 | La cesta de Nocilla, Saimaza y una Font Vella produce 11,62 en Mercadona, 13,10 en DIA e incidencia de múltiplo en El Corte Inglés. |
| AC-02 | La variante con seis Font Vella produce 15,47, 16,75 y 21,01 según los datos de referencia. |
| AC-03 | Cambiar cantidad, selección o presupuesto altera los resultados o su clasificación conforme al cálculo esperado; comprobar la petición en Red. |
| AC-04 | Presupuesto igual al total produce superaPresupuesto=false; un céntimo menos produce true. |
| AC-05 | Un precio ausente deja total y comparación de presupuesto sin valor para esa tienda e identifica el producto. Las otras tiendas se calculan. |
| AC-06 | Observaciones de otra zona y fechas futuras quedan excluidas. Entre varias fechas elegibles se selecciona la más reciente. |
| AC-07 | Una cantidad incompatible con el múltiplo de una tienda deja total=null y explica la condición. La cantidad solicitada permanece visible. |
| AC-08 | Lista vacía, repetidos, elementos nulos, cantidad 0, negativa, fraccionaria o fuera de límite y presupuesto inválido producen 400. |
| AC-09 | Identificadores inexistentes producen 404 y todas las referencias se validan antes del cálculo. |
| AC-10 | Error de MySQL produce 503 y un mensaje comprensible. La UI sale del estado de carga y permite volver a intentar. |
| AC-11 | Ausencia de tiendas y ausencia de precios se comunican mediante sus estados específicos sin resultados inventados. |
| AC-12 | Los empates completos se reconocen y las cestas incompletas conservan su condición. |
| AC-13 | El nuevo SQL funciona sobre una base de prueba existente y repetido sin duplicar registros ni modificar precios ajenos. |
| AC-14 | Modificar la cesta tras comparar muestra que el resultado pertenece a la solicitud anterior. |
| AC-15 | Compilación backend, pruebas seleccionadas, lint/build frontend y recorrido React con MySQL se registran con sus resultados y límites. |

El estado actualizado de estos criterios se mantiene en validation.md. Preparar expectativas independientes del código que las calcula y usar datos sintéticos en las pruebas que cambien registros. Manuel ejecutará los servicios manualmente cuando la prueba integrada lo requiera.

## 10. Decisiones propuestas para aprobar

- Comparación con datos históricos de MySQL, por código postal y observación más reciente hasta hoy, con fecha y fuente visibles.
- Cantidad referida a la unidad de venta del catálogo y respeto de múltiplos, incluyendo la condición conocida de Font Vella en El Corte Inglés.
- Límite de 100 productos distintos, 999 unidades por producto y presupuesto entre 0,01 y 9.999.999,99 euros.
- Cestas sin total cuando falte un precio o exista una cantidad incompatible, con explicación por causa.
- Cesta mantenida en memoria de React; ampliación de MySQL para condiciones de venta y respuesta compatible con nuevos campos.

La aprobación de esta especificación autoriza implementar el plan dentro de este alcance. Las acciones sobre GitHub, commits y despliegues conservarán su autorización separada.
