# Supermercado inteligente

Proyecto intermodular de 2.º de DAM. Arranque del backend y consulta JDBC a MySQL confirmados en el Mac del equipo mediante `GET /api/estado/bd`.

## Preparar cada equipo

1. Clonar el repositorio.
2. Instalar Java 21, IntelliJ IDEA y MySQL Server. Workbench permite administrar la base de datos.
3. El backend prepara la estructura con `CatalogoInicializador` y los scripts de `database/`. Registra las operaciones en `inicializacion_catalogo` y serializa dos arranques concurrentes con un bloqueo MySQL. Una base vacía recibe la muestra una sola vez; una base con productos conserva su catálogo. Las ediciones posteriores permanecen al reiniciar. Los scripts 03 y 04 son cargas iniciales y no deben ejecutarse manualmente sobre datos editados. Las nuevas migraciones se registran en el coordinador, sin añadirlas a `spring.sql.init.*`.
4. Abrir la carpeta `backend` en IntelliJ como proyecto Maven.
5. Seleccionar Java 21 como SDK del proyecto, nivel del lenguaje sin Preview y JDK de importación y ejecución de Maven.
6. Si la importación falla con `ArtifactHandlerManager`, seleccionar el Maven 3 incluido en IntelliJ («Bundled (Maven 3)») y recargar los proyectos Maven. El wrapper apunta actualmente a Maven 3.10.0; su funcionamiento por terminal y en Windows está pendiente de comprobar.
7. Crear una configuración de ejecución Application para `com.supermercado.backend.BackendApplication`, con el módulo del backend y Java 21.
8. Añadir las variables de entorno `DB_USER` y `DB_PASSWORD` con el usuario y contraseña del MySQL de ese equipo. Para habilitar Gestión, añadir también `ADMIN_USER` y `ADMIN_PASSWORD` elegidos por el equipo. Si faltan, las consultas públicas funcionan y la gestión queda cerrada. No guardar ni compartir estas credenciales en el repositorio. Mantener desmarcado «Store as project file».
9. Iniciar MySQL y ejecutar la aplicación. Buscar `Started BackendApplication`; la comprobación de una consulta real será un paso posterior.

La conexión apunta a `127.0.0.1:3306/supermercado_inteligente`. Cada integrante tiene su propia base local: GitHub comparte archivos, no sincroniza los cambios de los datos entre servidores.

## Organización

- `backend/`: API Spring Boot con JDBC, MySQL Driver y Validation.
- `database/`: scripts SQL compartidos.
- `GUIA_DEL_PROYECTO.md`: decisiones, pasos y explicaciones para estudiar.

No se incluyen contraseñas, configuración privada de IntelliJ ni archivos compilados.

## Estado revisado el 8 de diciembre de 2026

El catálogo React y la consulta de precios están conectados a Spring Boot y MySQL. Hay 20 productos con imágenes. La comparación de cestas está implementada mediante POST /api/comparaciones y React utiliza la API real. Se han verificado reglas, contrato HTTP y selección de precios con MySQL en bases aisladas; la API del equipo también devuelve los totales y errores esperados tras el reinicio confirmado por Manuel. Manuel confirmó en React ambas cestas de referencia, el aviso de resultados desactualizados y las fechas y fuentes. El CRUD de productos y precios está implementado con sesión de administrador, CSRF, versiones e historial. Sus pruebas automatizadas están superadas y Manuel confirmó el recorrido principal de Gestión en React. La revisión independiente sigue pendiente. La importación CSV está implementada con revisión, confirmación, DAO de archivos y transacción; Manuel confirmó su revisión, carga y detección de repetición en React. El asistente de ahorro con IA gratuita está implementado; su generación real y el recorrido principal en React están confirmados. Ver docs/ASISTENTE_IA.md. La búsqueda geográfica tiene implementación y fallos actuales de proveedores externos; su revisión está aplazada.

El inicio registra las cargas terminadas y conserva las ediciones. La [guía de gestión](docs/GESTION_CATALOGO.md) explica el recorrido y el código, y la [referencia de API](docs/API_GESTION.md) recoge sus contratos.

## Marco y continuidad

El marco adaptado de PMP fue aprobado por Manuel el 8 de diciembre de 2026. La [especificación de comparación real](specs/001-basket-comparison/spec.md) también está aprobada. Su [informe de validación](specs/001-basket-comparison/validation.md) identifica resultados y pendientes.

- [Marco de trabajo, seguridad y calidad](docs/PROJECT_FRAMEWORK.md).
- [Requisitos y evidencias](docs/REQUIREMENTS.md).
- [Orden de trabajo](docs/ROADMAP.md).
- [Instrucciones de agentes](AGENTS.md).
- [Memoria técnica compartida del equipo](MEMORY.md).
- [Guía del frontend](frontend/GUIA_FRONTEND.md).

El calendario histórico de GUIA_DEL_PROYECTO.md necesita revisión. La fecha de entrega vigente está pendiente de confirmar.

## Probar la comparación

1. Reiniciar BackendApplication desde IntelliJ. En su primera aplicación se ejecuta 05_condiciones_compra.sql, que añade el múltiplo de compra y registra la condición conocida de Font Vella en El Corte Inglés.
2. Mantener React en ejecución y abrir el catálogo. Añadir 1 Nocilla, 2 Saimaza y 1 Font Vella, con código postal 41010 y presupuesto de 12 euros.
3. Pulsar Comparar. Se esperan Mercadona 11,62 €, DIA 13,10 € y una incidencia de múltiplos de seis en El Corte Inglés.
4. Cambiar Font Vella a 6 unidades y volver a comparar. Se esperan 15,47 €, 16,75 € y 21,01 € respectivamente.
5. Abrir Ver precios y fuentes para consultar la fecha y procedencia. En Red, comprobar POST /api/comparaciones con respuesta 200.

La muestra contiene precios de noviembre de 2026. La cesta se conserva mientras permanece abierta la página. Otro código postal sin datos produce cestas incompletas.

## Comprobaciones de comparación

- Backend, desde backend con Java 21 y Maven disponible: `mvn -Dtest=ComparacionServiceTests,ComparacionControllerTests,GeolocalizacionClientTests test`.
- Integración MySQL: añadir ComparacionMysqlTests a la selección anterior y definir COMPARACION_TEST_DB_URL con una URL de servidor local terminada en `/`, además de DB_USER y DB_PASSWORD. La cuenta necesita crear y eliminar bases de prueba. Cada caso usa exclusivamente una base de nombre super_comparacion_test_ seguida de un identificador aleatorio y la elimina al terminar. Mantener las credenciales fuera de los archivos compartidos.
- Frontend, desde frontend: `node --test tests/comparacion.test.js`, `npm run lint` y `npm run build`.

`BackendApplicationTests` ahora inicia la aplicación completa en un puerto libre y una base sintética, con acceso, cookie HttpOnly, rotación y cierre de sesión mediante HTTP real. Se ejecuta cuando está definido `COMPARACION_TEST_DB_URL`, como las otras pruebas MySQL. `mvn test` ejecuta el conjunto completo; sin esa variable las pruebas de integración MySQL se omiten, sin acceder a la base del equipo. Las bases se crean con prefijos `super_comparacion_test_`, `super_gestion_test_` o `super_arranque_test_` y un identificador aleatorio, y se eliminan al terminar.

Frontend, desde `frontend`: `npm test`, `npm run lint` y `npm run build`. El informe de esta entrega figura en [validación de gestión](specs/002-catalog-management/validation.md).


## Importar CSV

En Gestión, usar Importar productos y precios → Descargar plantilla → elegir archivo CSV UTF-8 → Revisar archivo → Confirmar importación. Máximo 1 MiB y 1.000 filas. Una fila inválida o un conflicto impide cargar el conjunto. Se conservan las correcciones existentes y un archivo ya confirmado devuelve su recibo sin duplicar datos.

Recargar Maven y reiniciar BackendApplication tras incorporar esta entrega. Se mantienen las variables actuales de MySQL y administrador. La migración 07 crea los recibos y se registra una sola vez. No se requieren nuevas cuentas ni claves.

- [Guía de importación y explicación del código](docs/IMPORTACION_CSV.md).
- [Plantilla CSV](specs/003-csv-import/plantilla.csv).
- [Ejemplo sintético para pruebas](specs/003-csv-import/ejemplo_sintetico.csv).
- [Especificación aprobada](specs/003-csv-import/spec.md).
- [Validación y pendientes](specs/003-csv-import/validation.md).

El ejemplo sintético añade un producto con dos precios de prueba; no son consultas verificadas a supermercados. Las pruebas nuevas de integración usan bases temporales con prefijo super_csv_test_ e identificador aleatorio, que se eliminan al terminar. Mantener COMPARACION_TEST_DB_URL y las credenciales de pruebas en el entorno.

## Asistente gratuito de ahorro

La cesta incluye una propuesta de ahorro con OpenRouter gratuito, imprescindible por producto, consentimiento y confirmación. Requiere sesión de Gestión y `OPENROUTER_API_KEY` solo en el backend. Sin clave, la comparación habitual continúa disponible. No hay nuevas dependencias. Configuración, explicación del código, límites y prueba real pendiente en [docs/ASISTENTE_IA.md](docs/ASISTENTE_IA.md).
