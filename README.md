# Supermercado inteligente

Proyecto intermodular de 2.º de DAM. Arranque del backend y consulta JDBC a MySQL confirmados en el Mac del equipo mediante `GET /api/estado/bd`.

## Preparar cada equipo

1. Clonar el repositorio.
2. Instalar Java 21, IntelliJ IDEA y MySQL Server. Workbench permite administrar la base de datos.
3. No hace falta ejecutar los scripts a mano: al arrancar el backend, Spring Boot ejecuta los de `database/` (`schema.sql`, `01_tiendas_y_precios.sql`, `02_imagen_producto.sql` y `03_datos_productos.sql`) y crea la base `supermercado_inteligente` si no existe. Son repetibles y no duplican datos. Para que se ejecuten con el orden correcto, los nuevos scripts de `database/` deben añadirse a `spring.sql.init.*` en `application.properties`.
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

No se incluyen contraseñas, configuración privada de IntelliJ ni archivos compilados. Las integraciones de IA, rutas, importación CSV y frontend React están pendientes.
