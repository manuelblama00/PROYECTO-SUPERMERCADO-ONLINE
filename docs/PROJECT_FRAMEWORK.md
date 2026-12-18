# Marco de trabajo del equipo

El objetivo es que los tres integrantes puedan explicar, ejecutar y modificar el proyecto. El [mapa de requisitos](REQUIREMENTS.md) relaciona cada criterio académico con su evidencia. La [evolución del proyecto](ROADMAP.md) resume las entregas.

## Desarrollo por fases

1. Definimos el problema, las entradas, el resultado esperado y los errores que deben gestionarse.
2. Acordamos el alcance y las pruebas antes de cambiar el diseño, los datos, los permisos o las dependencias.
3. Implementamos en cambios pequeños. React presenta la información, Spring aplica las reglas de negocio y los DAO separan el acceso a MySQL y a los archivos.
4. Revisamos los cambios, ejecutamos las pruebas y contrastamos el resultado con el comportamiento de la web. Usamos Git para mantener el historial y GitHub para integrar el trabajo.
5. Registramos las comprobaciones, sus límites y las tareas pendientes. Una prueba omitida queda pendiente hasta que se ejecute. Distinguimos la autoevaluación de la revisión por otro integrante.

## Uso de IA

Durante el desarrollo usamos Codex para analizar problemas, comparar soluciones, implementar tareas acotadas y preparar pruebas. El equipo decide qué incorporar y debe entender el código. Un resultado sin fallos puede ocultar pruebas omitidas. Por eso comprobamos el recuento y repetimos las integraciones con una instancia de MySQL aislada.

En la aplicación, OpenRouter interviene en la planificación y el ahorro con consentimiento. Spring valida las propuestas con el catálogo y el cliente decide si modifica su cesta.

## Seguridad e integridad

- Las credenciales privadas se configuran fuera del repositorio. La clave web de Maps es visible en el navegador y debe restringirse por origen y API. Ver la [configuración](../README.md).
- Spring comprueba los permisos administrativos y valida las entradas. Las consultas JDBC usan parámetros. Se comprueba la versión de los registros para detectar ediciones concurrentes y se registran los cambios.
- Los precios se calculan con `BigDecimal` y se guardan en `DECIMAL`. Se conservan la fecha, la fuente y el formato. El código postal sirve para localizar tiendas. Los precios se comparan por cadena.
- El importador comprueba el archivo, permite revisar las filas antes de guardar y utiliza una transacción por lote. Los recibos evitan repetir una carga. Ver el [modelo de datos](DATOS.md).
- El [contrato de la API](API.md) describe rutas, límites y errores. La [validación](../specs/VALIDACION.md) indica qué se puede reproducir localmente y qué depende de proveedores externos.
