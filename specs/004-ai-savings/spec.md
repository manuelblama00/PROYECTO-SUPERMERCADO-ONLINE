# IA-001 · Asistente gratuito de ahorro

Fecha: 8/12/2026. Aprobación: Manuel aceptó la propuesta de OpenRouter gratuito y pidió «implementalo y documentalo», siguiendo el flujo y con código sencillo y mantenible. Esta ficha concreta ese alcance antes de implementarlo. Sin autorización de commit ni push.

## Objetivo y decisiones

Desde la cesta, solicitar una propuesta de cantidades menores manteniendo los productos marcados imprescindibles. Una propuesta por consulta, hasta 20 productos distintos. Sin chat libre, sustituciones, recetas, nuevas tablas ni dependencias. Se reutilizan Java HttpClient, Jackson, JDBC y comparación existentes.

OpenRouter, endpoint fijo HTTPS /api/v1/chat/completions, modelo fijo openrouter/free. Sin modelos de pago, herramientas, navegación, reintentos automáticos ni compra de saldo. Clave OPENROUTER_API_KEY solo en backend. La disponibilidad de modelos gratuitos con salida JSON depende del proveedor.

Acceso mediante la sesión ADMIN existente y CSRF. Consentimiento explícito en React para enviar presupuesto, nombres, marcas, formatos, cantidades, imprescindibles y precios públicos al servicio externo. El CP se usa localmente para seleccionar precios; no se envía al proveedor, tampoco fuentes, EAN, imágenes, credenciales ni sesión. No registrar prompts, respuestas ni claves. No afirmar residencia exclusiva en la UE ni retención cero; el grupo debe revisar las condiciones del proveedor y utilizar datos de demostración.

## Reglas y contrato

POST /api/asistente/ahorro: { cesta: contrato de ComparacionRequest con máximo 20 productos, imprescindibles: [ids únicos de esa cesta], consentimiento: true }. Se validan cantidades y presupuesto existentes, duplicados, ids y referencias. La IA devuelve exclusivamente cantidades enteras 0..cantidad original para TODOS los ids una vez y una explicación breve. Cero retira un producto. Los imprescindibles mantienen su cantidad exacta y la cesta propuesta no puede quedar vacía.

Spring calcula cesta original y propuesta con la misma instantánea JDBC de precios, CP, fecha Madrid y múltiplos de compra. Solo admite propuestas con total completo, ahorro positivo frente al mejor total completo original y sin aumentos ni productos nuevos. Si no puede ahorrar de forma válida, devuelve un aviso sin propuesta; no inventa éxito ni garantiza alcanzar el presupuesto. Observaciones con fecha y fuente se conservan en el resultado. Una cesta sin ninguna tienda completa obtiene 409 antes de llamar a IA.

Resultado: { mensaje, propuesta: null | { productos, explicacion, totalOriginal, totalPropuesto, ahorro, dentroPresupuesto, resultados, resultadosOriginales } }. Los totales son del backend; la explicación se etiqueta como generada y no acredita importes.

Aplicar exige pulsación separada y cesta/presupuesto/CP/imprescindibles/revisión sin cambios. Primero se vuelve a consultar comparación pública con los datos actuales para detectar variaciones de precios; si cambian los resultados no se aplica y se pide una nueva propuesta. Aplicar modifica solo la cesta local, nunca MySQL. Un cambio durante la petición invalida sus resultados.

## Límites y errores

Máximo una llamada simultánea por proceso, pausa global de 10 s y 50 intentos por día UTC por proceso (incluidos errores). Contador en memoria: reinicio lo restablece; la cuota de cuenta sigue imponiéndola OpenRouter y otros usos cuentan. Sin pretensión de límite distribuido/persistente. 64 KiB máximo de contexto externo/respuesta, 1.200 tokens de salida, conexión 5 s y tiempo total de llamada 25 s. Sin reintentos. Cancelar o cambiar cesta no reembolsa cuota.

400 entrada inválida/consentimiento ausente; 401/403 sesión o CSRF; 409 cesta sin comparación completa; 429 cuota/pausa/consulta concurrente o proveedor limitado; 502 salida inválida/incompleta/excesiva; 503 clave ausente o proveedor indisponible; 504 espera agotada. Los errores externos se traducen sin exponer texto del proveedor. La comparación normal sigue disponible.

## Plan y aceptación

1. DTO de entrada/salida, cliente OpenRouter acotado y servicio que reutiliza ComparacionService con instantánea compartida; controlador protegido por la configuración actual.
2. Componente React separado: imprescindibles, consentimiento, solicitar, resumen de cambios y confirmar; sin configuración de claves en navegador.
3. Pruebas de cantidades, imprescindibles, ahorro y presupuesto, precios ausentes/múltiplos, permisos/CSRF, errores HTTP/JSON, cuota, protección frente a respuesta tardía y precio modificado. Proveedor simulado identificado.
4. Guía de configuración y explicación por capas, contrato, datos enviados, costes/límites y evidencias. Actualizar requisitos, roadmap y memoria.
5. Prueba real con clave y recorrido manual permanecen pendientes hasta configurar la clave. Ninguna prueba simulada cuenta como conexión externa acreditada. Autoevaluación del autor, revisión independiente pendiente.

Fuentes oficiales consultadas 8/12/2026:
- https://openrouter.ai/collections/free-models (sin compra: 50/día, 20/minuto; fallos cuentan).
- https://openrouter.ai/openrouter/free (solo modelos gratuitos, disponibilidad variable).
- https://openrouter.ai/docs/guides/features/structured-outputs (JSON Schema y require_parameters).
- https://openrouter.ai/docs/guides/privacy/data-collection (condiciones de datos).

## Corrección de respuesta vacía (8/12/2026)

Manuel detectó el fallo durante la prueba real. Se reprodujo una respuesta HTTP 200 con finish_reason=length, contenido nulo y 1.200 tokens de razonamiento para 1.200 tokens de salida; coste comunicado: 0. El router había elegido nvidia/nemotron-3.5-super-vl:free. Se añade reasoning.enabled=false para solicitar salida directa, manteniendo el modelo gratuito, los 1.200 tokens y todas las validaciones. No se rescata el razonamiento como si fuera el JSON final, no se aceptan documentos truncados y no se aumenta el gasto permitido.

Una consulta de diagnóstico con esa opción devolvió finish_reason=stop, 81 tokens de salida, cero de razonamiento, JSON completo y coste 0. La respuesta propuso retirar un producto opcional y mantuvo el agua imprescindible. El modelo concreto sigue dependiendo del router; si no puede completar una respuesta, la aplicación comunica el fallo sin reintentos ni modelos de pago. Se distinguen además los errores incluidos dentro de HTTP 200 y el agotamiento de tokens, sin mostrar texto privado del proveedor.

Fuente oficial: https://openrouter.ai/docs/guides/best-practices/reasoning-tokens y https://openrouter.ai/docs/api/reference/errors-and-debugging.
