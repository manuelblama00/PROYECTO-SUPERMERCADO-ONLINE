# Supermercado inteligente

Compara una cesta en Mercadona, DIA y El Corte Inglés. Permite buscar tiendas, ajustar la compra al presupuesto y cocinar un menú semanal. El catálogo comparte precios por cadena. El código postal sirve para buscar establecimientos. La aplicación no comprueba existencias por sucursal.

## Puesta en marcha

Se necesitan Java 21, MySQL, Node.js 22.12 o posterior compatible con Vite y npm. Abrir la raíz del proyecto. Mantener juntas las carpetas `backend`, `frontend`, `database` y `specs`.

1. Iniciar MySQL en `127.0.0.1:3306`. Usar una base local de desarrollo. El usuario necesita permisos para crear y actualizar el esquema `supermercado_inteligente`.
2. En IntelliJ importar `backend/pom.xml` como Maven con JDK 21. En la configuración local de `BackendApplication` definir `DB_USER` y `DB_PASSWORD`. Solo para gestionar productos o importar archivos adicionales añadir `ADMIN_USER` y `ADMIN_PASSWORD`. Mantener desmarcado **Store as project file**.
3. Ejecutar `BackendApplication` y comprobar [el estado de MySQL](http://localhost:8080/api/estado/bd). Desde terminal también se puede ejecutar `sh mvnw spring-boot:run` dentro de `backend` con las variables exportadas. En Windows usar `mvnw.cmd`.
4. En otra terminal, desde la raíz, ejecutar lo siguiente.

```sh
cd frontend
npm ci
npm run dev
```

5. Abrir [la tienda](http://localhost:5173/). Spring carga automáticamente el [catálogo de referencia](docs/DATOS.md) al crear la base o actualizar la muestra. Probar **Planificador IA → Crear menú clásico** sin iniciar sesión. La [administración](http://localhost:5173/admin) permite gestionar datos adicionales.
6. Si Vite cambia de puerto, liberar el 5173 o ajustar `FRONTEND_URL` en Spring y los orígenes permitidos en Google. Si se cambia la dirección del servidor, ajustar `VITE_API_URL` y reiniciar Vite. Usar el mismo nombre de anfitrión en ambas aplicaciones para las cookies.

### Si ya tenías la muestra de 20 productos

Actualiza el proyecto, recarga Maven en IntelliJ y reinicia `BackendApplication`. Espera al mensaje de arranque y recarga el navegador. No borres la base ni ejecutes los SQL a mano. El servidor necesita los seis recursos CSV incluidos en el nuevo `pom.xml`. En una instalación de referencia verás 200 productos y 58 recetas compatibles con todos los aparatos. Cada ordenador conserva su propia base.

## Servicios opcionales

- En Spring, `OPENROUTER_API_KEY` habilita las propuestas de ahorro y menú con IA tras consentimiento. El menú clásico permite demostrar el flujo sin proveedor externo.
- En Spring, `GOOGLE_MAPS_API_KEY` se usa para geocodificación y Places. Sin ella se intenta la alternativa de OpenStreetMap, cuya disponibilidad puede variar.
- En el proceso que ejecuta React, definir `VITE_GOOGLE_MAPS_BROWSER_KEY` con una clave web distinta. En IntelliJ usar Shell Script, Script text `npm run dev`, carpeta de trabajo `frontend` y Environment variables. Como alternativa local, consultar [la plantilla](frontend/.env.example). La clave web es visible. Restringirla a Maps JavaScript API y los orígenes autorizados, por ejemplo `http://localhost:5173/*`. Revisar cuotas y facturación. Reiniciar el proceso al cambiar variables.

## Guía del equipo

| Necesidad | Documento |
|---|---|
| Probar la compra y preparar la defensa | [Recorrido con capturas](docs/DEMO.md) |
| Entender las capas, contratos y seguridad | [Arquitectura y API](docs/API.md) |
| Consultar el modelo E/R, lotes y fuentes | [Datos](docs/DATOS.md) |
| Ver las exigencias académicas | [Requisitos y evidencias](docs/REQUIREMENTS.md) |
| Ejecutar las comprobaciones | [Pruebas y límites](specs/VALIDACION.md) |
| Consultar decisiones y alcance | [Evolución](docs/ROADMAP.md) · [Criterios](specs/ESPECIFICACIONES.md) · [Marco de trabajo](docs/PROJECT_FRAMEWORK.md) |
