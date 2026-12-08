# Validación de CSV-001

8 de diciembre de 2026. Alcance aprobado por Manuel con «apruebo». Base 076d088 más Gestión local y CSV. Cambios aún sin nuevo commit. No se ha efectuado push.

## Resultado automatizado

106 pruebas backend superadas, sin fallos ni omisiones, usando Java 21.0.10 y Maven 3.10.0. Incluyen 4 pruebas del DAO de archivos, 4 del servicio CSV, 12 de importación con MySQL y 4 del controlador CSV, además de la regresión anterior. El caso de arranque completo se amplió con CSV multipart sobre HTTP real. Se mantienen los casos de seguridad, comparación, CRUD, inicialización y Overpass.

24 pruebas frontend superadas. Ocho casos nuevos comprueban archivo original/FormData, cookie/CSRF, huella, errores estructurados, ausencia de reintentos de escritura, 401/413, descarga de plantilla y representación del resultado como texto. Lint y build de React superados.

## Criterios

| ID | Evidencia y resultado |
| --- | --- |
| CSV-01 | Plantilla con BOM y lectura con/sin BOM, separador ; o coma, cabeceras reordenadas, decimales con coma, comillas y salto de línea en campo. Superado. |
| CSV-02 | Archivo vacío, extensión incorrecta, UTF-8 inválido, NUL, cabeceras duplicadas/desconocidas, columnas incorrectas, comillas abiertas, límite exacto de 1 MiB y 1.000 filas y exceso. Superado. 413 también comprobado en multipart HTTP real. |
| CSV-03 | Un producto/dos tiendas, producto existente conservado, EAN ajeno o contradictorio, metadatos nuevos inconsistentes y tienda desconocida. Agrupación según colación MySQL con variantes de mayúsculas/acentos. Superado. |
| CSV-04 | Precio idéntico omitido, diferencia rechazada, fecha nueva incorporada, duplicado interno señalado, fecha imposible/futura, CP inválido, URL peligrosa y enteros fraccionarios rechazados. Superado. |
| CSV-05 | Revisión sin escrituras; fila inválida o conflicto rechazan el lote. Fallo sintético del recibo y fallo de auditoría final revierten altas, auditorías y recibo. Superado con MySQL real en bases sintéticas. |
| CSV-06 | Reenvío y reinicio conservan el recibo y no duplican. Reenvío después de edición o borrado no restaura datos. Otra huella con observaciones idénticas registra cero altas. Superado. |
| CSV-07 | Bloqueo ocupado devuelve 409; cierre libera bloqueo; dos reenvíos concurrentes solo confirman una vez. Una edición manual queda esperando mientras se importa el primer precio y luego recibe 409 al intentar cambiar su formato. Cambio manual entre revisión y confirmación no se sobrescribe. Superado. |
| CSV-08 | GET privado, visitante con CSRF denegado, rol lector denegado, administrador sin CSRF denegado, tamaño excesivo 413. Sesión caducada y errores se comunican en el cliente simulado. Superado en el alcance automatizado. |
| CSV-09 | Aplicación completa: plantilla, multipart, revisión sin aumento de catálogo, huella incorrecta 400, confirmación 201, reenvío 200 y comparación real con los precios importados. Superado mediante HTTP real. Manuel confirmó en React la revisión de 1 producto/2 precios, la carga y la detección del archivo repetido. |
| CSV-10 | Conjunto backend y cliente, lint/build y controles de integridad. Revisión de código realizada como autoevaluación del autor. Revisión independiente por otro integrante pendiente. |

## Entornos y reproducción

Desde backend con Java 21: mvn test. Para los casos MySQL se define COMPARACION_TEST_DB_URL con URL de servidor local terminada en / y DB_USER/DB_PASSWORD en el entorno. Las pruebas nuevas crean bases super_csv_test_ seguidas de un identificador aleatorio y las eliminan con comprobación del prefijo. El resto de pruebas mantiene sus prefijos sintéticos. BackendApplicationTests inicia una base sintética y un puerto libre; nunca utiliza la URL de la base del equipo para esas operaciones.

Sin COMPARACION_TEST_DB_URL se omiten las pruebas MySQL y de arranque completo. No se presenta una ejecución con omisiones como una verificación de persistencia. La ejecución registrada aquí sí incluyó esos casos, sin omisiones.

Desde frontend: npm test, npm run lint y npm run build. Los tests del cliente usan fetch simulado y ReactDOM Server; no equivalen a interacción con navegador.

Se verificó en el classpath real de Surefire Commons CSV 1.14.1, IO 2.20.0 y Codec 1.21.0, y sus licencias Apache 2.0 en los POM descargados. La revisión de fuentes oficiales previa figura en spec.md. No se acredita una auditoría exhaustiva de dependencias.

## Comprobación manual

Se solicitó a Manuel recargar Maven y reiniciar BackendApplication conservando sus variables, seleccionar ejemplo_sintetico.csv en Gestión, comprobar la revisión de 1 producto/2 precios, confirmar y volver a revisar el mismo archivo para comprobar el aviso de importación anterior. Manuel respondió «Sí, funciona y detecta el repetido». Se da por confirmado ese recorrido interactivo, sin atribuirle los demás escenarios cubiertos automáticamente.

El ejemplo tiene un producto y precios explícitamente sintéticos. Las pruebas automatizadas no escribieron esos datos en el catálogo principal. Si Manuel lo importa, su alta y sus posibles eliminaciones posteriores quedan registradas y el recibo histórico permanece.

## Límites

Quedan para aceptación manual el recorrido interactivo, la inspección completa por teclado, dispositivos y Mac/Windows. La revisión independiente del código sigue pendiente. La carga XLSX directa, corrección masiva de observaciones, nuevas tiendas, exportación de catálogo, IA y geografía quedan fuera de CSV-001. La geografía permanece aplazada por Manuel.
