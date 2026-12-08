# Estado para retomar el proyecto

Última actualización: 8 de diciembre de 2026.

## Copia y versión

- Repositorio principal: `raíz del repositorio`.
- Base Git: `6c81340`, rama main y remoto del equipo. Las consultas previas de Git mostraron main alineada con la referencia local origin/main. Esta afirmación carece de una nueva consulta de red a GitHub.
- Cambios locales previos a esta fase: corrección en GeolocalizacionClient y cinco pruebas de recuperación de Overpass. Se incluyen junto con la comparación y el marco en el commit local autorizado por Manuel.
- Existe una copia histórica distinta en una ubicación local anterior. La implementación actual se revisa en la carpeta principal indicada.

## Evidencia del 8 de diciembre

- Manuel inició MySQL, Spring Boot y React; confirmó catálogo y precios visibles.
- Comprobación HTTP de análisis: GET /api/estado/bd devolvió 200 y conexión correcta; GET /api/productos devolvió 200 con 20 productos y 20 imágenes.
- GET /api/productos/1/precios devolvió 200 con Mercadona 2,95, DIA 3,99 y El Corte Inglés 4,09, con sus fechas de noviembre.
- En el análisis inicial, GET /api/productos/1 y POST /api/comparaciones devolvieron 404 y la comparación usaba un ejemplo fijo. La comparación se implementó posteriormente y su estado actual figura abajo; la ficha individual de producto sigue pendiente.
- La corrección local de Overpass compiló con Java 21 y superó cinco pruebas locales de recuperación. Los servidores simulados acreditan ese comportamiento; la búsqueda real sigue fallando por disponibilidad de proveedores.
- La revisión académica fue de código, documentos y consultas puntuales. Auditoría exhaustiva de seguridad, accesibilidad completa y pruebas de todos los recorridos siguen pendientes.

## Acuerdos y preferencias

- Manuel autoriza lecturas y quiere aprobar modificaciones nuevas fuera del alcance previamente autorizado. Explicar el código para aprendizaje y defensa.
- Manuel prefiere iniciar los servicios manualmente con ayuda.
- La búsqueda geográfica queda aplazada hasta trabajar con el compañero.
- NoSQL queda fuera de los mínimos por la aclaración trasladada por Manuel.
- Se empieza por requisitos, marco de actuación, seguridad y mínimos. Las ampliaciones se evaluarán al final de esa secuencia.

## Fase actual

Manuel aprobó el marco de trabajo el 8 de diciembre de 2026 con «vamos a ello» tras la solicitud de aprobación. Fuentes principales en docs/PROJECT_FRAMEWORK.md, docs/REQUIREMENTS.md y docs/ROADMAP.md. Se preparó specs/001-basket-comparison/spec.md con reglas, contrato, plan y criterios de aceptación. Manuel aprobó la especificación con «apruebo». Backend, SQL y React de comparación implementados, con verificación automatizada superada; recorrido de las cestas de referencia confirmado por Manuel en React con «coincide».

## Autorización de continuidad

Manuel autorizó guardar el trabajo validado mediante commit local y continuar con el siguiente bloque. La preparación de su especificación está autorizada. Las decisiones nuevas sobre permisos, eliminación e historial se presentan antes de implementar. El envío a GitHub conserva su autorización separada.

## Siguiente trabajo

Comparación real verificada en los recorridos de referencia. Proponer la especificación de CRUD de productos y precios, conforme a docs/ROADMAP.md. Su implementación requiere aprobación de ese alcance concreto. La revisión independiente de comparación por otro integrante sigue pendiente.

## Evidencia de implementación de COMP-001

- 49 pruebas backend superadas, incluidas 5 con MySQL real en bases sintéticas aisladas y 5 de regresión de Overpass.
- 9 pruebas frontend superadas con renderizado de componentes y comunicación de API simulada; lint y build superados.
- Migración 05 probada con repetición e integridad en bases sintéticas. Manuel reinició el backend principal y el endpoint activo ya devuelve las condiciones de compra esperadas.
- React envía la cesta real, valida límites y zona y muestra condiciones, precios y fuentes.
- API real comprobada con cestas de una y seis botellas, otra zona sin precios, cantidad fraccionaria (400) e identificador inexistente (404).
- Manuel confirmó «coincide» a la comprobación en React de ambas cestas, aviso de resultados desactualizados y fechas/fuentes. La revisión de código de esta entrega es autoevaluación del autor; revisión independiente pendiente.


Confirmar fecha de entrega vigente y si el equipo tiene E/R u otros entregables fuera del repositorio. Mantener credenciales y datos personales fuera de esta memoria.
