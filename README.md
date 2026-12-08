# Supermercado inteligente

Proyecto intermodular de 2.º de DAM. Arranque del backend y consulta JDBC a MySQL confirmados en el Mac del equipo mediante `GET /api/estado/bd`.

## Preparar cada equipo

1. Clonar el repositorio.
2. Instalar Java 21, IntelliJ IDEA y MySQL Server. Workbench permite administrar la base de datos.
3. No hace falta ejecutar los scripts a mano: al arrancar el backend, Spring Boot ejecuta los de `database/` (`schema.sql`, `01_tiendas_y_precios.sql`, `02_imagen_producto.sql`, `03_datos_productos.sql`, `04_precios_el_corte_ingles.sql` y `05_condiciones_compra.sql`) y crea la base `supermercado_inteligente` si no existe. Son repetibles y no duplican datos. Para que se ejecuten con el orden correcto, los nuevos scripts de `database/` deben añadirse a `spring.sql.init.*` en `application.properties`.
4. Abrir la carpeta `backend` en IntelliJ como proyecto Maven.
5. Seleccionar Java 21 como SDK del proyecto, nivel del lenguaje sin Preview y JDK de importación y ejecución de Maven.
6. Si la importación falla con `ArtifactHandlerManager`, seleccionar el Maven 3 incluido en IntelliJ («Bundled (Maven 3)») y recargar los proyectos Maven. El wrapper apunta actualmente a Maven 3.10.0; su funcionamiento por terminal y en Windows está pendiente de comprobar.
7. Crear una configuración de ejecución Application para `com.supermercado.backend.BackendApplication`, con el módulo del backend y Java 21.
8. Añadir las variables de entorno `DB_USER` y `DB_PASSWORD` con el usuario y contraseña del MySQL de ese equipo. No guardar ni compartir estas credenciales en el repositorio. Mantener desmarcado «Store as project file».
9. Iniciar MySQL y ejecutar la aplicación. Buscar `Started BackendApplication`; la comprobación de una consulta real será un paso posterior.

La conexión apunta a `127.0.0.1:3306/supermercado_inteligente`. Cada integrante tiene su propia base local: GitHub comparte archivos, no sincroniza los cambios de los datos entre servidores.

## Organización

- `backend/`: API Spring Boot con JDBC, MySQL Driver y Validation.
- `database/`: scripts SQL compartidos.
- `GUIA_DEL_PROYECTO.md`: decisiones, pasos y explicaciones para estudiar.

No se incluyen contraseñas, configuración privada de IntelliJ ni archivos compilados.

## Estado revisado el 8 de diciembre de 2026

El catálogo React y la consulta de precios están conectados a Spring Boot y MySQL. Hay 20 productos con imágenes. La comparación de cestas está implementada mediante POST /api/comparaciones y React utiliza la API real. Se han verificado reglas, contrato HTTP y selección de precios con MySQL en bases aisladas; la API del equipo también devuelve los totales y errores esperados tras el reinicio confirmado por Manuel. Manuel confirmó en React ambas cestas de referencia, el aviso de resultados desactualizados y las fechas y fuentes. La importación CSV, la IA del producto y el CRUD completo siguen pendientes. La búsqueda geográfica tiene implementación y fallos actuales de proveedores externos; su revisión está aplazada.

Los scripts de carga se ejecutan en cada arranque y actualizan algunos datos existentes. La futura gestión de precios debe concretar cómo conservar las ediciones del usuario.

## Marco y continuidad

El marco adaptado de PMP fue aprobado por Manuel el 8 de diciembre de 2026. La [especificación de comparación real](specs/001-basket-comparison/spec.md) también está aprobada. Su [informe de validación](specs/001-basket-comparison/validation.md) identifica resultados y pendientes.

- [Marco de trabajo, seguridad y calidad](docs/PROJECT_FRAMEWORK.md).
- [Requisitos y evidencias](docs/REQUIREMENTS.md).
- [Orden de trabajo](docs/ROADMAP.md).
- [Instrucciones de agentes](AGENTS.md).
- [Estado para retomar el trabajo](MEMORY.md).
- [Guía del frontend](frontend/GUIA_FRONTEND.md).

El calendario histórico de GUIA_DEL_PROYECTO.md necesita revisión. La fecha de entrega vigente está pendiente de confirmar.

## Probar la comparación

1. Reiniciar BackendApplication desde IntelliJ. Al arrancar se ejecuta 05_condiciones_compra.sql, que añade el múltiplo de compra y registra la condición conocida de Font Vella en El Corte Inglés.
2. Mantener React en ejecución y abrir el catálogo. Añadir 1 Nocilla, 2 Saimaza y 1 Font Vella, con código postal 41010 y presupuesto de 12 euros.
3. Pulsar Comparar. Se esperan Mercadona 11,62 €, DIA 13,10 € y una incidencia de múltiplos de seis en El Corte Inglés.
4. Cambiar Font Vella a 6 unidades y volver a comparar. Se esperan 15,47 €, 16,75 € y 21,01 € respectivamente.
5. Abrir Ver precios y fuentes para consultar la fecha y procedencia. En Red, comprobar POST /api/comparaciones con respuesta 200.

La muestra contiene precios de noviembre de 2026. La cesta se conserva mientras permanece abierta la página. Otro código postal sin datos produce cestas incompletas.

## Comprobaciones de comparación

- Backend, desde backend con Java 21 y Maven disponible: `mvn -Dtest=ComparacionServiceTests,ComparacionControllerTests,GeolocalizacionClientTests test`.
- Integración MySQL: añadir ComparacionMysqlTests a la selección anterior y definir COMPARACION_TEST_DB_URL con una URL de servidor local terminada en `/`, además de DB_USER y DB_PASSWORD. La cuenta necesita crear y eliminar bases de prueba. Cada caso usa exclusivamente una base de nombre super_comparacion_test_ seguida de un identificador aleatorio y la elimina al terminar. Mantener las credenciales fuera de los archivos compartidos.
- Frontend, desde frontend: `node --test tests/comparacion.test.js`, `npm run lint` y `npm run build`.

La prueba original BackendApplicationTests inicia el contexto completo y necesita la configuración de base de datos. El conjunto ejecutado para esta entrega se detalla en el informe de validación.
