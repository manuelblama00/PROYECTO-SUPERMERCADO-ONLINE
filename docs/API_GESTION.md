# API de catálogo y gestión

Base local habitual: `http://localhost:8080`. JSON usa nombres de campos en camelCase y fechas `AAAA-MM-DD`. Las consultas públicas de comparación y geografía conservan sus contratos anteriores. Especificación aprobada en `../specs/002-catalog-management/spec.md`.

## Acceso y seguridad

| Método y ruta | Acceso | Resultado |
| --- | --- | --- |
| GET /api/gestion/sesion | Público | `{ "disponible": true, "autenticado": false, "usuario": "" }`. |
| GET /api/gestion/csrf | Público | `{ "token": "...", "headerName": "X-CSRF-TOKEN" }`; conserva la cookie de sesión. |
| POST /api/gestion/login | Público con CSRF | Formulario `application/x-www-form-urlencoded`, campos username y password. 200 con mensaje al acceder. |
| POST /api/gestion/logout | CSRF; invalida la sesión si existe | 204, invalida sesión y elimina cookie. |

Un cliente de navegador envía `credentials: include`. Antes de escribir, obtiene `/csrf` con esa misma cookie e incluye el token en la cabecera indicada. Tras el acceso hay una sesión y un token renovados. Las contraseñas y los tokens no se almacenan en localStorage ni se incluyen en URLs. Cookie HttpOnly, SameSite Lax; expiración por inactividad de 30 minutos.

La comparación pública `POST /api/comparaciones` solo lee datos y está exenta de CSRF. Las demás escrituras requieren ADMIN y CSRF. Una petición sin CSRF puede recibir 403 antes de comprobar la autenticación. Con token válido y sin sesión de administrador se recibe 401. El historial y los precios de gestión requieren autenticación incluso al consultarse.

## Productos

| Método y ruta | Acceso | Respuesta |
| --- | --- | --- |
| GET /api/productos | Público | 200, colección de productos; puede estar vacía. |
| GET /api/productos/{id} | Público | 200, producto y ETag de su versión; 404 si no existe. |
| POST /api/productos | ADMIN + CSRF | 201, producto creado con id y versión 0. |
| PUT /api/productos/{id} | ADMIN + CSRF | 200, producto actualizado y versión incrementada. |
| DELETE /api/productos/{id} | ADMIN + CSRF + If-Match | 204; solo si no tiene precios. |

Cuerpo de creación:

```json
{
  "nombre": "Producto de ejemplo",
  "marca": "Marca",
  "contenido": 100,
  "unidadMedida": "g",
  "unidadesPack": 1,
  "ean": null,
  "imagenUrl": "https://example.com/foto.png"
}
```

La edición envía los mismos campos más `version`, usando el valor recibido. La respuesta añade `id` y `version`. Nombre obligatorio, máximo 150; marca obligatoria, máximo 100; contenido positivo hasta 9.999.999,999 y tres decimales; unidad g, ml o ud; pack entero entre 1 y 2.147.483.647. EAN opcional de 8 o 13 cifras; no se verifica su dígito de control. Imagen opcional HTTP/HTTPS, sin credenciales y máximo 500 caracteres. Se recortan espacios exteriores y los opcionales vacíos se convierten en null.

La identidad única es nombre, marca, contenido, unidad y pack conforme a la comparación de MySQL. El EAN tiene otra restricción única. Si ya tiene precios, no se admite cambiar contenido, unidad o pack. Un formato diferente exige crear otro producto.

Para eliminar el producto con versión 2, enviar la cabecera `If-Match: "2"`. Se rechazan cabeceras ausentes, comodines, ETag débiles o números inválidos con 400; una versión obsoleta produce 409. Un producto con precios produce 409.

## Tiendas y observaciones de precio

| Método y ruta | Acceso | Respuesta |
| --- | --- | --- |
| GET /api/tiendas | Público | 200, colección `{id,nombre}` de las tiendas existentes. |
| GET /api/productos/{id}/precios | Público | 200, colección de `{supermercado,precio,fechaConsulta}`; 404 si falta el producto y [] si no tiene precios. |
| GET /api/gestion/productos/{id}/precios | ADMIN | 200, observaciones completas del producto. |
| POST /api/productos/{id}/precios | ADMIN + CSRF | 201, observación creada. |
| PUT /api/precios/{id} | ADMIN + CSRF | 200, observación corregida con versión incrementada. |
| DELETE /api/precios/{id} | ADMIN + CSRF + If-Match | 204, elimina la observación y conserva su auditoría. |

Cuerpo de creación:

```json
{
  "tiendaId": 1,
  "precio": 2.95,
  "fechaConsulta": "2026-11-06",
  "codigoPostal": "41010",
  "fuenteUrl": "https://example.com/producto",
  "multiploCompra": 1
}
```

La edición añade `version`. Mantiene la tienda, fecha y CP originales. Solo corrige precio, fuente y múltiplo. Otra tienda, fecha o zona requiere una observación nueva. El producto procede de la ruta de creación y no se cambia desde el cuerpo.

Respuesta completa: id, productoId, tiendaId, supermercado, precio, fechaConsulta, codigoPostal, fuenteUrl, multiploCompra y version. Precio entre 0,01 y 999.999,99 con máximo dos decimales; fecha compatible con MySQL (año 1000 o posterior), igual o anterior a hoy en Europe/Madrid; CP español de cinco cifras con provincia 01–52; fuente obligatoria HTTP/HTTPS de hasta 500 caracteres, sin credenciales; múltiplo entero entre 1 y 999. Tienda y producto deben existir. La identidad producto, tienda, fecha y CP es única.

Eliminar utiliza el mismo formato de `If-Match` que productos. La comparación posterior utiliza la observación válida anterior más reciente de la zona, si queda alguna, o indica que falta precio. Los precios de otras zonas o del futuro se excluyen conforme a COMP-001.

## Historial

`GET /api/gestion/cambios?pagina=0&tamano=25`, acceso ADMIN. Página desde 0 hasta 1.000.000; tamaño desde 1 hasta 100. Orden por identificador descendente.

```json
{
  "elementos": [],
  "pagina": 0,
  "tamano": 25,
  "hayMas": false
}
```

Cada elemento tiene id, entidad (producto o precio), entidadId, accion (CREAR, EDITAR o ELIMINAR), usuario, instante UTC y anterior/posterior. Los dos últimos son texto JSON o null según la acción. El usuario procede de la sesión, nunca del cuerpo del cliente. El historial no admite escrituras públicas ni operaciones de borrado por API.

## Errores

La forma habitual es `{ "mensaje": "Explicación" }`. La validación puede añadir `errores`, una colección de objetos campo y mensaje. No se devuelven consultas, contraseñas ni mensajes internos de MySQL.

| Estado | Significado |
| --- | --- |
| 400 | Validación, JSON o tipos incorrectos, fecha futura, versión ausente/malformada, paginación fuera de límite. |
| 401 | Falta sesión válida o credenciales incorrectas en el acceso. |
| 403 | Permiso insuficiente, CSRF ausente/inválido u origen CORS no autorizado. |
| 404 | Producto, observación o tienda inexistente según la operación. |
| 409 | Identidad duplicada, versión obsoleta, cambio de formato con precios, borrado de producto con precios o cambio de identidad de una observación. |
| 503 | MySQL temporalmente no disponible; también acceso de gestión sin credenciales de administrador configuradas. |

Los errores de conversión de rutas o parámetros pueden usar la respuesta estándar 400 de Spring. React presenta un mensaje de reserva si falta `mensaje`.

## Esquema añadido

`database/06_gestion.sql` es la referencia SQL compartida. Añade version BIGINT NOT NULL DEFAULT 0 a producto y precio_producto, la clave única de identidad y cambio_catalogo. Esta última conserva sus instantáneas sin FK hacia los registros que pueden eliminarse. `inicializacion_catalogo`, creada por el coordinador JDBC, registra la decisión inicial y las operaciones terminadas. El diagrama E/R académico completo sigue pendiente de preparación.


## Importación CSV

La gestión incluye GET /api/gestion/importaciones/csv/plantilla, POST /api/gestion/importaciones/csv/revisar y POST /api/gestion/importaciones/csv. Los tres requieren ADMIN y los dos POST requieren CSRF. Contratos multipart, campos, límites, errores y recibos se documentan en [IMPORTACION_CSV.md](IMPORTACION_CSV.md). Cada lote confirmado genera una entrada IMPORTAR en el historial además de las altas de sus registros.
