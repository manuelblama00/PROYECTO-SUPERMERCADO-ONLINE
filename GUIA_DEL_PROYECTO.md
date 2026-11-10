# Guía de estudio y seguimiento: supermercado inteligente

Última actualización: 10 de noviembre de 2026.

Este documento recoge de forma resumida las decisiones, los pasos realizados, su finalidad y las comprobaciones. Se actualizará durante el desarrollo. Los pasos propuestos no se marcarán como completados hasta verificarlos. No se incluirán contraseñas ni claves privadas.

## 1. Objetivo y alcance

Aplicación web para preparar una lista semanal, indicar presupuesto y ubicación, comparar precios y mostrar una propuesta de compra y su recorrido.

- Equipo: tres integrantes con conocimientos básicos. Un Mac y dos equipos Windows.
- Entrega: 25 de noviembre de 2026. Objetivo de versión funcional: 20 de noviembre; días 21–24 para correcciones y defensa.
- Primera muestra: Mercadona y DIA en Sevilla, con unos 20 productos comparables.
- Los precios serán reales, recogidos manualmente e importados desde CSV; también se permitirá editarlos desde la web.
- Cada precio debe conservar fuente, fecha y código postal. Se distinguirán productos idénticos de alternativas equivalentes.
- Supuesto acordado: los precios online se consideran iguales a los físicos para este proyecto. Es un supuesto, no una coincidencia verificada; se indicará en la aplicación.
- Se integrará una API de IA generativa para interpretar listas y explicar alternativas del catálogo, y otra API para calcular y mostrar rutas. Los proveedores todavía no están elegidos.
- La actualización automática de precios, los pagos y el reparto real quedan fuera de la primera entrega.

## 2. Requisitos académicos que debemos cubrir

| Área | Requisitos principales |
| --- | --- |
| Acceso a Datos | MySQL normalizado, diagrama E/R, script SQL, JDBC, PreparedStatement, CRUD, DAO de base de datos y DAO de archivos. |
| Archivos | Subida, validación y procesamiento real de CSV; no basta con almacenar el archivo. |
| Servicios | Spring Boot, API REST, separación por capas, validaciones, errores y documentación de la API. |
| Integraciones | IA generativa desde el backend y al menos otro servicio externo adicional. Clave propia del grupo. |
| Web | React independiente del backend; comunicación HTTP mediante REST, CORS, formularios y estados de carga y error. |
| Seguridad | Credenciales fuera del código, validación de datos y archivos, consultas parametrizadas y errores sin información interna. |
| Defensa | Seguir el guion del PDF, demostrar funcionamiento, explicar y modificar código; registrar aportaciones individuales y reflexionar sobre el uso de agentes de IA. |

Pendiente de aclarar con el profesor: el objetivo introductorio menciona NoSQL, pero los mínimos no concretan una implementación.

## 3. Arquitectura prevista

```text
React → API REST de Spring Boot → servicios de negocio → DAO JDBC → MySQL
                                      ├─ DAO de archivos CSV
                                      ├─ API de IA generativa
                                      └─ API de rutas
```

- Frontend: pantallas y acciones del usuario.
- Controladores: reciben peticiones HTTP y devuelven respuestas.
- Servicios: aplican reglas de comparación, presupuesto e importación.
- DAO: encapsulan el acceso a datos o archivos.
- MySQL: conserva la información entre ejecuciones.

La IA propondrá o explicará; los precios y totales procederán de los datos almacenados y de cálculos del backend.

## 4. Pasos realizados

### Paso 1. Comprobar las herramientas

Se verificó la disponibilidad de Java 21.0.10 de Microsoft, Node.js, npm y Git en el Mac. El sistema también tiene otras versiones de Java; el proyecto se configuró expresamente con Java 21. Node.js 25.2.1 está instalado; la unificación de la versión de Node entre los tres equipos sigue pendiente.

Se confirmó mediante Workbench que MySQL responde en `127.0.0.1:3306`, con usuario `root@localhost`. La consulta utilizada fue:

```sql
SELECT VERSION() AS version_mysql,
       CURRENT_USER() AS usuario,
       @@port AS puerto;
```

Para qué sirve: comprobar el servidor, el usuario autenticado y el puerto antes de conectar Java.

### Paso 2. Crear una base de datos independiente

Se ejecutó y verificó:

```sql
CREATE DATABASE IF NOT EXISTS supermercado_inteligente
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE supermercado_inteligente;
SELECT DATABASE() AS base_de_datos;
```

Resultado confirmado: `supermercado_inteligente`.

Conceptos: el servidor MySQL contiene varias bases independientes; Workbench las muestra como «Schemas». `CREATE DATABASE` crea una base y `USE` la selecciona para las siguientes consultas de esa sesión. No se crearon tablas en este paso. Si no aparece en el panel, actualizar con «Refresh All».

### Paso 3. Generar y abrir el backend

Se generó el proyecto en Spring Initializr (`https://start.spring.io/`), se descomprimió y se abrió la carpeta `backend` en IntelliJ.

Configuración comprobada en los archivos:

- Java 21, Maven y Spring Boot 4.1.2.
- Grupo: `com.supermercado`; artefacto: `backend`.
- Paquete: `com.supermercado.backend`.
- Dependencias: Spring Web, JDBC API, MySQL Driver y Validation.

Archivos relevantes:

| Archivo | Función |
| --- | --- |
| `backend/pom.xml` | Versiones, dependencias y configuración de construcción. |
| `backend/src/main/java/com/supermercado/backend/BackendApplication.java` | Punto de entrada de Spring Boot. |
| `backend/src/main/resources/application.properties` | Configuración de la aplicación. |
| `backend/mvnw` y `backend/mvnw.cmd` | Ejecutar la versión de Maven definida por el proyecto en Mac y Windows. |
| `backend/.mvn/wrapper/maven-wrapper.properties` | Define la distribución de Maven del wrapper. |

Importar un proyecto con Maven descarga y reconoce sus bibliotecas; no equivale a iniciar la aplicación.

### Paso 4. Configurar Java 21 y resolver la importación de Maven

Al abrir el proyecto apareció el error `Guice/MissingImplementation: No implementation for ArtifactHandlerManager was bound`. Spring aparecía en rojo porque no se habían importado sus bibliotecas.

Se configuró:

1. Project Structure → Project → SDK: Microsoft OpenJDK 21.0.10.
2. Language level: 21, sin Preview.
3. Settings → Build Tools → Maven → Importing → JDK for importer: Project JDK 21.
4. Maven → Runner → JRE: Project JDK 21.

El error persistió. Se comprobó que el wrapper del proyecto apunta a Maven 3.10.0. Se cambió Settings → Build Tools → Maven → Maven home path a «Bundled (Maven 3)» y se ejecutó «Reload All Maven Projects».

Resultado: el usuario confirmó que ya no hay errores. El cambio resolvió la importación en este IntelliJ; no se ha demostrado la causa interna exacta del fallo.

Importante para el equipo: IntelliJ utiliza ahora su Maven incluido, pero el wrapper del proyecto sigue apuntando a 3.10.0. Debemos comprobar y unificar la ejecución por terminal y en Windows antes de compartir instrucciones definitivas.

## 5. Próximo paso: conectar Spring Boot con MySQL

Estado: archivo configurado, arranque confirmado mediante captura de IntelliJ (Java 21.0.10 y Tomcat en el puerto 8080) y consulta JDBC confirmada por el usuario mediante el endpoint de estado.

Configuración implementada:

```properties
spring.application.name=backend

spring.datasource.url=jdbc:mysql://127.0.0.1:3306/supermercado_inteligente
spring.datasource.username=${DB_USER}
spring.datasource.password=${DB_PASSWORD}
```

En la configuración de ejecución de IntelliJ se establecerán `DB_USER` y `DB_PASSWORD`. La contraseña no se guardará en el código ni en esta guía. Se propuso `root` para la primera comprobación; posteriormente crearemos un usuario propio de la aplicación.

Comprobaciones:

1. Arranque de `BackendApplication` con Java 21 confirmado.
2. Consulta real confirmada: `/api/estado/bd` devolvió `{"baseDeDatos":"conectada","estado":"OK"}`.

### Comprobación JDBC implementada

Se añadieron `dao/ConexionDao.java` y `controller/EstadoController.java` dentro del paquete `com.supermercado.backend`.

Flujo: navegador → `GET /api/estado/bd` → controlador → DAO → MySQL. El DAO recibe un `DataSource` configurado por Spring y ejecuta `SELECT 1` con `PreparedStatement`. La consulta no modifica datos. El bloque try-with-resources cierra automáticamente resultado, consulta y conexión (devolviéndola al pool).

El controlador devuelve HTTP 200 con `{"estado":"OK","baseDeDatos":"conectada"}` si la consulta funciona, o HTTP 503 con un mensaje genérico si no está disponible. No devuelve detalles internos del error. Esta comprobación técnica no contiene reglas de negocio; los futuros CRUD incorporarán una capa de servicios.

Verificación realizada por el usuario: reinició la aplicación y abrió `http://localhost:8080/api/estado/bd`, obteniendo la respuesta correcta. Esto verifica que la aplicación compiló y ejecutó la consulta con las credenciales configuradas.

### Primera tabla: producto

Se añadió a `database/schema.sql` la tabla `producto`. Creación confirmada mediante capturas de `SHOW TABLES` y `DESCRIBE`: aparecen sus siete columnas. Incluye identificador autoincremental, nombre (incluida la variedad), marca, contenido por envase, unidad (`g`, `ml` o `ud`), número de envases y EAN opcional y único. El EAN es texto para conservar posibles ceros iniciales. BIGINT es un entero de 64 bits, equivalente a long en Java; AUTO_INCREMENT genera el identificador y PRIMARY KEY lo hace único y no nulo.

Normalización de formatos: 1 litro se registra como 1000 ml; 1 kg como 1000 g. Un pack de seis botellas de un litro tiene contenido 1000, unidad ml y unidades_pack 6. Las restricciones CHECK impiden contenidos y tamaños de pack no positivos y unidades no admitidas. DECIMAL representa cantidades con precisión decimal.

El precio no pertenece a esta tabla: un mismo producto puede tener distintos precios según supermercado y fecha. Esos datos se modelarán por separado. No se han introducido productos ficticios.

Para comprobar la creación: ejecutar el script actualizado completo y después `SHOW TABLES FROM supermercado_inteligente;` y `DESCRIBE supermercado_inteligente.producto;`. `IF NOT EXISTS` permite repetir la creación sin borrar tablas; no modifica la estructura de una tabla ya existente.

## 6. Siguientes hitos

### Consulta de productos implementada

Se implementó `GET /api/productos`, la primera operación de lectura del CRUD. Después se añadió `POST /api/productos` para crear. Modificar, eliminar y consultar por identificador todavía están pendientes.

| Componente | Responsabilidad |
| --- | --- |
| `model/Producto.java` | Record Java con los siete campos del producto. BigDecimal representa contenido sin los errores de aproximación de los tipos de coma flotante. |
| `controller/ProductoController.java` | Recibe GET y devuelve la lista como JSON. |
| `service/ProductoService.java` | Punto de entrada a la lógica de negocio; por ahora delega la lectura al DAO. |
| `dao/ProductoDao.java` | Consulta MySQL con JDBC y PreparedStatement y transforma cada fila en Producto. |
| `controller/ApiExceptionHandler.java` | Gestiona SQLException centralmente: responde 503 sin detalles internos y registra únicamente SQLState y código del error. |

Flujo: navegador → controlador → servicio → DAO → MySQL → lista de productos → JSON. Spring inyecta las dependencias mediante los constructores. `@RestController`, `@Service` y `@Repository` identifican sus funciones. El DAO cierra automáticamente todos los recursos con try-with-resources. La consulta está ordenada por id y no modifica datos; se devolverá `[]` cuando la tabla esté vacía. No se usan datos simulados.

El código compiló con Java 21 y Maven 3.9.11 (`BUILD SUCCESS`). El 7 de noviembre, Manuel confirmó que `GET /api/productos` devolvió en la lista el producto real dado de alta en MySQL.

1. Diseñar tablas y relaciones, con script SQL y E/R.
2. Crear el primer modelo, DAO JDBC, servicio y controlador.
3. Guardar y consultar un producto desde la API.
4. Conectar React y verificar la persistencia después de reiniciar.
5. Importar precios reales desde CSV.
6. Implementar listas, presupuesto y comparación.
7. Integrar IA y rutas.
8. Verificar el recorrido completo, documentar y ensayar la defensa.

## 7. Cómo estudiar y mantener esta guía

### Conceptos Java y JDBC explicados

- `record`: tipo de clase para representar datos. Genera constructor, métodos de lectura (por ejemplo `nombre()`, sin prefijo get), equals, hashCode y toString. Sus componentes no se pueden reasignar y no tiene setters. Esto no impide actualizar una fila SQL: se puede construir otro objeto con los nuevos valores.
- `DataSource`: interfaz que proporciona conexiones. Spring configura su implementación con la URL y las credenciales e inyecta el objeto en el constructor del DAO. Habitualmente las conexiones se gestionan con un pool; al cerrarlas vuelven al pool.
- `ResultSet`: resultado JDBC de una consulta. En nuestro código aparece como `var resultado = consulta.executeQuery()`: Java deduce el tipo ResultSet al compilar. El cursor comienza antes de la primera fila; `next()` avanza y devuelve false al terminar. Los métodos getLong, getString o getBigDecimal leen las columnas de la fila actual.
- `var`: inferencia del tipo de una variable local, no un tipo dinámico.

### Creación de productos implementada

Endpoint: `POST /api/productos`. Recibe JSON, lo valida y devuelve HTTP 201 con el producto y su identificador generado. No se han insertado datos de ejemplo.

Nuevo archivo: `dto/CrearProductoRequest.java`. Un DTO es el objeto de datos de entrada de la API: no incluye id, porque MySQL lo genera. Su constructor elimina espacios exteriores y convierte EAN vacío en null. `@Valid` activa las restricciones: nombre y marca obligatorios y con longitud máxima, contenido positivo compatible con DECIMAL(10,3), unidad g/ml/ud y número de envases positivo. El EAN es opcional; si se facilita, se comprueba su formato de 8 o 13 dígitos (no su dígito de control).

Flujo: controlador → servicio (convierte entrada a Producto) → DAO. El INSERT utiliza seis marcadores `?` y métodos setString/setBigDecimal/setInt: los datos no se concatenan al SQL. `executeUpdate()` ejecuta la inserción y `getGeneratedKeys()` obtiene el id AUTO_INCREMENT. Se cierran conexión, consulta y resultado con try-with-resources.

Errores centralizados: 400 para datos inválidos o JSON incorrecto, 409 para EAN duplicado (restricción UNIQUE de MySQL) y 503 para otros fallos SQL. Una lista vacía sigue siendo una respuesta válida de GET.

El 7 de noviembre se probó `POST /api/productos` desde Postman con un bote de Nocilla original de 360 g. La API respondió `201 Created` y devolvió el producto con el identificador `1` generado por MySQL. Después se comprobó que `GET /api/productos` incluía el mismo registro.

El 7 de noviembre, Manuel repitió el `POST /api/productos` con `contenido: -1`. La API devolvió `400 Bad Request`. El `GET /api/productos` posterior devolvió solo la Nocilla original, lo que confirmó que la petición inválida no creó otro producto.

Queda por comprobar que el producto sigue disponible tras reiniciar y que un EAN duplicado devuelve `409`.

Para cada funcionalidad añadiremos: objetivo, archivos o componentes implicados, flujo de datos, comprobación realizada y errores relevantes con su solución.

Cada integrante debe poder explicar cómo una acción en React llega al controlador, pasa por el servicio y el DAO, modifica MySQL y devuelve una respuesta. Las aportaciones del equipo y el uso de IA se registrarán según el trabajo realmente realizado.

## 8. Preparación para GitHub

Se decidió desarrollar con una base MySQL local por integrante. Se añadieron `database/schema.sql` para crear la base y `README.md` con las instrucciones de configuración en Mac y Windows. Cada equipo usa sus propias variables `DB_USER` y `DB_PASSWORD`.

El `.gitignore` de la raíz excluye configuración de IntelliJ, archivos `.env`, compilaciones y otros archivos locales. El repositorio abarcará toda la carpeta del proyecto, no solamente `backend`, para compartir también SQL, guía y futuro frontend.

Estado: repositorio local creado en la rama `main`, primer commit `e8535bf` («Configuracion inicial del proyecto») y publicación mediante GitHub Desktop confirmada por la interfaz. Repositorio privado: `https://github.com/manuelblama00/PROYECTO-SUPERMERCADO-ONLINE`. El remoto local se llama `origin`.

Secuencia aprendida: `git init -b main` inicia el historial; `git status` consulta cambios; `git add .` prepara archivos; `git diff --cached --stat` resume lo preparado; `git commit` guarda una versión local. Publicar sube el historial a GitHub. GitHub Desktop y la terminal operan sobre el mismo repositorio. El aviso LF/CRLF de `mvnw.cmd` corresponde a los saltos de línea del ejecutable de Windows.

El usuario confirmó el push de la actualización de la guía. Pendiente de confirmar: invitaciones y clonación por los compañeros. Posteriormente se verificaron arranque y conexión JDBC. Los nuevos cambios de código, SQL y documentación necesitan su propio commit y push.

### Acceso de React a la API durante el desarrollo

Se incorporó la configuración CORS aportada por el compañero 3 en `config/CorsConfig.java`. Spring permite por defecto que React en `http://localhost:5173` lea respuestas de las rutas `/api/**` en el backend del puerto 8080. Los puertos distintos constituyen orígenes distintos. La variable `FRONTEND_URL` permite indicar otro origen si cambia el puerto del frontend. Para verificar la integración, reiniciar Spring Boot y comprobar que el catálogo carga desde React.

El 7 de noviembre, Manuel probó el catálogo desde una copia de trabajo separada de la rama `frontend/catalogo` (commit `332201a`). Arrancó Vite en esa copia y utilizó el backend del proyecto original y su MySQL local. El navegador mostró un producto en el catálogo, la Nocilla original de 360 g que se había creado con Postman. La prueba confirmó el recorrido completo de alta en MySQL y consulta desde React.

## 9. Tiendas y precios en MySQL (hito del 10 de noviembre)

Objetivo: preparar en MySQL los precios de la Nocilla original de 360 g en Mercadona y DIA, para que se puedan consultar después desde la API. Trabajo en la rama `database/precios`, creada con `git checkout -b database/precios`.

### Tablas nuevas

Se añadieron a `database/schema.sql`, después de `producto`, con `CREATE TABLE IF NOT EXISTS`:

| Tabla | Columnas y restricciones |
|---|---|
| `tienda` | `id` (BIGINT, AUTO_INCREMENT, clave primaria) y `nombre` (VARCHAR(100), NOT NULL, UNIQUE). Para este hito, cada tienda representa una cadena online. |
| `precio_producto` | `id`, `producto_id` y `tienda_id` (claves foráneas a `producto.id` y `tienda.id`), `precio` DECIMAL(8,2) con `CHECK (precio > 0)`, `fecha_consulta` DATE, `codigo_postal` CHAR(5) y `fuente_url` VARCHAR(500). Todas NOT NULL. |

Además, `UNIQUE (producto_id, tienda_id, fecha_consulta, codigo_postal)` evita guardar dos veces la misma observación del mismo día.

Comprobación realizada: tras ejecutar `schema.sql` desde IntelliJ, `SHOW TABLES` mostró `precio_producto`, `producto` y `tienda`.

Conceptos:
- **Clave foránea (`FOREIGN KEY`)**: obliga a que `producto_id` y `tienda_id` apunten a filas que existen. Por eso `precio_producto` va después de `producto` y `tienda` en el script.
- **`CHECK (precio > 0)`**: MySQL rechaza precios cero o negativos. Solo se aplica desde MySQL 8.0.16.
- **`UNIQUE` compuesto**: la combinación de las cuatro columnas no puede repetirse, aunque cada columna por separado sí pueda.
- **`DECIMAL(8,2)`**: precio exacto con dos decimales. No se usan `float` ni `double`, que aproximan.

### Datos de prueba

Archivo nuevo: `database/datos_prueba_precios.sql`. Contiene las dos observaciones de la Nocilla original de 360 g, consultadas el 06/11/2026 para el código postal 41010:

| Tienda | Precio | Enlace |
|---|---|---|
| Mercadona | 2.95 | `https://tienda.mercadona.es/product/16264/crema-cacao-con-avellanas-nocilla-original-bote` |
| DIA | 3.99 | `https://www.dia.es/chocolates-y-golosinas/cremas-de-cacao-y-de-untar/p/101751` |

En SQL los importes llevan punto decimal (`2.95`, `3.99`) y la fecha se escribe `2026-11-06`.

Decisiones sobre las fuentes:
- Los enlaces proceden del PDF `POSIBLES_PRODUCTOS.pdf`. Al saltar de línea, el PDF cortaba las URL y se perdía algún guion; se repusieron y deben abrirse en el navegador para confirmar que llevan a la Nocilla. Lo que identifica cada producto es el número final (`16264` en Mercadona y `101751` en DIA).
- El enlace de DIA incluía parámetros de seguimiento (`_gl`, `gclid`...) que se eliminaron, porque no forman parte de la dirección del producto.
- Se mantiene el supuesto acordado: los precios online se consideran iguales a los físicos para este proyecto. Es un supuesto, no una coincidencia verificada.

Cómo está escrito el script:
- `INSERT IGNORE INTO tienda ...` crea Mercadona y DIA y no falla si ya existen, gracias al `UNIQUE` del nombre.
- Cada precio usa `INSERT INTO precio_producto ... SELECT ... FROM producto JOIN tienda ...`: el producto se busca por nombre, marca y formato (`nombre`, `marca`, `contenido = 360`, `unidad_medida = 'g'`, `unidades_pack = 1`). No se escribe ningún `id` a mano, porque cada integrante tiene un `id` distinto en su MySQL local.
- `ON DUPLICATE KEY UPDATE` hace el script repetible: si la observación ya existe, actualiza el precio y la fuente en vez de duplicarla. Tras ejecutarlo dos veces debe seguir habiendo 2 filas.
- Si el producto no existe, el `SELECT` no devuelve filas, no se inserta nada y tampoco aparece ningún error.

### Incidencias y cómo se resolvieron

1. **La consulta de verificación devolvió 0 filas.** `SELECT ... WHERE marca LIKE '%Nocilla%'` también devolvió 0: la Nocilla no existía en el MySQL local de este equipo. En la guía consta el alta con Postman, pero cada integrante tiene su propia base, así que hubo que crearla otra vez con `POST /api/productos`.
2. **El `POST` devolvió 503.** El backend estaba en marcha, pero no conectaba con MySQL. El registro mostró `SQLState: 28000, código: 1045`, que significa acceso denegado: el usuario o la contraseña no llegaban a la aplicación.
3. **Causa:** la configuración de ejecución de `BackendApplication` no tenía `DB_USER` ni `DB_PASSWORD`. No se comparten por el repositorio (el README indica dejar desmarcado «Store as project file»), así que cada copia debe configurarlas. En IntelliJ el campo no se ve por defecto: se activa en **Modify options → Environment variables**.
4. **Solución:** se añadieron las variables y se reinició la aplicación (se leen solo al arrancar). Después de reiniciar, el endpoint de estado y el `POST` respondieron correctamente.

Los datos del `POST` fueron: `nombre` «Crema de cacao con avellanas original», `marca` «Nocilla», `contenido` 360, `unidadMedida` «g», `unidadesPack` 1 y sin EAN (opcional, y el PDF no lo incluye).

### Cómo se ejecutan los scripts sin cliente `mysql`

El comando `mysql` no estaba en el PATH de Windows. En su lugar se usó la conexión del panel **Database** de IntelliJ: con el archivo `.sql` abierto, **Ctrl+Shift+F10** lo ejecuta contra `supermercado_inteligente@localhost`, y las consultas sueltas se lanzan desde una **Query Console** con **Ctrl+Enter**.

### Consulta de verificación

```sql
USE supermercado_inteligente;
SELECT t.nombre, pp.precio, pp.fecha_consulta, pp.codigo_postal
FROM precio_producto pp
JOIN tienda t ON t.id = pp.tienda_id
JOIN producto p ON p.id = pp.producto_id
WHERE p.nombre = 'Crema de cacao con avellanas original'
  AND p.marca = 'Nocilla' AND p.contenido = 360
  AND p.unidad_medida = 'g' AND p.unidades_pack = 1
ORDER BY pp.precio;
```

Resultado esperado: Mercadona 2.95 y DIA 3.99, ambos con fecha 2026-11-06 y código postal 41010.

### Estado

Confirmado el 10 de noviembre:
- Rama `database/precios` creada.
- `schema.sql` con las tablas `tienda` y `precio_producto` ejecutado (`SHOW TABLES` muestra `precio_producto`, `producto` y `tienda`).
- `datos_prueba_precios.sql` creado con las URL del PDF y ejecutado.
- Nocilla dada de alta en el MySQL local mediante `POST /api/productos` tras corregir las credenciales; la búsqueda por marca encuentra una sola ficha.
- La consulta de verificación devuelve las dos filas esperadas: Mercadona 2.95 y DIA 3.99, con fecha 2026-11-06 y código postal 41010. Al repetir el script el total sigue siendo 2 filas en `precio_producto`.
- Los dos enlaces de la hoja de fuentes se abren y llevan a la Nocilla.
- Commit y push de la rama `database/precios` con `database/schema.sql` y `database/datos_prueba_precios.sql`. Se evita `git add .` para no subir configuración local de `.idea`.

Entregado a Manuel: la hoja con las fuentes (`Fuentes_precios_Nocilla.xlsx`: tienda, precio, fecha, código postal y enlace de cada observación) y la captura de la consulta con las dos filas.
