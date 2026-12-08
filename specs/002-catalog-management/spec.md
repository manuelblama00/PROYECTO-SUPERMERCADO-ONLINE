# Gestión de productos y precios

Identificador: GEST-001.
Fecha: 8 de diciembre de 2026.
Base: commit local 076d088, comparación real validada en React por Manuel.
Estado: aprobado por Manuel con «si» el 8 de diciembre de 2026. Implementado, con pruebas automatizadas superadas y recorrido principal de React confirmado por Manuel. Ver validation.md para límites y revisión pendiente.
Requisitos: AD-01, AD-04, API-01, API-02, API-03, WEB-02 y SEC-01 de ../../docs/REQUIREMENTS.md.

## 1. Resultado esperado

Un administrador gestiona productos y sus observaciones de precio desde React. Puede crear, consultar, corregir y eliminar conforme a las relaciones existentes. Los cambios se reflejan en catálogo y comparación y se conservan tras reiniciar. Cada cambio deja un registro que permite conocer la información anterior y posterior.

El catálogo, la consulta de precios y la comparación permanecen disponibles para visitantes. Se mantiene la arquitectura React, Spring Boot, JDBC y MySQL.

## 2. Decisiones propuestas

### Acceso a gestión

Añadir Spring Security y una pantalla de acceso a Gestión. Se propone un administrador configurado mediante ADMIN_USER y ADMIN_PASSWORD fuera de Git. El usuario se mantiene en memoria del servidor; la contraseña se codifica con el mecanismo de Spring Security. Un único usuario compartido permite atribuir cambios a esa cuenta, pero carece de atribución individual entre quienes compartan la contraseña.

La sesión se conserva en una cookie HttpOnly gestionada por Spring. React conserva únicamente su estado de sesión y el token CSRF en memoria. Tras el acceso se renueva la sesión y se obtiene el token vigente; al salir se invalida la sesión. La expiración propuesta es de 30 minutos de inactividad. Cuando falten las credenciales de administrador, la gestión permanece cerrada y las consultas públicas continúan funcionando.

Las operaciones de escritura, incluida la creación existente de productos, requieren rol ADMIN. El backend aplica los permisos y la protección CSRF de gestión, acceso y salida. La comparación pública es una consulta sin escrituras y conserva su contrato de acceso público. La configuración de CORS admite credenciales exclusivamente para los orígenes expresamente configurados.

El objetivo de esta entrega es el uso local del equipo. La exposición pública requiere concretar HTTPS, límites ante intentos de acceso, configuración de cookies y revisión de seguridad. Las pruebas cubrirán sesión válida, credenciales incorrectas, ausencia de sesión, CSRF ausente o inválido y cierre de sesión.

### Productos e identidad

Mantener nombre, marca, contenido, unidad de medida, unidades por pack, EAN opcional e imagen opcional. Aplicar las restricciones existentes y validar una imagen como URL HTTP o HTTPS de hasta 500 caracteres. La imagen se enlaza; la subida y procesamiento de archivos pertenece a la entrega CSV.

Añadir una versión entera para evitar sobrescribir cambios concurrentes. La interfaz envía la versión que recibió al editar o eliminar; una versión antigua produce 409 y exige actualizar los datos visibles.

Dos productos con el mismo EAN producen 409. Para evitar confundir formatos sin EAN, se propone una identidad adicional formada por nombre, marca, contenido, unidad y pack, con comparación coherente con la base. Antes de crear la restricción se comprobarán los datos existentes. Una coincidencia conflictiva se comunica para decidir su resolución, conservando los registros originales.

Si un producto ya tiene precios, los cambios de contenido, unidad y pack se rechazan con 409. Un formato diferente se representa mediante otro producto. Las correcciones de nombre, marca, EAN e imagen se permiten si cumplen las restricciones y quedan registradas.

### Precios y fechas

Cada observación tiene producto, tienda, precio, fecha de consulta, código postal, fuente y múltiplo de compra. El formulario utiliza las tiendas existentes y el producto seleccionado. El precio admite de 0,01 a 999.999,99 euros y dos decimales; el múltiplo de compra admite de 1 a 999 unidades. Aplicar la validación del código postal ya utilizada y una fuente HTTP o HTTPS de hasta 500 caracteres.

La fecha de consulta representa cuándo se observó el precio y debe ser igual o anterior a hoy en Europe/Madrid. El identificador de producto y tienda debe existir. Una combinación repetida de producto, tienda, fecha y zona produce 409.

Corregir una observación modifica precio, fuente o múltiplo. Cambiar el producto, la tienda, la zona o la fecha exige crear otra observación y, si la anterior era incorrecta, eliminarla expresamente. Así las correcciones conservan un significado comprobable. Añadir una observación de otra fecha mantiene la anterior disponible en el historial y la comparación selecciona la más reciente conforme a COMP-001.

### Eliminación e historial

Un producto sin observaciones de precio puede eliminarse, con confirmación en la interfaz y comprobación de su versión. Un producto con precios devuelve 409 y conserva sus relaciones. Se propone mantener la restricción de clave foránea y evitar eliminaciones en cascada.

El administrador puede eliminar una observación concreta después de confirmar. La observación sale del conjunto usado para comparar. Antes de confirmar el borrado se conserva su contenido en un registro de cambios de gestión. El borrado y ese registro se confirman juntos mediante transacción. Si queda otra observación válida de la zona, la comparación usa la anterior más reciente; si falta, muestra precio ausente.

El registro conserva entidad, identificador, acción, usuario autenticado, instante y valores anteriores y posteriores pertinentes. Se conserva aunque el registro de catálogo se elimine. Su consulta requiere sesión de administrador y queda fuera de las respuestas públicas. Ninguna clave o contraseña se guarda en ese registro.

### Inicialización y conservación de ediciones

Los scripts actuales 03, 04 y parte de 05 actualizan datos en cada inicio. Antes de habilitar edición, se debe sustituir ese comportamiento por una inicialización controlada que registre las operaciones aplicadas.

Propuesta: mantener scripts estructurales repetibles, incorporar un registro de inicialización por operación y ejecutar la carga de catálogo de ejemplo una vez cuando la base esté vacía. Para una base existente con productos, conservar sus datos y aplicar únicamente las actualizaciones de estructura y compatibilidad aún pendientes. La condición inicial de Font Vella se registra una vez; las ediciones posteriores permanecen.

El plan detallado deberá concretar el bloqueo ante dos arranques concurrentes y la recuperación de una inicialización parcial. Usar JDBC y las herramientas existentes. Si hiciera falta una biblioteca adicional de migraciones, se presentaría como decisión independiente antes de incorporarla.

## 3. Contratos propuestos

| Método y ruta | Función y acceso |
| --- | --- |
| GET /api/productos | Catálogo público existente. |
| GET /api/productos/{id} | Ficha individual pública con su versión. |
| POST /api/productos | Crear producto, sesión ADMIN y CSRF. |
| PUT /api/productos/{id} | Corregir producto con versión, sesión ADMIN y CSRF. |
| DELETE /api/productos/{id} | Eliminar producto sin precios, versión mediante If-Match, sesión ADMIN y CSRF. |
| GET /api/productos/{id}/precios | Contrato público existente para las tarjetas. |
| GET /api/gestion/productos/{id}/precios | Observaciones de gestión con id, tienda, fecha, fuente, múltiplo y versión. Sesión ADMIN. |
| POST /api/productos/{id}/precios | Crear observación, sesión ADMIN y CSRF. |
| PUT /api/precios/{id} | Corregir observación con versión, sesión ADMIN y CSRF. |
| DELETE /api/precios/{id} | Eliminar observación con versión mediante If-Match, sesión ADMIN y CSRF. |
| GET /api/tiendas | Identificadores y nombres para los formularios. |
| GET /api/gestion/cambios | Registro paginado de cambios para ADMIN. Propuesta de 25 elementos por página, máximo 100. |
| GET /api/gestion/sesion | Estado de acceso y disponibilidad de la configuración de gestión, sin secretos. |
| GET /api/gestion/csrf | Token para las operaciones que lo requieran. |
| POST /api/gestion/login | Acceso del administrador con protección CSRF y respuesta JSON. |
| POST /api/gestion/logout | Invalidar sesión y limpiar el estado de gestión. |

Estados previstos: 200 para consulta y edición, 201 para creación, 204 para eliminación; 400 para datos inválidos o precondición de versión ausente/malformada, 401 para falta de autenticación, 403 para permisos o CSRF, 404 para referencias inexistentes, 409 para conflictos y 503 para datos temporalmente no disponibles. Los clientes existentes que crean productos deberán autenticarse al incorporarse esta entrega.

## 4. Recorrido de React

Añadir acceso a Catálogo y Gestión en la navegación existente. Gestión muestra acceso, listado de productos, ficha editable y observaciones de precios del producto. Incluir confirmaciones de eliminación, información de conflictos y mensajes de éxito y error. La consulta del registro de cambios se presenta desde Gestión y solo es accesible al administrador.

Tras modificar datos, refrescar la información afectada. Si se elimina un producto presente en la cesta en la misma aplicación, retirar su referencia y avisar; si hay cambios en otro cliente, conservar el tratamiento de 404 y la posibilidad de actualizar el catálogo. Las fechas y fuentes siguen visibles y los totales anteriores se presentan como pendientes de recalcular después de cambios pertinentes en Gestión.

La contraseña se usa para la petición de acceso y se limpia del formulario después. Las peticiones de gestión envían la cookie y el token CSRF vigente. Un 401 o una sesión expirada devuelve la interfaz a su estado de acceso.

## 5. Dependencias y alcance de seguridad

Se propone spring-boot-starter-security y, para las pruebas de filtros y permisos, spring-security-test con alcance de test. Las versiones se obtendrán del parent de Spring Boot existente; la resolución y compatibilidad con 4.1.2 deben comprobarse antes de incorporar la implementación. La configuración declarará las rutas públicas y protegidas, porque añadir el starter activa seguridad web por defecto.

Alternativas consideradas: formularios de gestión sin autenticación dejarían escrituras expuestas; un proveedor de identidad externo añadiría cuentas y operación para un escenario local; una clave compartida y un filtro manual exigirían construir y revisar mecanismos ya cubiertos por Spring Security. La propuesta utiliza sesión de administrador y mantiene para después el registro de usuarios y proveedores externos.

La documentación oficial confirma el soporte de sesiones y autenticación y la protección CSRF de las operaciones web. La propuesta aún requiere comprobar las versiones resueltas, licencias y análisis de dependencias antes de su incorporación. Spring Security publica licencia Apache 2.0; la comprobación de la distribución concreta y transitivas forma parte de ese control.

Fuentes oficiales de consulta del 8 de diciembre de 2026:

- https://docs.spring.io/spring-boot/reference/web/spring-security.html
- https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html

Los documentos web consultados muestran versiones posteriores a la del proyecto. Orientan el diseño y conservan pendiente la comprobación de compatibilidad concreta. La entrega conserva su objetivo local y la validación de seguridad correspondiente a ese alcance.

## 6. Plan y criterios de aceptación

| Paso | Trabajo previsto | Criterios de cierre |
| --- | --- | --- |
| GEST-01 | Inicialización controlada y actualización del esquema. | Sobre base nueva, vacía, existente y parcialmente inicializada; repetición y dos arranques concurrentes; conservar ediciones y catálogo. |
| GEST-02 | Configuración de administrador, sesión y permisos. | Lecturas públicas, escrituras denegadas sin sesión, acceso y salida correctos, sesión renovada y CSRF válido. Configuración ausente conserva gestión cerrada. |
| GEST-03 | CRUD de productos con JDBC y versión. | Crear, consultar por id, editar y eliminar sin precios; validar formatos y duplicados; rechazar versión obsoleta y edición de formato con historial. |
| GEST-04 | CRUD de precios y registro de cambios. | Crear, consultar, corregir y eliminar una observación; validación y conflictos; acción y registro atómicos; historial consultable solo por ADMIN. |
| GEST-05 | Pantallas de Gestión y actualización de catálogo/cesta. | Formularios accesibles, confirmaciones, carga, errores, expiración y actualización de información afectada. |
| GEST-06 | Regresión de comparación. | Un precio nuevo, corregido o eliminado cambia el resultado aplicable; conservar selección por zona, fecha y múltiplo, y los escenarios aprobados de COMP-001. |
| GEST-07 | Evidencias y documentación. | Pruebas de API, permisos, MySQL aislado, concurrencia y React; lint/build; comprobación manual por Manuel. |

Manuel aprobó las decisiones de acceso, conservación y eliminación antes de implementar. El plan de inicialización se concretó con GET_LOCK por base, decisión inicial persistida, registro por operación, reintento idempotente antes de completar la fase y migración estructural repetible. Se verificó Spring Security 7.1.3 con Spring Boot 4.1.2, aplicando el parche de la misma familia tras consultar avisos oficiales. El equipo conserva la revisión independiente de cambios críticos.
