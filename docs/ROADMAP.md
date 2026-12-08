# Orden de trabajo

Preparado el 8 de diciembre de 2026. Secuencia propuesta a partir del análisis. La fecha de entrega vigente queda pendiente de confirmar.

## Prioridades

Completar el recorrido central y los mínimos académicos. Evaluar las ampliaciones cuando esas funciones tengan evidencia suficiente. Introducir los controles de seguridad necesarios dentro de cada entrega.

| Entrega | Alcance | Condición de cierre | Estado |
| --- | --- | --- | --- |
| 0. Marco y línea base | Requisitos, actuación de agentes, seguridad, calidad y estado real. | Documentos revisados por Manuel y decisiones nuevas ratificadas. | Marco aprobado por Manuel el 8 de diciembre de 2026. |
| 1. Comparación real | FUN-03 y parte de WEB-02. Especificar POST /api/comparaciones, cálculo JDBC, cantidades, presupuesto y precios ausentes; conectar React. | Variar cesta cambia resultados reales; totales contrastados con MySQL; errores controlados y pruebas relevantes. | Implementación y pruebas automatizadas superadas. Manuel confirmó el recorrido en React; revisión independiente pendiente. Ver ../specs/001-basket-comparison/validation.md. |
| 2. Gestión de datos | AD-04, API-01, API-02 y vistas de WEB-02. Productos y precios; tiendas según las operaciones necesarias. | Crear, consultar, editar y eliminar según reglas acordadas; comportamiento coherente con relaciones y permisos. | Pendiente de especificación. |
| 3. Importación de CSV | AD-06 y AD-07 con SEC-01. Formato, DAO de archivos, validación, transacciones y reporte. | Cargar desde React, comprobar persistencia y tratar archivos inválidos, duplicados, reintentos y fallos parciales. | Pendiente de especificación. |
| 4. IA útil | IA-01 con protección de claves y límites de consumo. | Servicio real desde backend, salida validada, utilidad ligada al catálogo y mensajes ante fallos. | Caso funcional y proveedor por acordar. |
| 5. Integración geográfica | EXT-01 y FUN-04. | Prueba real de búsqueda y tratamiento de indisponibilidad. | Aplazado hasta trabajar con el compañero. |
| 6. Entrega académica | E/R, API, evidencias, documentación, aportaciones y defensa. | Matriz revisada, recorridos demostrables y guion ensayado por todos. | Preparación progresiva durante las entregas anteriores. |
| 7. Ampliaciones | Funciones propuestas por Manuel y el equipo. | Cada función con valor, dificultad, dependencias, coste y aceptación evaluados. | Lista por recibir. |

## Decisiones para la siguiente entrega

La siguiente especificación abordará CRUD de productos y precios. Debe proponer y aclarar:

- Identidad del producto y validación de formatos, packs y EAN para evitar asociar precios a productos distintos.
- Operaciones y pantallas de creación, consulta individual, edición y eliminación.
- Tratamiento de productos con observaciones de precio asociadas y conservación de su historial.
- Permisos de gestión según el entorno de exposición y los actores acordados.
- Separación de carga inicial y datos editados para conservar cambios tras reiniciar.
- Contratos, errores y pruebas sobre MySQL y React.

Las reglas aprobadas de comparación se mantienen en ../specs/001-basket-comparison/spec.md. Cualquier decisión nueva del CRUD se presentará antes de implementar.

## Preparación continua

Actualizar la matriz conforme haya evidencia, explicar el código nuevo, registrar aportaciones y comprobar Mac/Windows cuando afecte a la entrega. Documentar defectos y dependencias externas sin presentarlos como funciones terminadas.
