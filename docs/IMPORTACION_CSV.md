# Importar productos y precios desde CSV

CSV-001, aprobada por Manuel con «apruebo» el 8 de diciembre de 2026. La especificación está en `../specs/003-csv-import/spec.md` y la evidencia en `../specs/003-csv-import/validation.md`.

## Para qué sirve y qué requisito cubre

Permite incorporar una recopilación de precios preparada en Excel u otra hoja de cálculo desde la propia web. El recorrido incluye subida, validación, lectura mediante un DAO de archivos y persistencia JDBC en MySQL. Cubre AD-06 y AD-07 del seguimiento académico. El formato CSV es la solución elegida por el equipo para esos requisitos.

Se añaden productos nuevos y observaciones nuevas. Los datos ya corregidos se conservan. Una corrección de un precio que ya existe se realiza en Gestión, con versión e historial. Otra fecha de consulta se representa con una observación nueva.

## Preparación y primera prueba

1. Recargar Maven en IntelliJ para disponer de Apache Commons CSV y reiniciar BackendApplication. Conservar DB_USER, DB_PASSWORD, ADMIN_USER y ADMIN_PASSWORD. No se necesitan nuevas claves ni servicios de pago.
2. Mantener React en ejecución y abrir Gestión con la cuenta de administrador.
3. Buscar Importar productos y precios. Descargar la plantilla y completar sus columnas, guardando el resultado como CSV UTF-8. Para una prueba guiada puede usarse `../specs/003-csv-import/ejemplo_sintetico.csv`.
4. El ejemplo contiene un producto llamado «Producto de prueba CSV», marca «Datos sintéticos», y dos observaciones: Mercadona 1,25 y DIA 1,35. Las fuentes example.com y esos importes son sintéticos; no representan una consulta real a supermercados.
5. Elegir ese archivo y pulsar Revisar archivo. Si todavía no se ha importado ni existe ese producto, se esperan 1 producto nuevo y 2 precios nuevos. Aún no se escribe ningún dato.
6. Pulsar Confirmar importación. Se muestra un recibo, se actualiza el catálogo y queda registrado el lote y sus altas. Con el producto de ejemplo, cantidad 2 y CP 41010, la comparación da 2,50 en Mercadona y 2,70 en DIA; El Corte Inglés queda sin precio para él.
7. Seleccionar y revisar el mismo archivo otra vez. Debe indicar que ya fue importado. Consultar recibo anterior devuelve el mismo recibo sin duplicar registros ni restaurar valores que se hayan corregido o eliminado después.
8. Para comprobar un error, preparar una copia con otro nombre y un precio negativo. Revisar debe señalar el error y no habilitar la confirmación. No se guarda ninguna fila.
9. Ver registro de cambios permite consultar las altas y la entrada IMPORTAR. Las filas que ya eran idénticas no generan ediciones falsas.

El ejemplo puede retirarse desde Gestión eliminando primero sus dos observaciones y después solo ese producto sintético. Se conservan el historial y el recibo de aquella importación. Volver a enviar exactamente el mismo archivo no restaura el ejemplo retirado.

Manuel confirmó revisión, carga y detección de repetición en React con «Sí, funciona y detecta el repetido». Las comprobaciones automatizadas no se presentan como una prueba interactiva de su navegador.

## Formato

Archivo .csv UTF-8, hasta 1.048.576 bytes (1 MiB) y 1.000 filas de datos. Se admite BOM inicial y finales de línea de Mac/Linux o Windows. La petición multipart está limitada a 2 MiB. El lector comprueba además el tamaño real de los bytes, incluso si el cliente declara otro tamaño.

La plantilla usa punto y coma. También se admite coma cuando la cabecera se interpreta correctamente. Las comillas dobles protegen campos con separadores, comillas o saltos de línea. Deben estar las 13 cabeceras, sin duplicados ni columnas extra; su orden puede variar:

```text
nombre;marca;contenido;unidad_medida;unidades_pack;ean;imagen_url;supermercado;precio;fecha_consulta;codigo_postal;fuente_url;multiplo_compra
```

EAN e imagen pueden quedar vacíos. Los importes y contenido admiten coma o punto decimal, sin moneda, separadores de miles ni notación científica. Con coma como separador, los valores que contengan coma deben ir entre comillas. Código postal y EAN son texto: hay que conservar sus ceros iniciales en Excel.

Los límites de nombre, marca, formato, EAN, precio, fecha, CP, fuente y múltiplo son los mismos que en Gestión. Las fechas usan AAAA-MM-DD, desde el año 1000 hasta hoy en Europe/Madrid. La tienda se identifica por su nombre y debe existir en la base. Las filas completamente vacías se omiten. Los errores se numeran por registro de datos desde 1, sin contar la cabecera.

## Cómo se resuelven coincidencias

Un producto se identifica por nombre, marca, contenido, unidad y pack, con la comparación de MySQL. Mayúsculas y acentos siguen la colación de sus columnas, no una aproximación inventada en Java. El EAN sirve para detectar identidades contradictorias.

Si el producto ya existe, se conservan sus campos y su versión. Un EAN vacío del archivo no borra el actual. Si se aporta un EAN a un producto existente que no lo tenía, se avisa de que se conserva vacío; puede completarse en Gestión. Una imagen diferente tampoco reemplaza la existente y genera un aviso. Las filas de un producto nuevo deben ser coherentes en EAN e imagen.

Una observación se identifica por producto, tienda, fecha y CP. Si existe con el mismo precio, fuente y múltiplo, se omite. Si difiere, se informa de un conflicto y se rechaza el lote. Las observaciones repetidas dentro del archivo también se rechazan. La revisión muestra hasta 50 errores y avisa si hay más; los avisos informativos se limitan asimismo a 50.

## API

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

## Explicación del código para el equipo

`ImportacionCsv.jsx` conserva en memoria el archivo seleccionado, la revisión y el recibo. Elegir otro archivo invalida la revisión. Revisar y Confirmar son acciones distintas. Los errores se muestran por registro y los datos recibidos se representan como texto de React. La sesión caducada devuelve al acceso. Después de una importación nueva, Gestión refresca sus datos y App invalida los resultados antiguos de la comparación.

`api/gestion.js` envía el archivo original mediante FormData, junto a cookie y token CSRF. La huella que obtuvo el servidor en Revisar acompaña a Confirmar. Los límites de la interfaz ayudan al usuario, pero el backend vuelve a comprobarlos.

`ImportacionCsvController` recibe multipart, exige un único archivo y obtiene el usuario de la sesión. No utiliza un usuario enviado dentro del archivo o formulario. `ImportacionCsvService` aplica las validaciones de los DTO del CRUD y la regla de fecha compartida en ReglasCatalogo. Las tiendas se resuelven por nombre en la base; el archivo no puede decidir identificadores ni permisos.

`ArchivoCsvDao` es el DAO de archivos. Lee un flujo con un límite real de bytes, comprueba UTF-8, interpreta cabeceras y registros mediante Apache Commons CSV y genera la plantilla. No conoce MySQL ni decide si un precio debe guardarse. Cierra los recursos de lectura y trata el contenido como datos, sin ejecutar fórmulas o instrucciones.

`ImportacionCsvDao` contrasta las identidades y prepara el plan del lote. La revisión usa una transacción de solo lectura y una instantánea coherente. La confirmación vuelve a consultar el estado actual y utiliza bloqueos de producto/observación. La clave normalizada para agrupar filas utiliza los pesos de la colación de MySQL, con nombre de colación obtenido de metadatos y validado antes de incorporarlo a esa consulta. Los valores del archivo siguen pasando mediante marcadores ?.

Las operaciones compartidas de GestionDao reciben la conexión de esa transacción. Los métodos públicos de Gestión conservan sus envoltorios transaccionales habituales. Por tanto, las filas importadas no se confirman una por una. Productos, precios, auditorías y recibo se confirman juntos al final; un fallo ejecuta rollback.

Un bloqueo GET_LOCK con espera cero permite un solo lote activo por base. Se libera al terminar incluso si el lote falla. Las claves únicas y los bloqueos de filas conservan las reglas frente a operaciones de Gestión concurrentes. Los conflictos no provocan reintentos automáticos.

`database/07_importacion_csv.sql` crea importacion_csv. Su huella SHA-256 única identifica los bytes de un archivo ya confirmado. Guarda contadores, usuario y fecha, pero no el archivo original ni una ruta elegida por el cliente. CatalogoInicializador registra la aplicación de esta migración sin volver a cargar la muestra. Las auditorías de cada alta y del lote se conservan en cambio_catalogo.

## Dependencias y límites de la evidencia

Dependencias realmente cargadas en las pruebas: Commons CSV 1.14.1, Commons IO 2.20.0 y Commons Codec 1.21.0. La última procede del BOM de Spring Boot 4.1.2. Se comprobó Apache License 2.0 en los POM descargados de las tres. Java 21 y la regresión del proyecto son compatibles en las pruebas ejecutadas.

La revisión previa consultó [distribución estable](https://commons.apache.org/csv/download_csv.cgi), [POM de CSV](https://raw.githubusercontent.com/apache/commons-csv/rel/commons-csv-1.14.1/pom.xml), [seguridad de CSV](https://commons.apache.org/proper/commons-csv/security.html) y [seguridad de IO](https://commons.apache.org/proper/commons-io/security.html). No constituye una auditoría exhaustiva de todas las dependencias.

Las pruebas MySQL crean y eliminan bases sintéticas. El caso de aplicación completa usa HTTP real con cookie, CSRF y multipart, incluida la respuesta 413 por exceso de archivo y la comparación de precios importados. Los tests del cliente simulan fetch y renderizan componentes en servidor. La aceptación interactiva en React y la revisión independiente se registran por separado en validation.md.
