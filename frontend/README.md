# Frontend · Supermercado inteligente

Aplicación React (Vite) que consume la API REST del backend. Primera pantalla: **catálogo de productos** (`GET /api/productos`).

## Requisitos

- **Node.js 20.19 o superior** (probado con Node 26.13.0 y npm 11.20.0). Compruébalo con `node -v` y `npm -v`.
- El **backend en marcha** en `http://localhost:8080`, con MySQL arrancado (ver el `README.md` de la raíz).
- El backend debe incluir `config/CorsConfig.java`; sin él, el navegador bloquea las peticiones.

## Instalar y arrancar

Desde la raíz del repositorio:

```bash
cd frontend
npm install      # solo la primera vez o cuando cambie package.json
npm run dev
```

Abre `http://localhost:5173`. Los cambios en el código se ven al guardar, sin reiniciar.

### Configurar la URL de la API (opcional)

Por defecto se usa `http://localhost:8080`. Si el backend está en otra dirección:

1. Copia `.env.example` como `.env` dentro de `frontend`.
2. Cambia `VITE_API_URL`.
3. Reinicia `npm run dev`: Vite solo lee el `.env` al arrancar.

El `.env` no se sube a GitHub (está en el `.gitignore`).

## Otros comandos

| Comando | Para qué sirve |
| --- | --- |
| `npm run build` | Genera la versión optimizada en `dist/`. |
| `npm run preview` | Sirve la versión de `dist/` para comprobarla. |
| `npm run lint` | Revisa el código en busca de errores comunes. |

## Estructura

```text
src/
├── api/productos.js              Llamadas a la API (fetch)
├── components/TarjetaProducto    Tarjeta de un producto
├── pages/Catalogo                Pantalla de catálogo y sus cuatro estados
├── utils/formato.js              Formato legible: 6 × 1,5 L, 1 kg, 12 ud
├── App.jsx                       Cabecera y pantalla actual
├── main.jsx                      Punto de entrada de React
└── index.css                     Variables CSS globales (colores, espacios)
```

## Estados de la pantalla

| Situación | Se muestra |
| --- | --- |
| Petición en curso | Cargando productos… |
| Lista con productos | Tarjetas con nombre, marca y formato |
| Lista vacía (`[]`) | Todavía no hay productos en el catálogo. |
| Error (servidor caído, 503, CORS) | No se pudo cargar el catálogo. |

## Precios por supermercado

Cada tarjeta tiene **Ver precios** / **Ocultar precios** (una sola ficha abierta a la vez).

Los precios se piden a `GET /api/productos/{id}/precios`.

| Situación | Se muestra |
| --- | --- |
| Petición en curso | Cargando precios... |
| Lista con precios | Una fila por supermercado: importe en euros y fecha |
| Lista vacía (`[]`) | Todavía no hay precios para este producto |
| Error (404, 503, servidor caído) | No se pudieron cargar los precios |

## Lista de la compra y comparación

Cada tarjeta tiene **Añadir a la lista**. En el panel **Mi lista de la compra** se editan las cantidades, se indica el presupuesto y **Comparar** muestra el total de la cesta en Mercadona y DIA.

- Ahora se usa la **respuesta de ejemplo** de `src/api/ejemploComparacion.js`.
- Para usar la API (`POST /api/comparaciones`), cambia `USAR_EJEMPLO` a `false` en `src/api/comparaciones.js`.

## Problemas frecuentes

| Síntoma | Causa y solución |
| --- | --- |
| `node` o `npm` «no se reconoce» tras instalar Node | La terminal tiene el `PATH` antiguo. Cierra la ventana entera de la terminal y ábrela de nuevo. |
| `npm.ps1 ... la ejecución de scripts está deshabilitada` | Política de PowerShell. Ejecuta `Set-ExecutionPolicy -Scope CurrentUser RemoteSigned`. |
| «No se pudo cargar el catálogo» | El backend no está arrancado o MySQL no responde. Comprueba `http://localhost:8080/api/estado/bd`. |
| La URL funciona en el navegador pero la consola muestra `blocked by CORS policy` | Falta `CorsConfig.java` en el backend, o el frontend no está en `http://localhost:5173`. |
| Se ven dos peticiones en la pestaña Red | Es normal en desarrollo: `StrictMode` ejecuta los efectos dos veces. |
