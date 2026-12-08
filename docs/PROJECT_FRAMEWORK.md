# Marco de trabajo, seguridad y calidad

Fecha de preparación: 8 de diciembre de 2026.
Estado: marco aprobado por Manuel en el chat el 8 de diciembre de 2026 al responder «vamos a ello» a la solicitud de aprobación. Cada entrega conserva la aprobación de su alcance concreto antes de implementar. Las instrucciones previas del usuario mantienen su vigencia.

## Propósito y autoridad

Completar los mínimos académicos y construir funciones verificables, comprensibles para los tres integrantes. El profesor define los mínimos académicos. Manuel y el equipo deciden el alcance funcional y aprueban las decisiones nuevas. Los permisos técnicos de cada herramienta se aplican además de esa autorización.

Referencia académica revisada: `Proyecto final.pdf`, 12 páginas, disponible en el equipo de Manuel. Sus apartados 3 a 5 contienen los mínimos y el apartado 9 el guion de defensa. La aclaración trasladada por Manuel excluye NoSQL del alcance obligatorio.

Referencia metodológica: Constitución, AGENTS, SECURITY y QUALITY de Property Management Platform. En PMP sus controles están definidos documentalmente y la implementación del producto sigue pendiente. En supermercado se adaptan prácticas de alcance, seguridad, pruebas y evidencia.

## Alcance técnico

React con Vite, Java 21, Spring Boot, MySQL, JDBC y DAO. Conservar controladores, servicios, DTO, modelos y acceso a datos con responsabilidades diferenciadas. Evaluar nuevas dependencias según necesidad, compatibilidad, mantenimiento, licencia, permisos y coste, antes de pedir aprobación.

Las funcionalidades nuevas aportadas por el equipo se priorizarán después de cerrar los mínimos y el recorrido real de comparación. Autenticación y permisos se evaluarán junto con las operaciones de gestión y el entorno de exposición. La geolocalización queda aplazada hasta revisarla con el compañero.

## Flujo por entrega

1. Especificar objetivo, entradas, resultados, errores y criterios de aceptación.
2. Aclarar las decisiones que cambien precios, cantidades, permisos o persistencia.
3. Presentar un plan concreto con archivos afectados, pruebas, dependencias y decisiones propuestas.
4. Obtener aprobación para la implementación dentro de ese alcance. Una autorización existente sigue siendo válida para las acciones que cubre.
5. Implementar y validar la entrega. Conservar evidencia de fallos y pendientes.
6. Explicar el resultado y actualizar el estado. Commit, push, fusión y despliegue necesitan autorización propia.

Cada entrega puede resolverse en una ficha breve. La documentación tendrá una fuente principal por decisión y referencias desde los demás documentos.

## Seguridad aplicable

- Mantener contraseñas y claves en variables de entorno o configuración local excluida de Git. Revisar código, evidencias y cambios antes de compartirlos.
- Validar en el backend formato, tamaños, cantidades, referencias y significado de los datos. Mantener mensajes comprensibles sin detalles internos.
- Mantener PreparedStatement y cierre de recursos. Definir transacciones cuando varios cambios deban confirmarse juntos.
- Verificar los privilegios de MySQL y separar inicialización y administración de las operaciones ordinarias de ejecución cuando se prepare ese entorno.
- Definir autorización para gestión e importación según el alcance aprobado. Comprobar acceso permitido y denegado cuando existan operaciones protegidas.
- Para CSV, acordar formato, tamaño, filas, errores, duplicados, reintentos y política de aceptación antes de implementar. Tratar su contenido como datos no confiables.
- Para IA, conservar la clave en el servidor, limitar entradas y consumo, validar la salida y obtener confirmación para acciones que modifiquen datos. Los precios y totales proceden de MySQL y reglas del backend.
- Para APIs externas, acordar tiempo máximo, reintentos y comportamiento ante errores. Mostrar cuándo el resultado sea antiguo si se reutiliza una caché caducada.
- Antes de exposición pública, revisar autenticación y permisos aplicables, HTTPS, secretos, dependencias y configuración. Las decisiones de alojamiento y consumo de pago requieren aprobación.

Los límites concretos de archivos, cantidades, peticiones, consumo y plazos están pendientes de aprobación en sus entregas. Este documento carece de evidencia de una auditoría exhaustiva de seguridad.

## Integridad de los datos

Definir una identidad de producto que distinga formato, contenido y pack. Conservar fecha, código postal y fuente de cada observación de precio. Acordar qué precio se selecciona cuando existan varias observaciones y cómo se representan ofertas y cantidades mínimas de compra.

Usar BigDecimal y tipos DECIMAL para el cálculo monetario del backend. Especificar redondeo, cantidades y tratamiento de precios ausentes. Separar carga inicial de datos de la edición posterior para conservar las modificaciones del usuario tras un reinicio.

## Calidad y aceptación

Los criterios de cada entrega determinan las comprobaciones necesarias. Priorizar cálculos, errores de importación, persistencia y permisos. Usar pruebas unitarias, integración con MySQL y recorridos de interfaz según el comportamiento que se verifica.

Para dar una entrega por terminada, todos sus criterios deben tener evidencia suficiente. Registrar los estados superado, fallido, bloqueado y no ejecutado. Los ejemplos estáticos o dobles de prueba deben identificarse al presentar sus resultados.

Registrar por ejecución fecha, versión base y cambios locales relevantes, entorno, datos de prueba, comprobación y resultado. Proteger los datos personales y usar datos sintéticos para escenarios de prueba. Los precios públicos recopilados siguen siendo datos de referencia con fecha y fuente.

La cobertura porcentual queda pendiente de una decisión proporcionada al proyecto. El profesor valora pruebas automatizadas y el documento revisado carece de un porcentaje obligatorio. Los umbrales de PMP conservan su ámbito en aquel proyecto.

Para cambios críticos, proponer revisión por otro integrante y separar autoría y revisión. Registrar explícitamente el alcance de cualquier revisión asistida por IA.

## Fuentes del repositorio

- Requisitos y estado académico: `REQUIREMENTS.md`.
- Orden de entregas: `ROADMAP.md`.
- Instrucciones operativas: `../AGENTS.md`.
- Estado para retomar trabajo: `../MEMORY.md`.
- Instalación y navegación: `../README.md`.
- Explicaciones históricas: `../GUIA_DEL_PROYECTO.md` y `../frontend/GUIA_FRONTEND.md`.
