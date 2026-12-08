# Asistente gratuito de ahorro

Entrega IA-001, 8/12/2026. Especificación y decisiones: [spec.md](../specs/004-ai-savings/spec.md). Estado de pruebas y pendientes: [validation.md](../specs/004-ai-savings/validation.md).

## Qué aporta

En la cesta aparece «Ayúdame a ahorrar» cuando hay un presupuesto, CP y cantidades válidos y entre 1 y 20 productos. La IA propone reducir cantidades o retirar productos opcionales, con una explicación. El equipo conserva React, Spring Boot, JDBC y MySQL. No se ha añadido ninguna dependencia ni tabla.

La IA decide qué cantidades sugerir. Spring comprueba esas cantidades y calcula precios, ahorro y cumplimiento del presupuesto usando la comparación existente. Un resultado incompleto no se presenta como barato. Las cifras son precios históricos registrados, con fecha y fuente, no precios actuales consultados por IA.

## Preparación paso a paso

1. Crear una cuenta del grupo en [OpenRouter](https://openrouter.ai/) y una clave en [API Keys](https://openrouter.ai/keys). Usar el acceso gratuito; no comprar créditos ni activar recargas para esta función. La clave es un secreto: no enviarla al chat, capturarla en pantallas ni guardarla en Git.
2. En IntelliJ: Run → Edit Configurations → BackendApplication → Environment variables. Añadir `OPENROUTER_API_KEY` con la clave. Conservar `DB_USER`, `DB_PASSWORD`, `ADMIN_USER` y `ADMIN_PASSWORD`. Guardar esta configuración solo localmente.
3. Reiniciar BackendApplication con ■ y ▶. No hace falta recargar Maven por nuevas dependencias, porque no hay ninguna. Mantener MySQL y React iniciados. Si React estaba parado: en `frontend`, `npm ci` y `npm run dev`.
4. En React, abrir Gestión e iniciar sesión con el administrador existente. Volver a Catálogo; la cesta se conserva mientras se cambia de vista.
5. Añadir productos, ajustar cantidades, indicar CP y presupuesto. Primero comprobar que alguna tienda ofrece una cesta completa con Comparar.
6. Marcar los productos imprescindibles. Aceptar el envío del contexto a OpenRouter y pulsar Solicitar propuesta gratuita. Si todo se marca imprescindible, el servidor avisa sin llamar a la IA.
7. Revisar cantidades antes/después, mejor total original, mejor total propuesto, ahorro y presupuesto. Desplegar las observaciones de cada supermercado para ver fechas y fuentes. La explicación generada es orientativa y puede equivocarse.
8. Pulsar Confirmar y aplicar a mi lista. La aplicación comprueba de nuevo los precios de ambas cestas antes de cambiar la lista local. Después pulsar Comparar. La operación no escribe en MySQL.

Al cambiar la cesta, presupuesto, CP o revisión del catálogo se descarta la propuesta y se reinician los imprescindibles y consentimiento del asistente. Cambiar de selección o revocar el consentimiento descarta la propuesta. Una respuesta pendiente de la cesta anterior no se puede aplicar a la nueva. Si cambia un precio o una condición, solicitar otra propuesta; no reutilizar la anterior.

## Ejemplo para la defensa

Con la muestra de noviembre y CP 41010: 1 Nocilla, 2 Saimaza y 1 Font Vella, presupuesto 10 €, agua imprescindible. El mejor total original conocido es 11,62 €. Si la IA propone bajar el café de 2 a 1 manteniendo lo demás, Spring obtiene 7,67 € y un ahorro de 3,95 €. La IA también puede proponer otra reducción válida o no encontrar ninguna. No prometer que siempre elegirá ese ejemplo.

Una cesta que ahorra puede seguir superando el presupuesto: la interfaz lo indica. El ahorro se compara entre el mejor total completo original y el mejor total completo de la propuesta; puede implicar cambiar de supermercado. No se afirma que la cesta cubra necesidades nutricionales ni que esa compra sea óptima.

## Cómo funciona el código

1. **`AsistenteAhorro.jsx`** gestiona selección, consentimiento y confirmación. `PropuestaAhorro` presenta cantidades y resultados. React muestra el texto como texto, sin ejecutar HTML. `ListaCompra` asigna una clave según cesta y revisión para descartar automáticamente un asistente ligado a datos antiguos; el componente impide usar respuestas tras desmontarse. `Catalogo` aplica las nuevas cantidades a su estado local.
2. **`gestion.js`** reutiliza la sesión y el token CSRF actuales para enviar `POST /api/asistente/ahorro`. La clave externa nunca se obtiene desde React. `utils/asistente.js` consulta la comparación pública de ambas cestas antes de confirmar: no gasta otra llamada de IA.
3. **`AsistenteAhorroController`** recibe un `AhorroRequest` validado. La seguridad existente exige ADMIN y CSRF a esta nueva ruta. No se ha abierto un acceso público que permita agotar la cuota del grupo.
4. **`AsistenteAhorroService`** valida referencias e imprescindibles, pide la instantánea a ComparacionService y comprueba que la cesta original tenga al menos un total completo. Obtiene nombres y formatos del DAO del catálogo, construye un contexto reducido y llama al cliente. Después verifica la respuesta y compara la nueva cesta con **la misma instantánea de precios**. Devuelve una sola propuesta con ahorro positivo, o un aviso sin propuesta.
5. **`AsistenteIaClient`** realiza una petición HTTPS con HttpClient de Java y Jackson ya existentes. Endpoint y modelo gratuito son constantes del código; el endpoint alternativo del constructor es exclusivamente para tests del mismo paquete, no se acepta desde el usuario o desde configuración. Pide JSON Schema y endpoints compatibles, pero también se valida la salida localmente. Un pequeño suscriptor limita el cuerpo recibido antes de acumular más de 64 KiB. No hay frameworks de agentes, herramientas ejecutables, cadenas de prompts ni reintentos.
6. **`ComparacionService`** mantiene `comparar(cesta)` para los clientes actuales. Extrae `cargarDatos(cesta)` y un segundo `comparar(cesta, datos)` para compartir precios sin duplicar la regla monetaria. El DAO de comparación y sus tres consultas JDBC conservan sus reglas. Nombres/formato se consultan aparte y son contexto orientativo; la instantánea común garantiza coherencia de los cálculos monetarios.

La salida externa no tiene autoridad para cambiar el catálogo. Se rechazan ids inventados/repetidos/ausentes, cantidades fraccionarias, cadenas en vez de enteros, negativos, aumentos, cambios en imprescindibles y cestas vacías. Los múltiplos y la ausencia de precios se comprueban con la lógica normal de comparación. No se usa un total calculado por IA.

## Contrato de la API

```json
{
  "cesta": {
    "presupuesto": 10,
    "codigoPostal": "41010",
    "productos": [{"productoId": 1, "cantidad": 2}]
  },
  "imprescindibles": [],
  "consentimiento": true
}
```

La respuesta tiene `mensaje` y `propuesta` (puede ser `null`). Una propuesta incluye `productos`, `explicacion`, `totalOriginal`, `totalPropuesto`, `ahorro`, `dentroPresupuesto`, `resultados` y `resultadosOriginales`. Estos dos últimos conservan el contrato de comparación, incluidas fechas, fuentes, faltantes y condiciones. Permiten verificar ambas cestas antes de aplicar.

Errores: 400 entrada/consentimiento; 401 acceso necesario; 403 CSRF/permisos; 409 cesta original no comparable; 429 cuota/pausa/consulta simultánea; 502 salida inválida, incompleta o demasiado grande; 503 clave/configuración/proveedor; 504 espera agotada. Se devuelven mensajes comprensibles sin el cuerpo de error del proveedor.

## Coste, límites y datos

El código solo solicita `openrouter/free`, sin modelos de respaldo de pago. Si no hay capacidad gratuita o se supera la cuota, se informa y se termina. No garantiza servicio ilimitado ni disponibilidad para una demostración en una hora concreta.

Límites de la aplicación: 20 productos; una consulta externa simultánea; 10 segundos entre intentos; 50 intentos por día UTC y proceso; 1.200 tokens de salida; contexto y respuesta de hasta 64 KiB; conexión de 5 s; espera total de 25 s. Los intentos fallidos consumen cuota. Contador en memoria: reiniciar lo restablece y dos servidores cuentan por separado; OpenRouter sigue limitando la cuenta real y también cuenta el uso desde otras aplicaciones. No es un control de cuota distribuido.

La oferta gratuita consultada permite 50 solicitudes diarias sin comprar saldo y 20 por minuto. Esas condiciones pueden cambiar; comprobarlas antes de la defensa. No se han contratado servicios ni generado claves automáticamente.

Se envían presupuesto, ids, nombres, marcas, formatos, cantidades, imprescindibles, nombres de tiendas, precios públicos y múltiplos. El CP se usa en MySQL, pero no se incluye en el contexto externo. No se envían fuentes, imágenes, EAN, datos de sesión ni credenciales. No introducir datos personales en nombres de productos ni en la muestra de demostración. La opción gratuita selecciona proveedores variables y no garantiza residencia exclusiva en la UE. Revisar sus condiciones y configuración de datos; no afirmar retención cero ni confidencialidad absoluta. Nuestra aplicación no guarda prompts/respuestas en tablas ni logs; la propuesta solo vive en React mientras se usa.

La consulta de precios antes de confirmar comprueba cambios observables, pero no bloquea la base durante la edición de una lista local. Otra persona podría cambiar un precio inmediatamente después; Comparar vuelve a obtener los datos actuales.

## Qué falta para acreditar IA-01

Las pruebas automatizadas simulan OpenRouter. La conexión real ya se comprobó posteriormente con el cliente y servicio Java corregidos (ver incidencia al final). Manuel ha configurado la clave propia del grupo. Para cerrar el recorrido de usuario: reiniciar el backend con la corrección, recibir una propuesta desde React, contrastar las cifras, confirmar la aplicación local y guardar una captura sin secretos. Si no hay capacidad gratuita, registrar ese fallo y repetir más tarde sin cambiar a pago. Revisión por otro compañero y prueba manual completa siguen pendientes.

## Fuentes oficiales

Consultadas el 8/12/2026:
- [Modelos gratuitos y cuotas sin compra](https://openrouter.ai/collections/free-models).
- [Router exclusivamente gratuito](https://openrouter.ai/openrouter/free).
- [JSON estructurado y parámetros requeridos](https://openrouter.ai/docs/guides/features/structured-outputs).
- [Datos y privacidad](https://openrouter.ai/docs/guides/privacy/data-collection).

## Corrección de respuesta vacía (8/12/2026)

Manuel detectó el fallo durante la prueba real. Se reprodujo una respuesta HTTP 200 con finish_reason=length, contenido nulo y 1.200 tokens de razonamiento para 1.200 tokens de salida; coste comunicado: 0. El router había elegido nvidia/nemotron-3.5-super-vl:free. Se añade reasoning.enabled=false para solicitar salida directa, manteniendo el modelo gratuito, los 1.200 tokens y todas las validaciones. No se rescata el razonamiento como si fuera el JSON final, no se aceptan documentos truncados y no se aumenta el gasto permitido.

Una consulta de diagnóstico con esa opción devolvió finish_reason=stop, 81 tokens de salida, cero de razonamiento, JSON completo y coste 0. La respuesta propuso retirar un producto opcional y mantuvo el agua imprescindible. El modelo concreto sigue dependiendo del router; si no puede completar una respuesta, la aplicación comunica el fallo sin reintentos ni modelos de pago. Se distinguen además los errores incluidos dentro de HTTP 200 y el agotamiento de tokens, sin mostrar texto privado del proveedor.

Fuente oficial: https://openrouter.ai/docs/guides/best-practices/reasoning-tokens y https://openrouter.ai/docs/api/reference/errors-and-debugging.

Prueba posterior con el servicio Java corregido y precios leídos de MySQL: cesta original 11,62 €, propuesta 7,67 €, ahorro 3,95 €, agua imprescindible conservada. Se hicieron solo lecturas de MySQL. Para cargar este ajuste en la aplicación que tienes abierta, reinicia BackendApplication con ■ y ▶ conservando todas las variables; no es necesario cambiar la clave, el límite de crédito o las dependencias.

Confirmación posterior (8/12/2026): Manuel reinició y confirmó recibir y aplicar la propuesta desde React conservando el agua imprescindible. El recorrido principal está verificado por el usuario; las pruebas manuales adicionales y la revisión independiente siguen pendientes según validation.md.
