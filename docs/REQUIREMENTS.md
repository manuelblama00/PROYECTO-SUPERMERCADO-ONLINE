# Requisitos y evidencias

Síntesis de la matriz original del equipo basada en Proyecto final.pdf, apartados 1, 3, 4, 5 y 9. Se distingue la autoevaluación de la revisión por otra persona. El equipo aclaró que NoSQL quedaba fuera del mínimo obligatorio.

| Referencia | Qué se puede enseñar | Evidencia |
|---|---|---|
| AD-01 y AD-02 | MySQL, normalización, claves y relaciones | [Diagrama E/R y justificación](DATOS.md). Revisar el renderizado antes de proyectar. |
| AD-03 a AD-05 | JDBC, consultas parametrizadas, DAO y altas, consultas, modificaciones y bajas | [Servidor](../backend/src/main/java/com/supermercado/backend/dao/) y [pruebas](../specs/VALIDACION.md) |
| AD-06 y AD-07 | DAO de archivo y procesamiento transaccional | ArchivoCsvDao, ImportacionCsvDao y [ejemplo](../specs/003-csv-import/ejemplo_sintetico.csv) |
| API-01 a API-04 | Spring Boot, REST, colecciones y elementos, validaciones y errores | [Contratos HTTP](API.md), controladores y pruebas |
| IA-01 | Asistente de ahorro y menú con consentimiento | OpenRouter desde Spring. Ahorro real confirmado previamente por el equipo. Comprobar la cuota antes de exponer. |
| EXT-01 y FUN-04 | Tiendas cercanas | Mapa interactivo confirmado por el usuario. Depende de la configuración externa. |
| WEB-01 a WEB-03 y FUN-01 a FUN-03 | React, CORS, catálogo, cesta, comparación y adaptación a móvil | [Recorrido](DEMO.md) y pruebas de interfaz. Pendiente ensayo en dispositivo físico. |
| SEC-01 | Permisos, protección CSRF, versiones, secretos y límites de archivo | [Seguridad](API.md). Revisión independiente pendiente. |
| EQU-01 | Contribuciones y conocimiento compartido | El equipo debe consensuar sus aportaciones y porcentajes reales. |
| DEF-01 y DEF-02 | Demostración, cambio en directo y reflexión sobre herramientas de IA | [Guion](DEMO.md). Pendientes diapositivas y ensayo. |
