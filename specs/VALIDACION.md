# Validación del proyecto

## Resultado de referencia del 16 de diciembre de 2026

La autoevaluación de la versión con carga automática y ajuste del menú registró **233 pruebas superadas, sin errores ni omisiones**.

| Área | Pruebas | Comprobación |
|---|---:|---|
| Java 21 y Spring Boot | 176 | Incluyen 32 pruebas con MySQL. Maven generó el archivo ejecutable. |
| Interfaz web | 57 | También se completaron el análisis de Oxlint y la compilación con Vite. |

El total cuenta las pruebas automatizadas. La revisión visual, la comprobación de proveedores reales y el ensayo de la exposición se realizan aparte.

## Cómo repetirlas

1. En `frontend`, ejecutar `npm ci`, `npm run lint`, `npm test` y `npm run build`.
2. Preparar una instancia MySQL **desechable y aislada**. Las pruebas crean y eliminan esquemas. Usar sus propias credenciales en `DB_USER` y `DB_PASSWORD`. Definir `COMPARACION_TEST_DB_URL` con la URL del servidor, el puerto y una barra final, por ejemplo `jdbc:mysql://127.0.0.1:33781/`. Sustituir ese puerto por el de la instancia de pruebas.
3. En `backend`, usar Java 21 y ejecutar `sh mvnw package` o `mvnw.cmd package` en Windows. Verificar los contadores de errores y omisiones. Sin la configuración de MySQL se pueden omitir las integraciones.

## Qué cubren las comprobaciones

- **Catálogo e importación.** `ImportacionCsvMysqlTests` comprueba la ampliación de la muestra de 20 a 200 productos con 596 precios, la conservación de ediciones, la recuperación de una carga interrumpida y la detección de duplicados.
- **Planificación.** `BackendApplicationTests` comprueba el catálogo y la semana clásica sin cuenta administrativa. `AjusteMenuTests` cubre cantidades, envases, comensales, cadena, precios ausentes y presupuestos insuficientes. Una integración verifica el ajuste de una respuesta de IA simulada.
- **Administración.** Se prueban sesión, permisos, cambios de producto y precio, bloqueo del borrado con precios e historial. Para repetir el recorrido manual, usar productos de prueba en una base aislada. Revisar y confirmar el [CSV sintético](003-csv-import/ejemplo_sintetico.csv) y volver a revisarlo. Debe recuperar el recibo anterior sin repetir las altas.
- **Interfaz.** El [recorrido de demostración](../docs/DEMO.md) recoge los importes de referencia, el mapa, el planificador y la gestión. Revisar también el teclado, los estados de carga y error y la adaptación a distintos anchos de pantalla.

## Alcance y límites

Las pruebas con servicios simulados comprueban cómo responde la aplicación, pero no verifican la cuota, las restricciones de claves ni la disponibilidad de Google Maps u OpenRouter. El equipo comprobó anteriormente el mapa y el asistente de ahorro. Antes de exponer, revisar la [configuración local](../README.md) y repetir el recorrido con las claves propias, sin proyectarlas.

Las cifras del catálogo corresponden a una instalación de referencia antes de ediciones manuales. Los [criterios de aceptación](ESPECIFICACIONES.md) detallan el comportamiento previsto.
