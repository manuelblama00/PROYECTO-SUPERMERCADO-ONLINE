# Guía de estudio y seguimiento: supermercado inteligente

Última actualización: 6 de noviembre de 2026.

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

Estado: configuración del archivo completada. Se añadieron la URL de conexión y las referencias a variables de entorno en `application.properties`. Todavía no se han configurado las credenciales en IntelliJ ni verificado el arranque del backend o una consulta JDBC.

Configuración implementada:

```properties
spring.application.name=backend

spring.datasource.url=jdbc:mysql://127.0.0.1:3306/supermercado_inteligente
spring.datasource.username=${DB_USER}
spring.datasource.password=${DB_PASSWORD}
```

En la configuración de ejecución de IntelliJ se establecerán `DB_USER` y `DB_PASSWORD`. La contraseña no se guardará en el código ni en esta guía. Se propuso `root` para la primera comprobación; posteriormente crearemos un usuario propio de la aplicación.

Comprobaciones pendientes:

1. Arrancar `BackendApplication` con Java 21 y observar `Started BackendApplication`.
2. Ejecutar una consulta real contra MySQL: el mensaje de arranque por sí solo no demuestra que se haya consultado la base.

## 6. Siguientes hitos

1. Diseñar tablas y relaciones, con script SQL y E/R.
2. Crear el primer modelo, DAO JDBC, servicio y controlador.
3. Guardar y consultar un producto desde la API.
4. Conectar React y verificar la persistencia después de reiniciar.
5. Importar precios reales desde CSV.
6. Implementar listas, presupuesto y comparación.
7. Integrar IA y rutas.
8. Verificar el recorrido completo, documentar y ensayar la defensa.

## 7. Cómo estudiar y mantener esta guía

Para cada funcionalidad añadiremos: objetivo, archivos o componentes implicados, flujo de datos, comprobación realizada y errores relevantes con su solución.

Cada integrante debe poder explicar cómo una acción en React llega al controlador, pasa por el servicio y el DAO, modifica MySQL y devuelve una respuesta. Las aportaciones del equipo y el uso de IA se registrarán según el trabajo realmente realizado.

## 8. Preparación para GitHub

Se decidió desarrollar con una base MySQL local por integrante. Se añadieron `database/schema.sql` para crear la base y `README.md` con las instrucciones de configuración en Mac y Windows. Cada equipo usa sus propias variables `DB_USER` y `DB_PASSWORD`.

El `.gitignore` de la raíz excluye configuración de IntelliJ, archivos `.env`, compilaciones y otros archivos locales. El repositorio abarcará toda la carpeta del proyecto, no solamente `backend`, para compartir también SQL, guía y futuro frontend.

Estado: repositorio local creado en la rama `main`, primer commit `e8535bf` («Configuracion inicial del proyecto») y publicación mediante GitHub Desktop confirmada por la interfaz. Repositorio privado: `https://github.com/manuelblama00/PROYECTO-SUPERMERCADO-ONLINE`. El remoto local se llama `origin`.

Secuencia aprendida: `git init -b main` inicia el historial; `git status` consulta cambios; `git add .` prepara archivos; `git diff --cached --stat` resume lo preparado; `git commit` guarda una versión local. Publicar sube el historial a GitHub. GitHub Desktop y la terminal operan sobre el mismo repositorio. El aviso LF/CRLF de `mvnw.cmd` corresponde a los saltos de línea del ejecutable de Windows.

Pendiente: invitar a los compañeros, que acepten y clonen el repositorio. La configuración de ejecución de IntelliJ fue completada por el usuario, pero todavía no se ha recibido el resultado de arranque. Esta actualización de la guía necesitará un nuevo commit y una subida para aparecer en GitHub.
