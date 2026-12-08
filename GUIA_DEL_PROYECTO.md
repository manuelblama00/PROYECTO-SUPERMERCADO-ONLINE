# Guía de estudio y seguimiento: supermercado inteligente

Última actualización: 13 de noviembre de 2026.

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

## 9. Consulta de precios por producto

El 11 de noviembre, Manuel ejecutó `schema.sql` y `datos_prueba_precios.sql` de la rama `database/precios`. Workbench mostró las dos observaciones asociadas al producto 1, Nocilla original de 360 g. Los importes fueron 2,95 € en Mercadona y 3,99 € en DIA, consultados el 6 de noviembre de 2026 para el código postal 41010.

Se implementó `GET /api/productos/{id}/precios`. `ProductoController` obtiene el identificador con `@PathVariable` y llama a `ProductoService`, que delega en `ProductoDao`. El DAO pasa el identificador a un `PreparedStatement` y consulta las tablas `producto`, `precio_producto` y `tienda`. La consulta ordena las observaciones por precio ascendente.

El `LEFT JOIN` conserva una fila del producto aunque todavía no tenga precios. Si el DAO encuentra esa fila sin observación, devuelve una lista vacía. Si la consulta no devuelve ninguna fila, el producto no existe y el DAO devuelve `Optional.empty()`. `ResponseEntity.of` traduce esos casos a `200 OK` con `[]` y `404 Not Found`, respectivamente.

`PrecioProductoResponse` define los tres campos del JSON. Usa `String` para `supermercado`, `BigDecimal` para `precio` y `LocalDate` para `fechaConsulta`. Spring serializa la fecha en formato ISO `AAAA-MM-DD`.

La compilación con Java 21 y Maven 3.9.11 terminó correctamente. El 11 de noviembre, Manuel arrancó el backend y confirmó en Postman que `GET /api/productos/1/precios` devolvió `200 OK` con estos dos precios de la Nocilla de 360 g:

| Supermercado | Precio | Fecha de consulta |
| --- | ---: | --- |
| Mercadona | 2,95 € | `2026-11-06` |
| DIA | 3,99 € | `2026-11-06` |

Quedan por probar en Postman la respuesta `200 OK` con `[]` para un producto existente sin precios y el `404 Not Found` para un identificador inexistente. La prueba del botón «Ver precios» en React también queda pendiente.

## 10. Supermercados cercanos por código postal (API externa de geolocalización)

Objetivo: el cliente escribe su código postal y la web le muestra los Mercadona y DIA de la zona, ordenados por distancia. Cumple el requisito de integrar un servicio externo desde el backend.

### Cambio de proveedor: de OpenStreetMap a Google Maps

La primera versión usaba OpenStreetMap (Nominatim y Overpass), gratuito y sin clave. El 13 de noviembre de 2026 los registros del backend mostraron errores 502 y tiempos de espera agotados al consultar Overpass; con un servidor principal y dos de respaldo agotando el tiempo, no se podía depender de él. Se decidió usar Google Maps como proveedor. OpenStreetMap sigue disponible en el código como alternativa (`geolocalizacion.proveedor=osm`).

### Decisiones

| Decisión | Elegido | Motivo |
| --- | --- | --- |
| Proveedor | Google Maps: Geocoding API (código postal → coordenadas) y Places API (New), Text Search (tiendas cerca de un punto) | Más fiable que los servidores públicos de OpenStreetMap, que fallaban por saturación. |
| Clave | Variable de entorno `GOOGLE_MAPS_API_KEY`, leída desde `application.properties` | La clave es un secreto: no se escribe en el código, en la guía ni en Git. Se configura en IntelliJ igual que `DB_USER` y `DB_PASSWORD`. |
| Cuenta | Proyecto de Google Cloud con la facturación activada, con Geocoding API y Places API (New) habilitadas; la clave se restringe a esas dos APIs | Google exige facturación aunque haya una cuota gratuita; hay que consultar los precios vigentes. |
| Quién llama | Solo el backend | El navegador nunca contacta con las APIs de búsqueda: así la clave no sale del servidor y se centralizan la caché y los errores. |
| Cadenas | Mercadona y DIA, identificadas por el nombre del lugar que devuelve Google («Mercadona», «Supermercados DIA», «Dia», «Día»...) | Son las dos de la primera muestra de precios. |
| Radio | 1, 3, 5 o 10 km (3 km por defecto) | El centro de un código postal es aproximado; con un selector el usuario amplía la búsqueda si no sale nada. |
| Caché | En memoria: coordenadas 24 h y resultados 1 h | Reduce las llamadas repetidas y, por tanto, el coste. |
| Enlace «Ver en el mapa» | Abre Google Maps con un marcador en las coordenadas de la tienda | Coherencia con el proveedor elegido. Es un enlace normal (`https://www.google.com/maps/search/?api=1&query=lat,lng`) y no consume cuota. |

### Archivos

| Archivo | Responsabilidad |
| --- | --- |
| `client/GeolocalizacionClient.java` | Llama a Google (Geocoding y Places Text Search) con `HttpClient` y tiempos máximos, y convierte el JSON en objetos del proyecto. Conserva también el código de OpenStreetMap. Reintenta con espera creciente ante errores pasajeros (502, 503, 504 y fallos de red) y, con OpenStreetMap, prueba servidores Overpass de respaldo. Es el equivalente a un DAO, pero de una API externa. |
| `service/SupermercadoService.java` | Valida el código postal (01000–52999) y el radio (500–10000 m), usa la caché, calcula la distancia en línea recta (Haversine), descarta las tiendas fuera del radio, ordena y deja como máximo las 5 más cercanas de cada cadena. Si el proveedor falla y existe un resultado antiguo de la misma búsqueda, lo devuelve en lugar de un error. |
| `controller/SupermercadoController.java` | `GET /api/supermercados/cercanos?codigoPostal=41010&radio=3000`. |
| `exception/GeolocalizacionException.java` | Error previsto con su estado HTTP y un mensaje seguro. `ApiExceptionHandler` lo convierte en JSON `{ "mensaje": ... }`. |
| `model/Coordenadas.java`, `model/Supermercado.java`, `dto/SupermercadosCercanosResponse.java`, `dto/SupermercadoCercanoResponse.java` | Datos que viajan entre capas y hacia el frontend. |
| `resources/application.properties` | `geolocalizacion.proveedor` (`google` u `osm`), `geolocalizacion.google-api-key` (toma el valor de `GOOGLE_MAPS_API_KEY`), `geolocalizacion.intentos-por-servidor` y los servidores de respaldo de Overpass. |
| `frontend/src/api/supermercados.js` | Única función que pide la búsqueda al backend y extrae el mensaje de error. |
| `frontend/src/components/BuscadorSupermercados.jsx` y `.css` | Formulario (código postal y distancia), estados cargando / error / sin resultados / lista, y enlace «Ver en el mapa» a Google Maps. |
| `frontend/src/utils/formato.js` | Nueva función `formatearDistancia` (850 → «850 m», 1234 → «1,2 km»). |

### Flujo de datos

```text
BuscadorSupermercados.jsx (envío del formulario)
  → buscarSupermercadosCercanos()          src/api/supermercados.js
  → GET /api/supermercados/cercanos?codigoPostal=41010&radio=3000
  → SupermercadoController → SupermercadoService (valida, caché)
  → GeolocalizacionClient
      → Google Geocoding API: 41010 → latitud, longitud, nombre de la zona
      → Google Places API (Text Search): «Mercadona» y «Supermercados DIA» cerca de ese punto
  ← el servicio descarta las tiendas fuera del radio, ordena y limita
  ← JSON: { codigoPostal, zona, radioMetros, supermercados: [{ cadena, nombre, direccion, distanciaMetros, latitud, longitud }] }
  → React agrupa por cadena y pinta la lista
```

Detalle de Places API: la búsqueda envía un círculo de «sesgo» (`locationBias`), que favorece los resultados cercanos pero no los limita a ese radio. Por eso el servicio filtra después por distancia. La petición indica con `X-Goog-FieldMask` los únicos campos que se piden (id, nombre, dirección y ubicación), que es también la forma de no pedir ni pagar datos innecesarios.

### Errores y seguridad

| Caso | Respuesta |
| --- | --- |
| Código postal o radio inválidos | 400 con mensaje claro |
| Código postal que el proveedor no conoce | 404 |
| Proveedor caído, lento, con clave rechazada o con respuesta incorrecta | 502 con mensaje genérico; el detalle (servicio, host, estado) solo va al registro del servidor, sin URL, clave ni cuerpo |
| Código postal válido pero sin tiendas | 200 con lista vacía (no es un error) |

Google Geocoding responde con HTTP 200 incluso cuando hay un error; el resultado real viene en el campo `status` (por ejemplo `REQUEST_DENIED` si la clave es incorrecta, la API no está habilitada o falta la facturación). El backend lo registra y devuelve un 502 genérico al cliente.

El código postal se valida con una expresión regular antes de usarse. Las consultas a Places las construye el servidor con textos fijos y números propios, sin texto del usuario, así que no hay inyección. La clave viaja solo del backend a Google y nunca se registra.

### Comprobaciones

Realizadas el 13 de noviembre de 2026 en un entorno sin acceso a Google, a OpenStreetMap ni a Maven Central:
- El cliente se ejecutó contra un servidor local que imita a Google: geocodificación correcta, código postal sin resultados, clave rechazada (`REQUEST_DENIED`), búsqueda con las dos cadenas, descarte de nombres que no son de la cadena («Diagonal Bar») y eliminación de duplicados entre las dos búsquedas. También se comprobó que la petición envía la clave y los campos solicitados.
- Se probó la tolerancia a fallos del cliente (reintentos ante 502 y cambio a un servidor de respaldo) contra un servidor local que devolvía 502.
- No se probaron los casos de 429 ni de tiempo de espera agotado.
- El cambio del enlace «Ver en el mapa» no se abrió en un navegador.

## Gestión de catálogo aprobada el 8 de diciembre de 2026

Las secciones anteriores conservan la evolución histórica. El contrato actual de alta, edición y eliminación exige sesión ADMIN y CSRF y utiliza ProductoGestionRequest y PrecioGestionRequest. El catálogo y la comparación permanecen públicos. La ficha individual de producto incluye versión y ETag. La carga inicial ahora registra operaciones y conserva las ediciones al reiniciar.

La explicación del código y el recorrido de prueba están en [docs/GESTION_CATALOGO.md](docs/GESTION_CATALOGO.md). Los métodos, campos, permisos, estados y errores están en [docs/API_GESTION.md](docs/API_GESTION.md). La evidencia y los pendientes se conservan en [specs/002-catalog-management/validation.md](specs/002-catalog-management/validation.md).


## Importación CSV aprobada el 8 de diciembre de 2026

Se implementó CSV-001 para el DAO de archivos y la subida, validación y procesamiento real del proyecto. El archivo pasa por ArchivoCsvDao, ImportacionCsvService e ImportacionCsvDao; cada capa conserva su responsabilidad. La revisión no escribe y la confirmación agrupa altas, auditoría y recibo en una transacción JDBC. Las observaciones existentes diferentes se corrigen mediante Gestión y un archivo repetido no restaura valores anteriores.

La guía de uso y la explicación del código están en [docs/IMPORTACION_CSV.md](docs/IMPORTACION_CSV.md). Las evidencias, la confirmación de Manuel en React y los límites se registran en [specs/003-csv-import/validation.md](specs/003-csv-import/validation.md).
