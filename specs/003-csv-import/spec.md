# Importación de productos y precios desde CSV

Identificador: CSV-001.
Fecha: 8 de diciembre de 2026.
Base: 076d088 más la gestión local GEST-001 y la aclaración de sus botones.
Estado: aprobado por Manuel con «apruebo» el 8 de diciembre de 2026. Implementado, con pruebas automatizadas superadas. Revisión, carga y repetición confirmadas por Manuel en React. Revisión independiente pendiente; ver validation.md.
Requisitos: AD-06, AD-07, API-03, WEB-02 y SEC-01 de ../../docs/REQUIREMENTS.md.

## 1. Resultado esperado y recorrido

Un administrador descarga una plantilla, la completa en Excel u otra hoja de cálculo y guarda un CSV UTF-8. Desde Gestión selecciona el archivo y pulsa Revisar. El backend lee el archivo mediante un DAO de archivos, valida sus filas y contrasta sus referencias con MySQL sin escribir datos. React presenta cantidades previstas, avisos y errores.

Si la revisión es válida, el administrador pulsa Confirmar importación. El backend vuelve a validar el archivo y la situación actual de la base y confirma todas las altas y sus registros de cambios en una sola transacción. Un error impide guardar el lote completo. React refresca el catálogo y señala que la comparación anterior debe recalcularse.

Una fila representa una observación de precio de un producto en una tienda, fecha y CP concretos. Un mismo producto puede aparecer en varias filas para tiendas, fechas o zonas diferentes.

## 2. Decisiones de formato propuestas

- Un archivo .csv por petición, máximo 1.048.576 bytes (1 MiB), incluida la cabecera y el BOM opcional. Máximo 1.000 filas de datos. Una cabecera sin datos se rechaza.
- Codificación UTF-8 estricta, admitiendo BOM al principio y finales de línea de Mac/Linux o Windows. Un archivo con codificación inválida se rechaza con un mensaje para volver a guardarlo como CSV UTF-8.
- Separador punto y coma en la plantilla. También se admite coma si produce las mismas cabeceras válidas. Las comillas dobles protegen campos con separadores, saltos de línea o comillas; se interpreta CSV con una biblioteca especializada.
- Las 13 cabeceras de la tabla son obligatorias, únicas y sin columnas desconocidas. Su orden puede variar. Se recortan espacios exteriores de cabeceras y valores.
- Las columnas EAN e imagen están presentes aunque sus celdas puedan quedar vacías. No se admiten columnas de fórmulas, cálculos o instrucciones para cambiar el comportamiento del importador. Cualquier texto se trata como dato; el servidor no evalúa fórmulas.
- Los números admiten coma o punto decimal, sin separadores de miles, símbolos monetarios ni notación científica. Con coma como separador, un decimal con coma debe ir entre comillas conforme a CSV.
- Código postal y EAN son texto: hay que conservar sus ceros iniciales al trabajar con Excel. La aplicación no adivina códigos a los que Excel haya quitado cifras.
- Las filas completamente vacías se omiten, sin contarlas como datos. Se controla el máximo mientras se procesa el archivo y se detiene al superarlo. Un registro con un número incorrecto de columnas se rechaza.

| Cabecera | Contenido y validación |
| --- | --- |
| nombre | Obligatorio, hasta 150 caracteres. |
| marca | Obligatoria, hasta 100 caracteres. |
| contenido | Positivo, hasta 7 cifras enteras y 3 decimales. |
| unidad_medida | g, ml o ud. |
| unidades_pack | Entero de 1 a 2.147.483.647. |
| ean | Opcional, 8 o 13 cifras; no se verifica dígito de control. |
| imagen_url | Opcional, HTTP/HTTPS, sin credenciales, hasta 500 caracteres. |
| supermercado | Nombre de una tienda existente en la base. |
| precio | De 0,01 a 999.999,99, máximo dos decimales. |
| fecha_consulta | AAAA-MM-DD, desde el año 1000 hasta hoy en Europe/Madrid. |
| codigo_postal | Cinco cifras, provincia española 01–52. |
| fuente_url | Obligatoria, HTTP/HTTPS, sin credenciales, hasta 500 caracteres. |
| multiplo_compra | Entero entre 1 y 999. |

Se reutilizan los límites de GEST-001 para que un valor inválido en Gestión tampoco pueda introducirse mediante CSV. La plantilla vacía y el ejemplo sintético incluidos en esta carpeta siguen el formato implementado. El ejemplo contiene datos sintéticos, sin acreditar precios de mercado.

## 3. Identidad, duplicados y conservación

### Productos

La identidad es nombre, marca, contenido, unidad y pack, con comparación conforme a la colación y las claves de MySQL. Un producto existente se reutiliza sin cambiar sus campos ni su versión. Un producto nuevo se crea con los campos de su primera fila y se audita.

El EAN permite detectar conflictos, no renombrar automáticamente un producto. Si el EAN corresponde a un producto con otra identidad, o el producto encontrado tiene un EAN diferente del proporcionado, se rechaza el lote con las filas implicadas. Un EAN vacío no borra el existente. Si el existente no tiene EAN y el CSV lo aporta, se avisa de que ese dato no se incorporará en esta importación; puede completarse expresamente en Gestión. La imagen de un producto existente se conserva y se avisa si el archivo aporta otra.

Para un producto nuevo repetido en varias filas, EAN e imagen deben ser coherentes entre ellas. Se rechazan identidades o EAN contradictorios dentro del propio archivo. No se hacen asociaciones aproximadas por nombres parecidos.

### Tiendas y precios

Las tiendas deben existir. Un nombre desconocido se informa en la revisión y exige corregir la hoja o preparar la tienda mediante una actuación aprobada. El CSV no crea cadenas nuevas silenciosamente.

La identidad de una observación es producto, tienda, fecha y CP:

- Si no existe, se añade con precio, fuente y múltiplo y queda registrada.
- Si existe y coinciden precio, fuente y múltiplo, esa fila se omite como ya existente, sin cambiar la versión ni añadir una auditoría de edición.
- Si existe y difiere alguno de esos valores, se rechaza el lote como conflicto. Las correcciones de observaciones existentes se realizan en Gestión, con versión e historial.
- Una fecha nueva representa una observación nueva y mantiene los datos anteriores disponibles para la comparación.
- Dos filas con la misma identidad de observación dentro del archivo se rechazan, aunque sus importes coincidan, para que el origen del lote quede claro.

Así la importación incorpora recopilaciones nuevas y conserva las correcciones manuales. No elimina registros ni cambia formatos de productos existentes.

## 4. Reintentos y registro de importación

Se calcula SHA-256 de los bytes del archivo, con los límites ya comprobados. Se propone una tabla importacion_csv con identificador, huella única, versión de formato, usuario, instante y contadores de filas, productos creados, precios creados y filas ya existentes. No conserva el archivo original ni una ruta elegida por el usuario.

Ese registro y las altas/auditorías del lote se confirman juntos. Si la respuesta se pierde después de confirmar, reenviar el mismo archivo devuelve el recibo de aquella importación y no vuelve a ejecutarla. Las correcciones o eliminaciones manuales posteriores permanecen. La interfaz aclara que esos contadores corresponden a la importación histórica.

Si los bytes cambian, se considera otro archivo y se vuelve a revisar. Las observaciones idénticas que sigan presentes se omiten. Las diferencias respecto a observaciones actuales producen conflicto. Una revisión sin cambios también puede terminar con un recibo de importación y cero altas.

Cambiar de archivo o modificar la selección invalida la revisión de React. La confirmación envía el archivo y la huella obtenida al revisarlo. El backend comprueba que coinciden y vuelve a validar contra MySQL. Esa huella vincula el archivo revisado al enviado; la autorización real sigue siendo ADMIN y CSRF.

## 5. Seguridad, persistencia y concurrencia

Los tres endpoints requieren ADMIN. Las dos peticiones POST también requieren CSRF y la cookie de sesión existente. Se mantienen los orígenes CORS configurados.

La extensión y el tipo declarado no bastan para confiar en el contenido. Se comprueban tamaño real, codificación, estructura, campos y referencias. El nombre del archivo no se usa como ruta. Los temporales de multipart quedan bajo gestión del contenedor y deben limpiarse al finalizar. No se archivan los originales ni se descargan imágenes o fuentes externas.

El límite del archivo se aplica tanto en la recepción multipart como en el lector. Se propone máximo de petición multipart de 2 MiB para admitir su envoltorio. Los errores se limitan a 50 detalles en la respuesta, indicando si hay más; cada detalle identifica registro/campo y motivo sin volcar datos del archivo en logs. Los registros de datos se numeran desde 1, sin contar la cabecera.

El acceso a MySQL utiliza PreparedStatement. Todas las altas, las auditorías y el recibo comparten conexión y transacción. No se llamará al método público actual de guardar por cada fila: ese método confirma su propia transacción y permitiría una carga parcial.

El plan es extraer operaciones JDBC reutilizables con conexión proporcionada y conservar los envoltorios transaccionales del CRUD. Una misma regla de identidad o auditoría tendrá una implementación compartida. Los formatos, versiones y relaciones de GEST-001 mantienen su protección.

La revisión usa lecturas sin escrituras. La confirmación realiza consultas actuales y bloqueos de producto/observación coherentes con Gestión. Un bloqueo de importación por base con GET_LOCK y espera cero evita dos lotes activos simultáneos. Se libera siempre al terminar. Las claves únicas siguen siendo la defensa ante altas manuales concurrentes. Si hay un conflicto, interbloqueo o cambio incompatible, se revierte todo y se devuelve un error legible; no se reintenta una escritura automáticamente.

Los cambios de estructura se incorporan mediante database/07_importacion_csv.sql, registrado por CatalogoInicializador. No se vuelve a cargar la muestra ni se alteran las ediciones existentes.

## 6. Contratos propuestos

| Método y ruta | Entrada | Resultado |
| --- | --- | --- |
| GET /api/gestion/importaciones/csv/plantilla | Sesión ADMIN. | 200, CSV UTF-8 con BOM, cabeceras y separador punto y coma; descarga con nombre fijo. |
| POST /api/gestion/importaciones/csv/revisar | Multipart con un campo archivo. ADMIN y CSRF. | 200, revisión sin escrituras: valido, sha256, filas, productosNuevos, preciosNuevos, filasSinCambios, yaImportado, avisos y errores. |
| POST /api/gestion/importaciones/csv | Multipart con archivo y sha256 de la revisión. ADMIN y CSRF. | 201 con recibo nuevo; 200 con recibo anterior si ya se importó exactamente ese archivo. |

Los errores tienen mensaje y, cuando proceda, errores con registro, campo y motivo. Revisión de filas inválidas o conflictos de datos devuelve 200 con valido false, sin habilitar Confirmar en React. Un archivo ilegible, vacío, mal codificado o con cabeceras inválidas devuelve 400. La confirmación vuelve a comprobar todo aunque alguien se salte la revisión de la interfaz.

Estados de confirmación: 400 para datos o huella inválidos; 401/403 para sesión, rol o CSRF; 409 para observaciones/identidades en conflicto, importación ocupada o cambios concurrentes; 413 para tamaño excesivo; 415 para un tipo de petición incompatible con multipart; 503 para indisponibilidad de la base. Los fallos devuelven un resultado sin altas confirmadas.

## 7. Recorrido de React

Añadir Importar CSV dentro de Gestión. Mostrar Descargar plantilla, selección de archivo, límites y columnas esperadas, Revisar archivo, resumen y lista de errores. Confirmar importación solo se habilita tras una revisión válida del archivo seleccionado y una acción expresa del administrador.

Durante las peticiones se muestra estado de carga y se impiden envíos duplicados desde esa pantalla. El formulario informa de que una fila inválida impide cargar el conjunto y de que los precios existentes diferentes se corrigen en Gestión.

El resultado diferencia productos nuevos, observaciones nuevas, filas ya existentes y archivo previamente importado. Un fallo conserva información para corregir y volver a revisar. Tras éxito se refrescan catálogo y consultas afectadas y se invalida la comparación anterior mediante la revisión que ya utiliza App. Una sesión caducada vuelve al acceso y exige revisar de nuevo antes de confirmar.

## 8. Arquitectura y archivos afectados

| Archivo o área | Responsabilidad |
| --- | --- |
| dao/ArchivoCsvDao.java | Leer bytes limitados, decodificar UTF-8, interpretar cabeceras/CSV y producir filas; generar plantilla. DAO de archivos requerido en AD-06. |
| dto y validaciones compartidas | Fila normalizada, errores, revisión y recibo; reutilizar límites del CRUD. |
| service/ImportacionCsvService.java | Validación de negocio, revisión, huella y coordinación del lote. |
| dao/ImportacionCsvDao.java y helpers de GestionDao | Referencias, identidades, altas con la misma conexión, recibo y auditoría atómicos. |
| controller/ImportacionCsvController.java | Descarga y multipart, autorización existente, estados y respuestas. |
| ApiExceptionHandler y application.properties | Errores de archivos y límites multipart. |
| database/07_importacion_csv.sql y CatalogoInicializador | Migración repetible y registro de su aplicación. |
| frontend/src/components/ImportacionCsv.jsx y api/gestion.js | Selección, revisión, confirmación y mensajes con sesión/CSRF. |
| frontend/src/pages/Gestion.jsx | Integración del componente y refresco tras éxito. |
| Pruebas y documentación | Evidencia automatizada y manual, explicación del código, guía de uso y requisitos. |

Se conservan React, Spring Boot, JDBC y MySQL. No hay un servicio externo ni una cuenta de pago para importar.

## 9. Dependencia propuesta y comprobaciones previas

Se propone org.apache.commons:commons-csv:1.14.1 para interpretar comillas, separadores y registros correctamente. La distribución oficial consultada identifica esta versión estable y compatibilidad desde Java 8. La documentación principal incluye una versión SNAPSHOT posterior; no se propone instalar esa versión de desarrollo.

Su POM publicado declara Commons IO 2.20.0 y Commons Codec 1.19.0 como dependencias de ejecución. El parent local Boot 4.1.2 gestiona Codec 1.21.0, por lo que esa es la versión prevista al resolver el árbol. IO no está gestionado por ese BOM. No se propone añadir un lector manual basado en split, que no interpretaría correctamente CSV entrecomillado.

Los proyectos Apache usan licencia Apache 2.0. La página de seguridad de CSV consultada no lista vulnerabilidades. El aviso CVE-2024-47554 de IO afecta a versiones anteriores a 2.14.0, fuera de la versión prevista. Esto no constituye una auditoría exhaustiva de todas las dependencias.

Tras la aprobación se comprobaron las dependencias realmente cargadas (CSV 1.14.1, IO 2.20.0 y Codec 1.21.0), sus licencias Apache 2.0, la compilación con Java 21 y la regresión. Una incompatibilidad o aviso relevante nuevo se evaluará antes de incorporar otra dependencia o cambiar de familia de versiones. La preparación inicial no modificó pom.xml; la incorporación de la biblioteca se realizó después de la aprobación.

Fuentes oficiales consultadas el 8 de diciembre de 2026:

- [Distribución estable de Commons CSV](https://commons.apache.org/csv/download_csv.cgi).
- [POM de la versión 1.14.1](https://raw.githubusercontent.com/apache/commons-csv/rel/commons-csv-1.14.1/pom.xml).
- [Informe de seguridad de Commons CSV](https://commons.apache.org/proper/commons-csv/security.html).
- [Informe de seguridad de Commons IO](https://commons.apache.org/proper/commons-io/security.html).

## 10. Criterios de aceptación y pruebas previstas

| ID | Comprobación necesaria |
| --- | --- |
| CSV-01 | Plantilla, UTF-8 con/sin BOM, comas/punto y coma, decimales admitidos, comillas escapadas y saltos de línea dentro de campos. Cabeceras fuera de orden válidas; duplicadas/desconocidas/incompletas rechazadas. |
| CSV-02 | Archivo vacío, extensión incorrecta, bytes inválidos, columnas desajustadas, comillas sin cerrar, límite exacto de tamaño/filas y exceso. Los errores no disparan una carga parcial. |
| CSV-03 | Producto nuevo y varias tiendas; reutilización de producto existente sin cambiar campos/versiones; EAN e identidad contradictorios y tienda desconocida. Comparaciones conforme a MySQL, incluidas diferencias de mayúsculas/acentos. |
| CSV-04 | Precio idéntico omitido, diferencia rechazada, fecha nueva añadida, duplicado interno señalado, fecha futura/CP/múltiplo/URL inválidos rechazados. |
| CSV-05 | Una fila inválida y un conflicto tardío revierten todo. Un fallo de auditoría o del recibo también revierte productos y precios nuevos. |
| CSV-06 | Reenviar el mismo archivo devuelve recibo sin duplicar; reiniciar conserva el recibo; reenviar después de una corrección o eliminación manual no restaura los valores antiguos. Otro archivo con observaciones ya presentes omite esas filas. |
| CSV-07 | Dos importaciones concurrentes y carreras con Gestión conservan claves, relaciones y correcciones. Bloqueos y errores liberan la conexión y permiten reintentar de forma expresa. |
| CSV-08 | Visitante y rol sin ADMIN no importan; CSRF ausente/inválido se rechaza; multipart excesivo devuelve 413; sesión caducada y desconexión reciben mensajes útiles. |
| CSV-09 | Recorrido real React → multipart → DAO de archivos → servicio → JDBC → MySQL, con revisión sin escrituras, confirmación y actualización del catálogo/comparación. |
| CSV-10 | Regresión de CRUD, conservación tras reinicio, auditoría y comparación. Lint/build de React, pruebas de cliente y prueba HTTP real en bases sintéticas. Registrar revisión independiente y pendientes sin atribuirlos al autor. |

## 11. Alcance y siguiente paso

La propuesta cubre lectura y carga CSV. XLSX directo, exportación de datos del catálogo, corrección masiva de observaciones existentes, creación automática de tiendas, geografía e IA quedan para decisiones posteriores. El ejemplo sintético no contiene precios de mercado verificados.

Manuel aprobó los límites, la aceptación del lote completo, la conservación de datos existentes, la revisión/confirmación, el registro de importaciones y la biblioteca antes de implementar. Commit y envío a GitHub conservan autorización separada.
