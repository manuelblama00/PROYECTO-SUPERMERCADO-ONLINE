# Guía del frontend: pantalla de catálogo

Última actualización: 12 de noviembre de 2026.

Esta guía recoge las decisiones, los archivos, el flujo de datos y los conceptos del frontend, para poder explicarlo y modificarlo en la defensa. Sigue el mismo formato que `GUIA_DEL_PROYECTO.md`.

## 1. Objetivo del hito (lunes 9 de noviembre)

Mostrar los productos que devuelve `GET /api/productos` en una pantalla React, con título «Catálogo de productos», nombre, marca y formato de cada producto, y los cuatro estados: cargando, lista, lista vacía y error. Los formularios, el carrito y la comparación quedan para hitos posteriores.

## 2. Decisiones

| Decisión | Elegido | Motivo |
| --- | --- | --- |
| Herramienta | React con Vite, en JavaScript | Lo visto en clase. Vite arranca el servidor de desarrollo y prepara la versión final. |
| Presentación | Tarjetas en una rejilla | Aspecto de tienda real, se adapta solo al móvil y deja sitio para precios y botones futuros. |
| Estilos | Archivos `.css` por componente + variables CSS globales | CSS normal, sin librerías que no hemos visto. Las variables evitan repetir colores. |
| Petición | `fetch` con `async/await` y `try / catch / finally` | Se lee de arriba abajo; `finally` quita el «Cargando…» tanto si va bien como si falla. |
| Formato | Legible: `6 × 1,5 L`, `1 kg`, `12 ud` | La base guarda ml y g normalizados; el frontend solo cambia cómo se muestran. |
| Organización | Carpetas `api`, `components`, `pages`, `utils` | Cada archivo tiene una responsabilidad, como controlador, servicio y DAO en el backend. |
| URL de la API | Variable `VITE_API_URL` con valor por defecto | La configuración que cambia según el equipo va fuera del código, igual que `DB_USER`. |
| CORS | Configurado en Spring Boot (`CorsConfig.java`) | Es la solución real y cubre el requisito «CORS» del apartado Web. |
| Identidad visual | «Supermercado inteligente», verde oscuro, crema y mostaza | Colores propios: la app compara supermercados y no debe parecerse a ninguno. |

## 3. Archivos y responsabilidades

| Archivo | Responsabilidad |
| --- | --- |
| `src/api/productos.js` | Única función que habla con la API: `obtenerProductos()`. Comprueba `respuesta.ok` y devuelve el JSON. |
| `src/pages/Catalogo.jsx` | La pantalla: guarda la lista y los estados con `useState`, pide los datos en `useEffect` y decide qué mostrar. |
| `src/components/TarjetaProducto.jsx` | Muestra un producto. Recibe el objeto por props y no sabe nada de la API. |
| `src/utils/formato.js` | Convierte `contenido`, `unidadMedida` y `unidadesPack` en el texto del formato. |
| `src/App.jsx` | Cabecera con el nombre y el logo, y la pantalla de catálogo dentro de `<main>`. |
| `src/index.css` | Variables CSS (`--color-primario`, `--espacio-4`…) y estilos base. |
| `.env.example` | Plantilla para crear el `.env` con `VITE_API_URL`. |

## 4. Flujo de datos

```text
Catalogo.jsx (useEffect al montar)
  → obtenerProductos()            src/api/productos.js
  → GET http://localhost:8080/api/productos
  → ProductoController → ProductoService → ProductoDao → MySQL
  ← JSON: [{ id, nombre, marca, contenido, unidadMedida, unidadesPack, ean }]
  → setProductos(datos) → React vuelve a pintar
  → productos.map(...) → una TarjetaProducto por producto (key = id)
```

## 5. Los cuatro estados

La pantalla usa tres estados de React:

```js
const [productos, setProductos] = useState([]);
const [cargando, setCargando] = useState(true);
const [error, setError] = useState(false);
```

`mostrarContenido()` los comprueba en este orden:

1. `cargando` es `true` → «Cargando productos…».
2. `error` es `true` → «No se pudo cargar el catálogo.».
3. La lista está vacía → «Todavía no hay productos en el catálogo.».
4. En otro caso → la rejilla de tarjetas.

El orden importa: mientras se carga, la lista también está vacía, y sin el primer `if` se mostraría «Todavía no hay productos» durante un instante.

## 6. Conceptos nuevos explicados

### CORS

El navegador aplica la **política de mismo origen**: una página solo puede leer respuestas de su mismo origen (protocolo + dominio + puerto). React está en `http://localhost:5173` y la API en `http://localhost:8080`, así que son orígenes distintos.

- Abrir la URL de la API en el navegador funciona, porque no hay ninguna página leyendo la respuesta.
- El `fetch` desde React falla con `blocked by CORS policy` si el servidor no responde con la cabecera `Access-Control-Allow-Origin: http://localhost:5173`.
- CORS lo **decide el servidor**. Por eso la solución está en el backend (`CorsConfig.java`), no en React.
- Para React, un bloqueo de CORS es igual que un servidor caído: `fetch` lanza un `TypeError` y se muestra el estado de error. El detalle solo aparece en la consola del navegador (F12).

### `CorsConfig.java` (backend)

```java
registro.addMapping("/api/**")
        .allowedOrigins(origenesPermitidos)
        .allowedMethods("GET", "POST", "PUT", "DELETE");
```

- `addMapping("/api/**")`: aplica a todas las rutas de la API.
- `allowedOrigins`: los orígenes permitidos. Se leen de la variable de entorno `FRONTEND_URL` y, si no existe, se usa `http://localhost:5173`.
- `allowedMethods`: los métodos HTTP que podrá usar el frontend (ya incluye los del CRUD futuro).
- Va en `backend/src/main/java/com/supermercado/backend/config/` y la sube el responsable del backend.

### Variables de entorno en Vite

```js
const API_URL = import.meta.env.VITE_API_URL ?? "http://localhost:8080";
```

- Vite lee el archivo `.env` **al arrancar** y expone en `import.meta.env` solo las variables que empiezan por `VITE_`. El prefijo evita publicar por error datos privados, porque todo lo que llega al navegador lo puede ver cualquiera.
- `??` (operador de fusión de nulos) usa el valor de la derecha si el de la izquierda es `null` o `undefined`. Así funciona aunque no exista el `.env`.
- Tras cambiar el `.env` hay que reiniciar `npm run dev`.

### `async/await` dentro de `useEffect`

```js
useEffect(() => {
    async function cargarProductos() { ... }
    cargarProductos();
}, []);
```

La función que se pasa a `useEffect` no puede ser `async`: React espera que devuelva nada o una función de limpieza, y una función `async` siempre devuelve una promesa. Por eso se declara una función `async` dentro y se llama justo después.

### Por qué se comprueba `respuesta.ok`

`fetch` solo lanza una excepción si **no hay respuesta** (servidor apagado, CORS, sin red). Un 404 o un 503 son respuestas válidas para `fetch`, así que hay que comprobar `respuesta.ok` (verdadero entre 200 y 299) y lanzar el error a mano. De esa forma todos los fallos acaban en el mismo `catch`.

### Dos peticiones en desarrollo (`StrictMode`)

`main.jsx` envuelve la app en `<StrictMode>`. En desarrollo, React monta, desmonta y vuelve a montar cada componente para detectar efectos mal escritos, así que en la pestaña Red aparecen dos peticiones. En la versión final (`npm run build`) solo hay una.

### `key` en `.map()`

React necesita una `key` única y estable en cada elemento de una lista para saber cuál ha cambiado. Se usa `producto.id`, el identificador de MySQL. El índice del array no sirve, porque cambia si se reordena la lista.

### Variables CSS

```css
:root { --color-primario: #1f4d3a; }
.catalogo__cabecera h1 { color: var(--color-primario); }
```

`:root` es el elemento raíz de la página. Lo que se define ahí con `--nombre` se puede usar en cualquier archivo con `var(--nombre)`. Cambiar un color en `index.css` lo cambia en toda la web.

### Rejilla responsive sin media queries

```css
grid-template-columns: repeat(auto-fill, minmax(240px, 1fr));
```

Crea tantas columnas como quepan, cada una de al menos 240 px; el espacio sobrante se reparte (`1fr`). En el móvil cabe una sola columna, y en un portátil, cuatro.

### Nombres de clases

Se sigue la convención BEM: `bloque__elemento--variante`. Por ejemplo, `catalogo__aviso--error` es el aviso del bloque catálogo en su variante de error. Evita que los estilos de un componente afecten a otro.

### `toLocaleString("es-ES")`

Escribe los números con el formato español: `1.5` pasa a `1,5`. `maximumFractionDigits: 3` limita los decimales, porque la base admite hasta tres.

### Accesibilidad

Los avisos llevan `role="status"` (cargando y lista vacía) o `role="alert"` (error), para que los lectores de pantalla los anuncien. El logo lleva `aria-hidden="true"` porque es decorativo.

## 7. Comprobaciones realizadas

- `npm run lint` sin errores y `npm run build` correcto.
- Pruebas en el navegador con una API de prueba que lee la tabla `producto` de un MySQL real y devuelve el mismo JSON que `ProductoController`. No se pudo ejecutar el backend de Spring Boot en ese entorno.
  - Cargando (respuesta con 4 segundos de retraso): «Cargando productos…».
  - Tabla vacía: «Todavía no hay productos en el catálogo.».
  - Siete productos: formatos `6 × 1,5 L`, `1 L`, `12 ud`, `1 kg`, `9 × 330 ml`, `250 g` y `3 × 390 g`; tildes y eñes correctas; una columna a 390 px de ancho.
  - Respuesta 503, servidor apagado y respuesta sin cabecera CORS: «No se pudo cargar el catálogo.». En el caso sin CORS, la consola muestra `blocked by CORS policy`.
- **Pendiente:** verificar con el backend real y `CorsConfig.java` en el ordenador del instituto, con un producto real dado de alta mediante `POST /api/productos`.

## 8. Subir la rama a GitHub (terminal)

```bash
git clone https://github.com/manuelblama00/PROYECTO-SUPERMERCADO-ONLINE.git
cd PROYECTO-SUPERMERCADO-ONLINE
git switch -c frontend/catalogo
```

Copia la carpeta `frontend` en la raíz del repositorio, al lado de `backend` y `database`. Después:

```bash
git status                       # comprobar qué archivos se van a añadir
git add frontend
git status                       # node_modules y .env NO deben aparecer
git commit -m "Añadir pantalla de catálogo en React"
git push -u origin frontend/catalogo
```

| Comando | Qué hace |
| --- | --- |
| `git clone` | Descarga el repositorio con todo su historial. |
| `git switch -c` | Crea una rama nueva y se cambia a ella. Los cambios no tocan `main`. |
| `git add frontend` | Prepara solo la carpeta del frontend para el commit. |
| `git commit -m` | Guarda una versión en el historial local con un mensaje. |
| `git push -u origin` | Sube la rama a GitHub; `-u` la enlaza para que los siguientes `git push` no necesiten más datos. |

Después, en GitHub se puede abrir un *pull request* de `frontend/catalogo` hacia `main` para que el equipo lo revise antes de unirlo.

## 9. Hito del martes 10 de noviembre: precios por supermercado

### Qué se añadió

Cada tarjeta tiene un botón **Ver precios** que abre, dentro de la propia tarjeta, una fila por supermercado con el importe y la fecha de consulta. El botón pasa a **Ocultar precios** para cerrarla. Solo puede haber una ficha abierta: al abrir otra, la anterior se cierra.

| Archivo | Responsabilidad |
| --- | --- |
| `src/api/precios.js` | `obtenerPrecios(productoId)`: `fetch` a `GET /api/productos/{id}/precios` y comprobación de `respuesta.ok`. |
| `src/components/PreciosProducto.jsx` | Sección de precios con sus estados: cargando, lista, vacía y error. |
| `src/components/TarjetaProducto.jsx` | Botón Ver/Ocultar precios y la sección cuando está abierta. |
| `src/pages/Catalogo.jsx` | Guarda qué tarjeta está abierta (`productoAbiertoId`). |
| `src/utils/formato.js` | `formatearPrecio` (euros) y `formatearFecha` (dd/mm/aaaa). |

### La muestra (martes) y la conexión con la API (jueves)

El martes la sección usaba una muestra fija (Mercadona 2,95 € y DIA 3,99 €) en `src/api/muestraPrecios.js`, activada con `USAR_MUESTRA = true` en `src/api/precios.js`. El jueves, con la API de Manuel confirmada, se eliminaron la muestra y el interruptor: `obtenerPrecios` hace siempre el `fetch` a `http://localhost:8080/api/productos/{id}/precios`, con el id de la tarjeta.

### Cómo responde cada caso

| Respuesta de la API | `respuesta.ok` | Se muestra |
| --- | --- | --- |
| Petición en curso | — | Cargando precios... |
| 200 con lista | sí | Una fila por supermercado |
| 200 con `[]` | sí | Todavía no hay precios para este producto |
| 404 (producto inexistente) | no → se lanza un error | No se pudieron cargar los precios |
| 503, servidor caído o CORS | no / excepción de `fetch` | No se pudieron cargar los precios |

### Una sola ficha abierta: «levantar el estado»

Si cada tarjeta tuviera su propio `useState` para saber si está abierta, ninguna sabría que otra se ha abierto. Por eso el estado se **sube** al componente padre, `Catalogo`, que guarda un único valor: el id abierto (`null` si no hay ninguno). Cada tarjeta recibe por props si está abierta (`abierta`) y la función para avisar al padre (`onAlternarPrecios`). Es el mismo patrón que el total del carrito de los ejercicios de clase: el padre guarda el dato y los hijos lo piden mediante una función.

```js
function alternarPrecios(productoId) {
    if (productoAbiertoId === productoId) {
        setProductoAbiertoId(null);          // estaba abierta → se cierra
    } else {
        setProductoAbiertoId(productoId);    // se abre esta y se cierra la anterior
    }
}
```

### Por qué nunca se mezclan los precios de dos productos

`PreciosProducto` solo se pinta en la tarjeta abierta (`{abierta && <PreciosProducto ... />}`). Al cerrarla o abrir otra, React **desmonta** el componente y su estado (`precios`, `cargando`, `error`) desaparece. La tarjeta nueva monta un componente nuevo que empieza desde cero, con «Cargando precios...». Si una respuesta antigua llega tarde, va a un componente que ya no existe y React la descarta.

### `Intl.NumberFormat`

```js
const formatoEuros = new Intl.NumberFormat("es-ES", { style: "currency", currency: "EUR" });
formatoEuros.format(2.95);   // "2,95 €"
```

`Intl` es la API de internacionalización que trae JavaScript. Con el locale `es-ES` usa la coma decimal y pone el símbolo detrás con un espacio. El formateador se crea una sola vez, fuera de la función, y se reutiliza.

### La fecha

`"2026-11-06"` se trocea con `split("-")` y se recompone como `06/11/2026`. No se usa `new Date("2026-11-06")`, porque JavaScript interpreta esa fecha en UTC y, en zonas horarias por detrás de UTC, mostraría el día anterior.

### Accesibilidad del botón

`aria-expanded` indica a los lectores de pantalla si la sección está abierta, y `aria-controls` dice qué sección abre el botón (`precios-{id}`).

### Comprobaciones realizadas

- Con la muestra: Ver precios muestra «Cargando precios...» y luego Mercadona 2,95 € y DIA 3,99 €, ambos con fecha 06/11/2026. Otro producto muestra «Todavía no hay precios para este producto». Ocultar precios cierra la sección. Al abrir otra tarjeta, la anterior se cierra.
- Con `USAR_MUESTRA = false` y una API de prueba: lista, `[]` y 404 muestran lo esperado. Al cambiar rápido de tarjeta solo queda abierta la última, con sus propios precios.
- **Pendiente (jueves):** probar con los precios de MySQL a través de Spring Boot.

## 10. Hito del jueves 12 de noviembre: precios desde MySQL e imágenes

### Qué se cambió

| Parte | Cambio |
| --- | --- |
| `database/01_tiendas_y_precios.sql` | Crea `tienda` y `precio_producto` (las tablas que ya usaba el backend). Orden: `schema.sql` → `01` → `02` → `03`. |
| `database/02_imagen_producto.sql` | Añade la columna `imagen_url` a `producto`. Se ejecuta una sola vez. |
| `database/03_datos_productos.sql` | Carga los 20 productos del Excel y sus 40 precios (Mercadona y DIA, CP 41010). |
| `backend/.../model/Producto.java` | Nuevo campo `imagenUrl`; el JSON de `/api/productos` lo incluye. |
| `backend/.../dao/ProductoDao.java` | Lee y guarda la columna `imagen_url`. |
| `backend/.../service/ProductoService.java` | Al crear un producto por `POST`, la imagen queda vacía (`null`). |
| `src/api/precios.js` | Siempre usa la API; la muestra se eliminó. |
| `src/components/TarjetaProducto.jsx` | Foto del producto con un icono de cesta como respaldo. |
| `src/App.jsx` | Pie con la atribución de las imágenes (Open Food Facts, CC BY-SA). |

### Cómo carga los datos el script

1. Mete los productos y los precios en **tablas temporales** (`CREATE TEMPORARY TABLE`), que solo existen mientras dura la conexión.
2. `INSERT ... SELECT ... WHERE NOT EXISTS`: crea solo los productos que no existen (mismo nombre y marca). Así la Nocilla, que ya estaba, no se duplica.
3. `UPDATE ... JOIN`: completa la imagen y el EAN de los productos que ya existían.
4. `INSERT ... SELECT ... JOIN ... ON DUPLICATE KEY UPDATE`: busca el id del producto y de la tienda por su nombre y guarda el precio. Si ese precio ya existe (misma clave `uq_observacion`: producto, tienda, fecha y código postal), lo actualiza en vez de fallar.
5. Todo va entre `START TRANSACTION` y `COMMIT`: o se guarda todo o nada.

Por eso el script se puede ejecutar varias veces sin duplicar nada.

### Datos adaptados del Excel

- La tabla solo admite `g`, `ml` y `ud`: los litros se guardaron en mililitros (2 L → 2000 ml). En pantalla se siguen viendo como `2 L`.
- Marca: solo la marca, sin la variedad (`Nocilla original sin gluten` → `Nocilla`).
- El texto `'null'` del EAN se guardó como `NULL`. Los EAN salen de Open Food Facts y solo se rellenaron cuando el formato coincide exactamente con el del Excel (13 de 20). En packs o formatos dudosos se dejó `NULL` para no guardar un código de otro producto.

## 11. Imágenes de los productos

- Salen de **Open Food Facts** (y Open Beauty Facts para el enjuague bucal), bases de datos abiertas con licencia **CC BY-SA**. La licencia permite usarlas si se cita la fuente: por eso el pie de la web dice «Imágenes de productos: Open Food Facts (CC BY-SA) y Mercadona».
- El anís La Castellana no está en Open Food Facts: su foto es un enlace a la imagen de la tienda online de Mercadona, también citada en el pie. Si Mercadona cambia esa imagen, la tarjeta mostrará el icono de respaldo.
- Si un producto no tiene `imagenUrl` o la foto no carga, el evento `onError` de `<img>` cambia el estado `imagenRota` y se pinta un icono de cesta en su lugar.
- `object-fit: contain` encaja la foto entera en un marco de proporción 4:3 sin deformarla, aunque cada foto tenga un tamaño distinto.
- `loading="lazy"` hace que el navegador solo descargue las fotos cuando van a verse.

## 12. Preguntas probables en la defensa

- **¿Cómo llega un producto de MySQL a la pantalla?** Sección 4.
- **¿Por qué la URL funciona en el navegador y `fetch` no?** CORS, sección 6.
- **¿Por qué hay dos peticiones en la pestaña Red?** `StrictMode`, sección 6.
- **¿Qué pasa si el backend devuelve un 503?** `respuesta.ok` es falso, se lanza un error, el `catch` activa el estado de error y `finally` quita el «Cargando…».
- **¿Por qué el formato no coincide con lo guardado en la base?** La base guarda valores normalizados; `formato.js` solo cambia la presentación.
- **Cambia el color principal.** Variable `--color-primario` en `src/index.css`.
- **Añade la marca o el EAN a la tarjeta.** En `TarjetaProducto.jsx`, con `producto.ean`.
- **¿Cómo consigues que solo haya una ficha abierta?** El estado sube a `Catalogo`, sección 9.
- **¿Qué pasa si la API devuelve 404?** `respuesta.ok` es falso, se lanza un error y se muestra «No se pudieron cargar los precios».
- **¿Dónde estaba la muestra?** En `src/api/muestraPrecios.js`; se eliminó al conectar con la API (sección 9).
- **¿De dónde salen las fotos y por qué se cita a Open Food Facts?** Sección 11.
