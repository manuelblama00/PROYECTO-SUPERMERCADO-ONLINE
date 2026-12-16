# Validación y límites

La última [autoevaluación](#catálogo-y-planificador--16-de-diciembre-de-2026) corresponde al 16 de diciembre. Las secciones del 15 conservan el histórico de la copia basada en 455edd5. [Condiciones verificables](ESPECIFICACIONES.md).

## Cómo ejecutar las pruebas

Desde frontend, instalar con `npm ci` y ejecutar `npm run lint`, `npm test` y `npm run build`. En backend usar Java 21 y `sh mvnw test`. En Windows usar `mvnw.cmd test`.

Para activar las 32 pruebas de MySQL, definir COMPARACION_TEST_DB_URL con la dirección JDBC de un servidor desechable y una barra final, por ejemplo `jdbc:mysql://127.0.0.1:33781/`. Asignar DB_USER y DB_PASSWORD de esa instancia. Estas pruebas crean y eliminan esquemas. Usar únicamente una instancia aislada y verificar que el resumen indica cero omisiones.

## Prueba de administración

Con un administrador de prueba crear un producto, editarlo, añadir un precio y corregirlo. Comprobar que la baja permanece bloqueada. Retirar primero el precio y después el producto. Comprobar el historial. Revisar y confirmar [el ejemplo sintético](003-csv-import/ejemplo_sintetico.csv) únicamente en esa base de pruebas. Repetir la revisión y verificar que recupera el recibo anterior.

## Auditoría previa a la limpieza


- Java 21 y Maven. 169 pruebas superadas, ninguna omitida al proporcionar COMPARACION_TEST_DB_URL con un servidor MySQL local aislado y credenciales temporales. Empaquetado correcto. Ejecutar las integraciones solo en un servidor de pruebas que permita crear y eliminar esquemas temporales.
- React. 57 pruebas superadas sin omisiones, análisis estático limpio y compilación correcta. En la compilación local el JavaScript principal ocupa 98,30 kB comprimido y el CSS 11,35 kB. Las imágenes de pasos ocupan unos 14 MB en disco y las recetas 6,5 MB. Estas cifras no miden la descarga inicial ni la velocidad de carga.
- Chrome y sesión real de prueba. Alta y modificación de producto, alta y corrección de precio, bloqueo de borrado con precio, eliminación en orden inverso, importación sintética, detección del repetido, actividad y salida. Se corrigió el singular del contador de resultados.
- Comparación con API local y cesta guiada en 320, 390, 900 y 1440 px. Se verificaron 15,47 € de mínimo, 5,54 € de diferencia y el aviso por múltiplos de seis. En el recorrido visual separado se simularon el fallo inicial, la recuperación y el menú, con datos de catálogo local. Se recorrieron ocho anchuras entre 320 y 1440 px, detalle, cesta, planificador, cocina y tiendas.
- Seguridad. Revisión de reglas de sesión, acceso administrativo, CSRF y orígenes permitidos. Git ignora frontend/.env.local y .idea/workspace.xml. La búsqueda de patrones comunes de claves de Google, OpenRouter, GitHub, claves privadas y rutas personales en archivos candidatos no detectó coincidencias. Esta comprobación no cubre todo el historial ni garantiza la ausencia de secretos.
- El usuario confirmó el mapa interactivo en su equipo. La clave web es visible en el navegador. El titular debe verificar las restricciones de dominio y de API en Google Cloud. No se repitieron llamadas de pago ni se verificó la configuración de la cuenta.


## Limpieza

El ensayo previo sin los dos archivos obsoletos pasó 169 pruebas Java y 57 React. El alcance de la verificación final incluye compilar la copia de entrega, comprobar sus enlaces locales y comparar los recursos, pruebas, CSV y SQL con el respaldo. Las verificaciones automatizadas no sustituyen al ensayo del equipo en clase.

## Resultado de la copia de entrega del 15 de diciembre

Se extrajo el ZIP en una carpeta nueva. Con la caché local se completaron npm ci, análisis estático, compilación web y las 57 pruebas React. Maven empaquetó el backend con Java 21 y ejecutó las 169 pruebas contra un servidor MySQL temporal, sin errores ni omisiones. Se verificaron los enlaces internos y la igualdad de los archivos ejecutables y datos conservados respecto al respaldo. No se repitieron llamadas externas de IA ni Google Maps.

## Catálogo y planificador · 16 de diciembre de 2026

Autoevaluación de los cambios sobre `5192878` en copia aislada. Java 21 y MySQL temporal. `sh mvnw -o package` ejecutó 176 pruebas, 32 con MySQL, sin fallos ni omisiones. `npm ci --offline`, análisis estático, 57 pruebas web y compilación correctos.

- `BackendApplicationTests` verifica el catálogo público de 200 referencias y el menú sin iniciar sesión antes de probar la administración. El primer ensayo HTTP omitió campos obligatorios y recibió 400. La prueba corregida usa el cuerpo que envía React.
- `ImportacionCsvMysqlTests` verifica el paso de 20 a 200 productos, los 596 precios, las ediciones, la recuperación tras detenerse en el cuarto archivo y la ausencia de duplicados. Las pruebas unitarias de gestión aíslan los scripts SQL simulando el cargador CSV. Las de integración usan archivos y base reales.
- `AjusteMenuTests` cubre igualdad, envases, comensales, cadena, ausencia de precios y límites imposibles. La integración restringe la cocina a microondas y comprueba el ajuste de una respuesta de IA simulada. No se llamó a OpenRouter ni a Google Maps.
- Spring empaquetado y Vite se probaron en Chrome sin cuenta administrativa ni clave de IA. La primera búsqueda no ajustó el caso de 15 €. Tras ampliar los puntos de partida, se verificaron los [cinco presupuestos](../docs/DEMO.md) en escritorio y ventana móvil, siete tarjetas por semana y sin desbordamiento horizontal. No se modificó la base de trabajo del equipo.
