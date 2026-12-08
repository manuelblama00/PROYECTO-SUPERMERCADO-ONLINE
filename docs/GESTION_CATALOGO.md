# Gestión del catálogo y explicación del código

Entrega GEST-001, aprobada por Manuel el 8 de diciembre de 2026. La implementación conserva React, Spring Boot, JDBC, DAO y MySQL. La aceptación manual y la revisión independiente se registran por separado en `../specs/002-catalog-management/validation.md`.

## Preparación en IntelliJ

1. Abrir `backend` de la copia principal y recargar Maven después de actualizar el proyecto. Utilizar Java 21.
2. En Run → Edit Configurations → BackendApplication → Environment variables, conservar `DB_USER` y `DB_PASSWORD`.
3. Añadir `ADMIN_USER` y `ADMIN_PASSWORD` con valores elegidos por el equipo. La contraseña se introduce únicamente en la configuración local. Mantener desmarcado «Store as project file» y comprobar que la configuración privada de IntelliJ está excluida de Git.
4. Iniciar MySQL. Reiniciar BackendApplication y esperar `Started BackendApplication`.
5. Mantener React en ejecución y abrir `http://localhost:5173`. Si cambia `VITE_API_URL`, reiniciar Vite. Usar el mismo nombre de host (`localhost`) en frontend y API para el recorrido local de cookies.
6. Abrir Gestión e iniciar sesión. Si faltan las variables de administrador, se informa de ello y las escrituras permanecen cerradas.

Spring Security se resuelve en 7.1.3, dentro de la familia 7.1 del parent de Spring Boot 4.1.2. Se fija este parche porque 7.1.2 tiene avisos oficiales publicados el 19 de noviembre. Después de recargar Maven, reiniciar el backend para que use las nuevas bibliotecas.

## Recorrido para comprobarlo

1. Crear un producto llamado «Prueba de gestión», marca «Prueba», contenido 100, unidad g, pack 1. EAN e imagen pueden quedar vacíos.
2. Ver que aparece en el catálogo, consultarlo por su identificador y volver a Gestión. Si se usa otra pestaña, pulsar Actualizar catálogo.
3. Corregir su nombre o marca y guardar. Cada cambio incrementa su versión.
4. Añadir una observación sintética para una tienda existente con precio 1, fecha de hoy, CP 41010, múltiplo 1 y fuente `https://example.com/prueba`. Es un dato de prueba que se retirará al terminar.
5. Corregir su precio a 2. La tienda, fecha y zona quedan fijas porque identifican la observación. Comprobar el resultado desde el catálogo y la comparación.
6. Comprobar que «Eliminar producto» está desactivado mientras conserva la observación y que aparece la explicación. «Eliminar precio» afecta solo a la observación de su fila. Un intento directo por API de eliminar el producto con precios debe devolver 409 y mantenerlo. Tampoco admite cambiar contenido, unidad o pack si ya tiene precios.
7. Eliminar solo la observación sintética. Después eliminar solo el producto sintético. Se conservan las entradas de ambos en Ver registro de cambios.
8. Para comprobar un conflicto, abrir la ficha del producto de prueba en dos pestañas antes de eliminarlo. Guardar en una y luego intentar guardar desde la otra. La segunda recibe 409 y pide actualizar.
9. Para comprobar conservación, hacer una edición en el producto sintético, reiniciar el backend y verificar que continúa. Después retirar los datos sintéticos conforme a los pasos anteriores.
10. Cerrar sesión. La gestión requiere un nuevo acceso; el catálogo y la comparación continúan siendo públicos.

Las pruebas automatizadas crean sus propias bases sintéticas y no necesitan insertar estos datos en el catálogo del equipo. El recorrido manual permite comprobar además las interacciones reales del navegador.

## Cómo funciona el código

### Del formulario a MySQL

`frontend/src/pages/Gestion.jsx` presenta los formularios y sus estados de carga, error y éxito. `frontend/src/api/gestion.js` reúne las peticiones, envía la cookie con `credentials: include` y solicita un token CSRF vigente antes de cada escritura. No guarda contraseñas ni tokens en localStorage.

El filtro configurado en `SeguridadConfig` comprueba la sesión y el rol ADMIN antes de ejecutar el controlador. CSRF comprueba que una escritura incorpora el token que corresponde a esa sesión. La contraseña se utiliza en el acceso, se limpia del formulario y se compara con su representación BCrypt mantenida por Spring en el servidor. Al acceder cambia el identificador de sesión y se renueva el token; al salir se invalida la sesión. La caducidad por inactividad es de 30 minutos.

`GestionController` recibe la ruta, valida el DTO mediante `@Valid` y obtiene el usuario del contexto autenticado. El nombre del usuario que se registra nunca procede del cuerpo enviado por el navegador. `ProductoGestionRequest` y `PrecioGestionRequest` definen los tipos y límites admitidos. Los campos enteros usan `EnteroJsonDeserializer` para rechazar números fraccionarios o cadenas sin truncarlos.

`GestionService` aplica las reglas que no son simples formatos, como el límite de fecha de consulta en Europe/Madrid y la lectura de la versión de `If-Match`. `GestionDao` prepara las consultas con JDBC y transforma las filas en objetos. Los valores del usuario se pasan con marcadores `?`, no concatenándolos al SQL.

### Una edición y su historial son una operación

El DAO abre una conexión y desactiva la confirmación automática. Bloquea el producto antes de cambiarlo o tocar sus precios, comprueba la versión y sus relaciones, escribe el cambio e inserta su auditoría utilizando la misma conexión. Solo entonces hace `commit`. Si algo falla, ejecuta `rollback` para conservar el estado anterior.

Por ejemplo, al corregir un precio de 1 a 2 se guardan el valor anterior y el posterior en `cambio_catalogo`. Si esa inserción de historial falla, también se revierte la corrección del precio. Una prueba real de MySQL fuerza precisamente ese fallo y comprueba la reversión.

### Evitar que un compañero borre el trabajo de otro

Cada producto y precio tiene una columna `version`, que empieza en 0. Un formulario conserva la versión que leyó. Al guardar, el DAO compara esa versión con la actual bajo bloqueo de fila. Si coinciden, aplica el cambio e incrementa la versión. Si otro usuario ya guardó antes, devuelve 409 y conserva su trabajo. Para eliminar se exige la versión en `If-Match`, por ejemplo `"2"`.

La clave única natural de producto agrupa nombre, marca, contenido, unidad y pack. El EAN opcional conserva su propia clave única. Las observaciones de precio mantienen su clave de producto, tienda, fecha y CP. Estas restricciones también impiden duplicados cuando llegan dos peticiones a la vez.

### Por qué un producto con precios no se elimina directamente

Las observaciones describen un formato concreto. Cambiar un bote de 360 g por uno de 700 g haría que sus precios anteriores representaran otro producto. Por eso se permite corregir su nombre, marca, EAN o imagen, pero el formato exige un producto nuevo si existen precios. La clave foránea conserva las relaciones y no elimina precios en cascada.

Una observación sí puede eliminarse de forma expresa y queda registrada. La comparación volverá a usar el precio anterior más reciente de esa zona, si existe, o indicará ausencia de precio. La auditoría no tiene una clave foránea al registro eliminado y sobrevive a su borrado.

### Conservar los cambios al reiniciar

`CatalogoInicializador` sustituye la carga repetida de datos de cada arranque. Obtiene un bloqueo MySQL asociado a la base, prepara la estructura y consulta `inicializacion_catalogo`. Registra primero si la base estaba vacía o ya tenía productos.

En una base vacía, aplica 03 y 04 como muestra y registra cada script terminado. Si se interrumpe entre la carga y su registro, la repetición idempotente permite continuar. En una base existente omite esas cargas. La compatibilidad 05 y la estructura 06 se registran una sola vez. Las operaciones estructurales admiten repetición tras una interrupción; un conflicto de identidades deja los productos conservados y detiene el arranque para que se resuelva.

La confirmación de los scripts de muestra precede a su marca de terminación. Esa repetición se utiliza durante la inicialización, antes de habilitar el uso normal, y no después de completar la fase. Dos arranques concurrentes se serializan mediante `GET_LOCK`. No se añade una biblioteca de migraciones.

`database/06_gestion.sql` añade las versiones, la clave de identidad y la tabla de historial. Los scripts de muestra no deben lanzarse manualmente sobre un catálogo editado, porque sus sentencias actualizan valores existentes.

### Refresco de React

App conserva el catálogo montado al abrir Gestión para mantener la cesta. Una modificación incrementa una revisión, refresca los productos, cierra las consultas de precio antiguas y retira referencias a productos eliminados. La comparación anterior queda señalada como pendiente de recalcular. Otra pestaña puede pulsar Actualizar catálogo. Un 401 en gestión limpia el acceso y devuelve al formulario de sesión.

## Seguridad y límites de esta entrega

La configuración aplica autenticación en el backend, CSRF, cookie HttpOnly, SameSite Lax, validación de datos y URLs, consultas parametrizadas y respuestas sin detalles internos de MySQL. Las fuentes e imágenes se enlazan mediante HTTP/HTTPS y las URLs nuevas no admiten credenciales incrustadas. El backend no descarga esas URLs.

Se usa una cuenta de administrador local. Compartirla identifica esa cuenta, no a cada persona. No hay registro de usuarios, recuperación de contraseñas ni proveedor de identidad externo. La exposición pública requiere concretar HTTPS, cookies Secure, límites de acceso, cuenta MySQL con privilegios mínimos, copias de seguridad y revisión independiente. La política y el objetivo de esta entrega son el uso local acordado.

Se comprobó la licencia Apache 2.0 de los artefactos Spring Security usados. Una consulta automatizada de OSV no pudo completarse por un error de conexión; se revisaron avisos oficiales de Spring y se aplicó 7.1.3. Esta revisión concreta no constituye una auditoría exhaustiva de todas las dependencias.

Avisos oficiales consultados el 8 de diciembre de 2026, con versión corregida 7.1.3:

- https://spring.io/security/cve-2026-59273/
- https://spring.io/security/cve-2026-59329/
- https://spring.io/security/cve-2026-59400/

La aplicación usa el flujo servlet con formulario y sesión. No incorpora los flujos ELRequestMatcher, autenticación reactiva ni OAuth2 descritos en esos tres avisos. Se aplica el parche de la misma familia y se verifica su compatibilidad mediante el conjunto completo de pruebas.
