# Arquitectura y API

React presenta el catálogo y mantiene la cesta. Los módulos de `frontend/src/api` envían peticiones HTTP a Spring. Los controladores validan la entrada mediante DTO y delegan las reglas de negocio al servicio. Los DAO encapsulan JDBC y las consultas parametrizadas. ApiExceptionHandler convierte los errores en respuestas HTTP.

En la compra, `ListaCompra.jsx` llama a `compararCesta` y `Comparador.jsx` presenta el resultado. ComparacionController entrega la petición a ComparacionService, que consulta los precios a través de ComparacionDao. El servidor aplica cantidades, múltiplos y presupuesto. React indica qué cadenas pueden completar la compra. ResultadosComparacion también presenta el resultado de una propuesta de ahorro.

## Operaciones de compra

Base habitual `http://localhost:8080`. JSON con campos camelCase y fechas AAAA-MM-DD. Las siguientes operaciones se pueden usar sin cuenta. Los POST requieren cookie y CSRF salvo el de comparación.

| Método y ruta | Entrada y resultado |
|---|---|
| GET /api/estado/bd | Comprueba la conexión a MySQL. |
| GET /api/productos/precios-actuales | Ofertas vigentes agrupables por producto y cadena. |
| POST /api/comparaciones | Presupuesto positivo y hasta 100 líneas de producto y cantidad. Devuelve los resultados por cadena. |
| GET /api/supermercados/cercanos | codigoPostal y radio. Devuelve el punto de búsqueda y tiendas. |
| POST /api/supermercados/ubicacion | latitud, longitud y radio. Busca a partir de las coordenadas autorizadas. |
| POST /api/asistente/ahorro | cesta, imprescindibles y consentimiento. Devuelve una propuesta que debe confirmar el usuario. |
| POST /api/asistente/menu | personas (1 a 6), presupuesto, cadena, usarIa, consentimiento, semanaLocal (0 a 5) y electrodomesticos. Devuelve el menú y sus ingredientes. |

Ejemplo de comparación con identificador ilustrativo. Consultar primero los identificadores reales en el catálogo.

```json
{"presupuesto":12,"productos":[{"productoId":1,"cantidad":2}]}
```

## Presupuesto del menú

`POST /api/asistente/menu` es público y exige el token CSRF de la sesión anónima. Enviar también `consentimiento` y `semanaLocal` aunque sus valores sean false y 0.

```json
{"personas":2,"presupuesto":25,"cadena":"Comparar las tres","usarIa":false,"consentimiento":false,"semanaLocal":0,"electrodomesticos":["Placa","Horno","Frigorífico","Microondas","Freidora de aire","Batidora","Robot de cocina"]}
```

1. `MenuService.generar` conserva las recetas con formatos disponibles y equipo compatible. Necesita siete platos distintos. La propuesta inicial es clásica o de OpenRouter con consentimiento. Solo se envían nombres y claves de recetas.
2. `AjusteMenu.elegir` obtiene una única instantánea de precios. Agrupa ingredientes por semana y comensales antes de redondear a envases. Si la compra completa cabe en el presupuesto, incluso por igualdad, conserva la propuesta.
3. Si no cabe o faltan precios, prueba a sustituir un día. Después conserva parte de la semana o prueba cada receta como inicio y completa por el menor coste adicional de envases en una misma cadena. `ComparacionService` vuelve a comprobar precios y múltiplos. El total se refiere a una cadena que vende la cesta completa.
4. `ajustado` indica si cambió la propuesta. `conIa` identifica su origen. Si no encuentra una semana dentro del límite, devuelve la alternativa completa más barata que examinó con `dentroPresupuesto=false`. La búsqueda es acotada y no garantiza el óptimo global. Si no hay siete platos compatibles o ninguna cesta completa, responde 409. La cesta del cliente solo cambia cuando lo confirma.

## IA y servicios externos

AsistenteIaClient usa `openrouter/free`. El modelo concreto y su disponibilidad pueden variar. El servidor valida la respuesta y comprueba los precios con datos propios. El asistente de ahorro requiere consentimiento y protege los imprescindibles. Una respuesta incompleta deja intacta la lista. El planificador también permite generar una semana clásica con el recetario local. Los límites de uso pueden impedir una consulta. Las claves privadas se configuran solo en Spring.

GeolocalizacionClient busca establecimientos. MapaTiendas carga Google Maps en el navegador cuando está configurado. El mapa y la comparación de importes funcionan de forma independiente. Consultar la [configuración de servicios](../README.md).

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
  "fuenteUrl": "https://example.com/producto",
  "multiploCompra": 1
}
```

La edición añade `version`. Mantiene la tienda y fecha originales. Solo corrige precio, fuente y múltiplo. Otra tienda o fecha requiere una observación nueva. El producto procede de la ruta de creación y no se cambia desde el cuerpo.

Respuesta completa: id, productoId, tiendaId, supermercado, precio, fechaConsulta, codigoPostal, fuenteUrl, multiploCompra y version. Precio entre 0,01 y 999.999,99 con máximo dos decimales; fecha compatible con MySQL (año 1000 o posterior), igual o anterior a hoy en Europe/Madrid; fuente obligatoria HTTP/HTTPS de hasta 500 caracteres, sin credenciales; múltiplo entero entre 1 y 999. Tienda y producto deben existir. La identidad producto, tienda y fecha es única.

Eliminar utiliza el mismo formato de `If-Match` que productos. La comparación posterior utiliza la observación válida anterior más reciente de la cadena, si queda alguna, o indica que falta precio. Se excluyen las fechas futuras. El código postal no filtra precios.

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


## Categorías


`GET /api/productos/categorias` devuelve públicamente la lista de nombres válidos. El listado y el detalle de productos incluyen `categoria`. En el alta y edición protegidas se acepta un nombre exacto de la lista. Una cadena vacía retira la clasificación. Omitir el campo o enviar null conserva el valor anterior en una edición. Una categoría desconocida devuelve 400. La edición mantiene los controles de versión, sesión, CSRF y auditoría.

## Importación CSV


Todas las rutas requieren ADMIN. Las peticiones POST también requieren CSRF y la cookie de sesión. El frontend envía FormData sin establecer Content-Type manualmente: el navegador añade el boundary de multipart.

| Método y ruta | Entrada | Salida |
| --- | --- | --- |
| GET /api/gestion/importaciones/csv/plantilla | Sesión. | 200 con CSV UTF-8, BOM y descarga de nombre fijo. |
| POST /api/gestion/importaciones/csv/revisar | Un único archivo en el campo archivo. | 200, revisión sin escrituras. |
| POST /api/gestion/importaciones/csv | archivo y una única sha256 de su revisión. | 201 con recibo nuevo; 200 con recibo anterior si el archivo ya se importó. |

Revisión: valido, sha256, filas, productosNuevos, preciosNuevos, filasSinCambios, yaImportado, avisos, errores y erroresTruncados. Cada detalle tiene registro, campo y mensaje. Si yaImportado es true, los contadores corresponden a la importación histórica.

Recibo: id, sha256, versionFormato, usuario, instante UTC, filas, productosCreados, preciosCreados, filasSinCambios y repetido.

Errores: 400 para archivo vacío, ilegible, mal codificado, cabeceras, campos o huella incorrectos; 401/403 para sesión, rol o CSRF; 409 para conflictos o importación ocupada; 413 para exceso de tamaño; 415 para una petición incompatible con multipart; 503 para indisponibilidad de MySQL. Una revisión de filas con errores devuelve 200 con valido false, sin habilitar Confirmar en React.

Un error al importar revierte el lote. Un corte de red puede impedir saber si el servidor llegó a confirmar: se debe revisar y reenviar el mismo archivo para recuperar su recibo de forma segura. No hay reintentos automáticos de escrituras.


La interfaz acepta un CSV UTF-8 de hasta 1 MiB y 1.000 filas de datos. Obtener la plantilla vigente desde Administración → Importar CSV. ArchivoCsvDao interpreta el archivo, ImportacionCsvService coordina validación y confirmación e ImportacionCsvDao persiste el lote y registra la huella. Los lotes anteriores con codigo_postal se conservan por compatibilidad. Ver [orden de carga](DATOS.md).
