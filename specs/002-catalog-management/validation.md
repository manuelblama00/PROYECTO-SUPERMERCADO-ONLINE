# Validación de GEST-001

Fecha: 8 de diciembre de 2026. Base local: 076d088, con cambios de esta entrega aún sin nuevo commit. Especificación aprobada por Manuel con «si» antes de implementar. Autoevaluación del autor; revisión independiente por otro integrante pendiente.

## Resultado

Implementación de acceso de administrador, CRUD de productos y observaciones de precio, versiones, auditoría atómica, inicialización que conserva ediciones y pantallas de Gestión. Manuel confirmó «Sí, funciona todo» en el recorrido guiado de React. La integración usa React, Spring Boot, JDBC y MySQL.

82 pruebas backend y 16 frontend superadas. Lint y build de React superados. `git diff --check` superado. No se efectuó push.

## Criterios y evidencia

| Criterio | Evidencia | Resultado y límites |
| --- | --- | --- |
| GEST-01, inicialización | GestionMysqlTests, 10 casos en total para gestión e inicialización. Base nueva, repetición conservando nombre/imagen/precio/múltiplo, interrupción después de confirmar 03, dos arranques concurrentes, base existente y duplicados. | Superado en bases sintéticas. La carga nueva mantiene 20 productos y 56 precios. La existente no recibe muestras. Las identidades duplicadas detienen la migración sin eliminar registros. |
| GEST-02, permisos y sesión | SeguridadTests, 5 casos. BackendApplicationTests, 1 caso con arranque completo y HTTP real. | Público frente a ADMIN, CSRF ausente/inválido, rol insuficiente, acceso incorrecto, configuración ausente, CORS limitado, renovación de identificador y token, salida, cookie HttpOnly/SameSite Lax. |
| GEST-03, productos | GestionControllerTests, 17 casos, más casos MySQL de CRUD, identidad, EAN, versiones y formato. | Crear, consultar, corregir, eliminar sin precios, 400 de versión ausente/malformada, 404, 409 de identidad/versión/formato/relaciones. Dos ediciones concurrentes producen una confirmación y un conflicto. |
| GEST-04, precios e historial | Casos MySQL con inserción, duplicados, corrección, eliminación, referencias ausentes, fecha futura, límites de página y fallo sintético de auditoría. | La auditoría conserva antes/después y sobrevive al borrado. Una inserción, edición o eliminación sin auditoría confirmada revierte sus cambios. |
| GEST-05, React | 7 casos nuevos del cliente, más 9 de comparación existentes. Manuel probó Gestión. | Peticiones con cookie/token/versiones, sin contraseña en URL, 204, errores 401/409/red, sin repetición automática de escrituras y render de acceso. El recorrido interactivo se confirmó manualmente. Inspección completa por teclado, dispositivos y Mac/Windows pendiente. |
| GEST-06, comparación | ComparacionServiceTests 9, ComparacionControllerTests 30, ComparacionMysqlTests 5, más comparación tras CRUD de precios en GestionMysqlTests. | Conserva las cestas aprobadas, fechas, zona y múltiplos. Insertar/corregir/eliminar un precio actualiza el total aplicable y recupera la observación anterior cuando corresponde. |
| GEST-07, entrega | API_GESTION.md, GESTION_CATALOGO.md, SQL 06, README, matriz, roadmap y memoria. | Documentado y probado. Revisión independiente y comprobación del último parche en la instancia de Manuel pendientes. |

GeolocalizacionClientTests añade 5 casos de regresión con servidores HTTP locales simulados. No acredita disponibilidad de los proveedores reales. La búsqueda geográfica continúa aplazada por Manuel.

## Entorno y reproducción

Java 21.0.10, Maven 3.10.0, parent Spring Boot 4.1.2 y Spring Security 7.1.3. Backend completo: `mvn test` desde backend, con DB_USER y DB_PASSWORD en el entorno y COMPARACION_TEST_DB_URL apuntando a un servidor MySQL local y terminando en `/`.

Las pruebas crean y eliminan exclusivamente bases con prefijos super_comparacion_test_, super_gestion_test_ o super_arranque_test_ más un identificador aleatorio. La URL de esas bases se configura por prueba y no es la del catálogo del equipo. No se guardan las credenciales en archivos compartidos. Sin COMPARACION_TEST_DB_URL las pruebas MySQL y el arranque completo se omiten, sin intentar usar la base del equipo.

El arranque completo crea un puerto libre y usa HttpClient real, incluida la cookie de sesión. El resto de pruebas de controlador emplea MockMvc y servicios simulados; las pruebas de DAO utilizan MySQL real. El caso completo comprueba también que una ruta con identificador no numérico conserva 400 y que un producto inexistente conserva 404 a través de los filtros de seguridad.

Frontend, desde frontend: `npm test`, `npm run lint`, `npm run build`. Las pruebas de cliente simulan fetch y renderizan componentes con ReactDOM Server. No sustituyen la comprobación interactiva del navegador.

## Comprobación en el equipo de Manuel

Manuel añadió las variables ADMIN_USER y ADMIN_PASSWORD y confirmó el reinicio. Comprobación posterior de solo lectura: GET /api/gestion/sesion devolvió 200, disponible true y autenticado false; GET /api/productos devolvió 200 con 20 productos, todos con versión.

Manuel confirmó «Sí, funciona todo» al probar acceso en React, crear un producto sintético, añadir y corregir su precio, comprobar el rechazo del borrado del producto mientras tenía precios, eliminar su observación y luego el producto sintético y consultar el registro de cambios.

El control de versiones entre dos pestañas y la conservación tras reinicio tienen prueba automatizada con MySQL; no se atribuye a Manuel una comprobación manual adicional de esos casos.

El parche final 7.1.3 se añadió después del reinicio confirmado inicialmente. Manuel debe recargar Maven y reiniciar una vez más BackendApplication para cargar las bibliotecas finales. Las pruebas automatizadas completas sí se ejecutaron con 7.1.3 y con la migración SQL final.

## Dependencias y revisión de seguridad

Se incorporan el starter Security y spring-security-test, ambos aprobados dentro del alcance. El parent resolvía Spring Security 7.1.2; la consulta de avisos oficiales identificó versiones corregidas en 7.1.3. Se fija ese parche de la misma familia y se repite el conjunto completo de pruebas, sin fallos. Las licencias de los artefactos config, core, crypto, web y test 7.1.3 son Apache 2.0 según sus POM descargados.

La consulta automatizada de OSV no pudo completarse por un error de conexión. Se consultaron las fuentes oficiales de Spring, incluyendo https://spring.io/security/cve-2026-59273/, https://spring.io/security/cve-2026-59329/ y https://spring.io/security/cve-2026-59400/. Esto no equivale a una auditoría exhaustiva de todas las dependencias.

La configuración cubre el uso local aprobado. La exposición pública exige revisar HTTPS, cookies Secure, intentos de acceso, privilegios MySQL, copias de seguridad y demás condiciones de operación. La revisión actual es autoevaluación del autor. El equipo conserva pendiente una revisión independiente de seguridad y reglas críticas.


## Revisión posterior de la protección de borrado

Manuel cuestionó el rechazo del borrado tras crear y editar un producto/precio. Se reabrió la aceptación manual de este punto. En la lectura del catálogo local, el producto «Prueba de gestion» seguía presente con cero precios y la auditoría solo contenía el borrado de su observación de precio. No se encontró un borrado de ese producto en el historial consultado. La FK conserva la regla NO ACTION. La inspección fue de solo lectura.

Se amplió la prueba HTTP de arranque completo en una base sintética para reproducir creación, precio, corrección de precio y nombre e intentos de borrar el producto con precios: ambos intentos reciben 409 y conservan producto y observación. Cambiar formato también recibe 409. Tras quitar el precio expresamente, el borrado del producto sin precios recibe 204. Esta prueba y los 10 casos MySQL de gestión se ejecutaron de nuevo, sin fallos.

Se aclararon los botones de precio y se desactiva el borrado del producto en la interfaz mientras se muestran precios. Se mantiene la defensa del backend para clientes desactualizados. Las 16 pruebas frontend, lint, build y diff --check pasaron de nuevo. La comprobación visual de estas aclaraciones por Manuel queda pendiente; no se presenta la confirmación inicial como prueba definitiva del bloqueo manual.
