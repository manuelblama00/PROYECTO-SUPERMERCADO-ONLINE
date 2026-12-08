# Requisitos y evidencia

Revisión inicial: 8 de diciembre de 2026.
Base revisada: commit `6c81340` y corrección local de recuperación de Overpass.
Fuente académica: `Proyecto final.pdf`, 12 páginas. Las prioridades y entregas se consultan en `ROADMAP.md`.

## Estados

- Verificado: comportamiento comprobado en el alcance indicado.
- Implementado: encontrado en código; falta completar la evidencia de aceptación.
- Parcial: una parte del requisito tiene implementación o evidencia y otra sigue pendiente.
- Pendiente: falta la implementación o el entregable en el repositorio revisado.
- Bloqueado: una dependencia impide completar su comprobación.

## Mínimos del profesor

| ID | Requisito y fuente | Estado observado | Evidencia y criterio pendiente |
| --- | --- | --- | --- |
| AD-01 | MySQL, normalización, SQL y justificación. §3.1 | Parcial | Tablas producto, tienda y precio_producto; scripts presentes; catálogo operativo. Completar justificación y comprobar identidad de formatos y actualización desde datos existentes. |
| AD-02 | Diagrama E/R. §3.1 | Pendiente | Entregar entidades, atributos, PK, FK, relaciones y cardinalidades coherentes con SQL. No localizado en el repositorio revisado. |
| AD-03 | JDBC, consultas parametrizadas y recursos. §3.1 | Verificado en consultas existentes | Inspección de ProductoDao y ConexionDao; consultas reales de catálogo y precios con 200. Completar evidencia conforme se amplíen las operaciones. |
| AD-04 | Insertar, consultar, modificar y eliminar. §3.1 | Parcial | Creación y consulta presentes. Faltan actualización y eliminación y completar gestión de precios. |
| AD-05 | DAO de base de datos. §3.1 | Implementado | ProductoDao y ConexionDao separan el acceso JDBC. |
| AD-06 | DAO de archivos. §3.1 | Pendiente | Crear acceso y procesamiento de archivos separado de reglas de negocio. |
| AD-07 | Subida, validación y procesamiento real. §3.1 y §5 | Pendiente | Recorrido de CSV desde React hasta persistencia, con límites y errores acordados. Los scripts de carga inicial cubren otra operación. |
| API-01 | Spring Boot, REST, capas, métodos y estados. §3.2 | Parcial | Controladores, servicios y DAO presentes. Completar contratos y operaciones CRUD. |
| API-02 | Colecciones y elementos individuales. §3.2 | Parcial | GET /api/productos devuelve 200; GET /api/productos/1 devuelve 404 y su ruta falta en el controlador. |
| API-03 | Validar datos y gestionar errores coherentemente. §3.2 y §5 | Parcial | DTO de creación y errores SQL/geolocalización presentes. Ampliar a comparación, gestión e importación. |
| API-04 | Documentar API. §3.2 | Parcial | Hay guías explicativas. Falta referencia completa de entradas, salidas, ejemplos y errores. Swagger/OpenAPI es valorable. |
| IA-01 | Servicio útil de IA generativa desde backend y clave del grupo. §3.2 | Pendiente | Definir un caso ligado al catálogo, proveedor y clave propia; implementar y verificar el recorrido real. |
| EXT-01 | Servicio adicional a IA con utilidad justificada. §3.2 | Bloqueado en validación | Geolocalización implementada; proveedores fallan en las búsquedas reales. Revisión aplazada por Manuel. |
| WEB-01 | React independiente, HTTP y CORS. §3.3 | Verificado en catálogo/precios | React, Spring Boot y MySQL arrancados por Manuel; productos y precios visibles. |
| WEB-02 | Interfaz para las funciones y comunicación real. §3.3 | Parcial | Hay catálogo, lista, resultados y buscador. Comparación conectada a POST /api/comparaciones, con verificación automatizada superada y cestas de referencia confirmadas por Manuel en React. Faltan las vistas de gestión, archivos e IA. |
| WEB-03 | Usabilidad, accesibilidad, responsive y estados. §3.3 | Parcial | Existen etiquetas, estados, foco y reglas responsive. Falta inspección completa por teclado y pantallas. |
| SEC-01 | Secretos, validación, archivos, SQL y errores. §5 | Parcial | Variables de entorno, PreparedStatement y gestión de errores presentes. Falta validación de archivos y revisión de seguridad completa. |
| EQU-01 | Equipo, contribuciones individuales y conocimiento global. §1 y §9 | Parcial | Equipo y trabajo compartido conocidos. Preparar aportaciones y porcentaje de participación de cada integrante. |
| DEF-01 | Guion obligatorio, demostración y cambios en directo. §9 | Pendiente | Preparar exposición y ensayar las funciones reales, incluyendo archivos e IA. |
| DEF-02 | Agentes de IA y diapositiva de reflexión. §4 y §9 | Parcial | Uso de agentes acreditado en el trabajo. Reunir herramientas, tareas, revisión, aprendizaje, ventajas y límites. |

## Alcance funcional acordado del supermercado

| ID | Resultado esperado | Estado |
| --- | --- | --- |
| FUN-01 | Consultar catálogo y precios con imágenes y fechas. | Verificado para catálogo y producto 1; ampliar los casos de aceptación. |
| FUN-02 | Preparar cesta con cantidades y presupuesto. | Interfaz implementada; estado en memoria de React. |
| FUN-03 | Comparar el coste real por supermercado desde MySQL. | Verificado con pruebas de servicio, API, MySQL y frontend; cestas de referencia confirmadas por Manuel en React; ver ../specs/001-basket-comparison/validation.md. |
| FUN-04 | Mostrar supermercados por zona. | Implementado con validación externa bloqueada; aplazado por Manuel. |

## Aspectos valorables y límites

Autenticación y roles, panel de administración, controles de consumo de IA, informes, pruebas automatizadas y despliegue son aspectos valorables (§5 y §6). La documentación de API sigue siendo mínima aunque se valore una herramienta específica.

NoSQL queda excluido de los mínimos por la aclaración trasladada por Manuel. La ruta de compra pertenece al alcance inicial del equipo y su continuidad se decidirá al concretar funcionalidades; el PDF admite otros servicios externos útiles.

La guía histórica contiene una entrega prevista para el 25 de noviembre. La fecha vigente y los documentos que se hayan entregado fuera del repositorio están pendientes de confirmar. Ninguna ausencia local demuestra por sí sola que el equipo carezca de ese entregable en otro lugar.
