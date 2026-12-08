# Validación IA-001

Fecha: 8/12/2026. Base de trabajo: 076d088 más cambios locales de Gestión, CSV e IA. Sin nuevo commit ni push. Alcance y aprobación en spec.md. Autoevaluación del autor; revisión independiente pendiente.

## Resultado final

- Backend: **149 pruebas, 0 fallos, 0 errores, 0 omitidas** con Java 21 y Maven 3.10.0. Incluye la batería anterior de comparación, gestión, CSV y recuperación geográfica.
- IA: 24 pruebas de servicio, 14 de cliente y 4 de controlador. Se amplían además los permisos de SeguridadTests y el recorrido HTTP de BackendApplicationTests.
- Frontend: **31 pruebas superadas**, incluidas 7 de asistente; lint y build de producción superados.
- Integración MySQL: 5 pruebas de comparación, 10 de gestión, 12 de CSV y 1 con aplicación completa/HTTP real. Bases sintéticas aisladas creadas con nombres controlados y eliminadas al finalizar; no se cargaron productos sintéticos en la base principal.
- git diff --check sin incidencias. No hay nuevas dependencias, tablas ni migraciones de IA.

## Evidencia por regla

| Regla | Evidencia y resultado |
| --- | --- |
| Precios del backend y misma instantánea | Servicio con ComparacionService real y DAO simulado: 11,62 → 7,67, ahorro 3,95, presupuesto y fuente preservados; una sola carga de precios. Superado. |
| Cesta, imprescindibles y consentimiento | Rechazo de 21 productos, referencias inválidas, consentimiento false/null, cantidades inválidas, imprescindibles decimales y salida con aumentos, ids nuevos/repetidos/ausentes, cantidades negativas/fraccionarias/texto/desbordamiento, cesta vacía o protegido alterado. Superado. |
| Sin falsa promesa de ahorro | Cantidades originales, propuesta incompatible con múltiplos y propuesta que no mejora devuelven mensaje sin propuesta; propuesta que ahorra pero supera presupuesto lo indica. Superado. |
| No gastar cuota sin utilidad | Todos imprescindibles, cesta sin total completo, catálogo modificado, clave ausente o contexto excesivo no llaman al proveedor. Superado. |
| Datos minimizados | Contexto capturado con nombres, sin CP explícito, fuentes, EAN ni imágenes. Texto de producto malicioso no evita la validación del protegido. Superado. |
| Uso gratuito | Servidor HTTP local verifica modelo fijo openrouter/free, salida JSON Schema, require_parameters, clave solo en Authorization y una única petición. Sin llamada a modelos de pago. Superado con doble. |
| Errores y límites | 401/402/403/429/500/502 externos, HTML/JSON inválido, finish_reason length, cuerpo >64 KiB, espera agotada, pausa 10 s, límite 50 intentos y cambio de día UTC, concurrencia de una llamada. Fallos cuentan, sin reintentos ni cuerpo privado filtrado. Superado con servidor local. |
| Seguridad | MockMvc: anónimo 401 con CSRF, lector 403, ADMIN sin CSRF 403, ADMIN con CSRF permitido. Aplicación completa y HTTP real: 403 sin token y 503 comprensible sin clave externa. Superado. |
| Confirmación y precios actualizados | Cliente simulado acredita envío con sesión/CSRF, sin clave externa, dos consultas de comparación antes de aplicar y rechazo si cambia cualquiera de las cestas o falla la red. Superado. |
| Presentación React | Render de servidor acredita consentimiento, imprescindibles, confirmación separada, ahorro/presupuesto, cambios y escape de HTML en explicación; API simulada verifica errores sin reintentos. Superado con los límites de esta técnica. |
| Respuesta tardía y aplicación local | Autoevaluación del código: clave de React basada en cesta/revisión y limpieza al desmontar impiden aplicar una respuesta de otra cesta. **Recorrido interactivo real pendiente**, no acreditado por el render de servidor. |

## Ejecución y límites

Maven ejecutado con `test`, pasando COMPARACION_TEST_DB_URL a una instancia local y las credenciales locales al proceso sin imprimirlas. Pruebas frontend mediante npm test, npm run lint y npm run build. Informes de Maven en backend/target/surefire-reports (generados, no incorporar a Git).

La primera ejecución dirigida encontró literales JSON mal escapados en los nuevos tests de Java; se corrigieron antes de la ejecución final. La compilación de producción ya había pasado. Tras añadir validación estricta de ids imprescindibles y tres casos límite, se repitió la batería completa con los resultados finales anteriores.

El proveedor de IA fue **simulado** mediante HttpServer en localhost y dobles de servicio. No se ha configurado una clave del grupo, contratado saldo, llamado a OpenRouter con credenciales reales ni reiniciado el backend principal. La prueba HTTP completa acredita la ruta protegida y el error sin clave, no una generación real.

Para cerrar IA-01: seguir docs/ASISTENTE_IA.md, configurar OPENROUTER_API_KEY, reiniciar manualmente, recibir una propuesta real, comprobar importes e imprescindibles y aplicar; comprobar además cambio de cesta mientras hay una petición y precio modificado antes de confirmar. Registrar evidencia sin secretos. Revisar por otro integrante y comprobar el recorrido en Windows. La cuota y disponibilidad de la oferta gratuita pueden cambiar.

## Incidencia real y corrección posterior (8/12/2026)

Manuel configuró OPENROUTER_API_KEY, reinició y recibió «La IA no devolvió una propuesta JSON completa». Se reabrió la validación real, sin atribuir éxito a ese recorrido.

Diagnóstico externo con la clave local (no mostrada ni copiada a evidencias) y una cesta sintética: HTTP 200, modelo nvidia/nemotron-3.5-super-vl:free, finish_reason length, content nulo, completion_tokens 1200 y reasoning_tokens 1200, usage.cost 0. La respuesta se agotaba durante el razonamiento; no era un fallo de las cantidades de Manuel.

Corrección acotada: añadir reasoning.enabled=false, conservar openrouter/free, 1.200 tokens, 64 KiB, 25 s, reglas de negocio, permisos y ausencia de reintentos. Mantener el rechazo de respuestas truncadas. Diferenciar fin por longitud y errores de proveedor en cuerpo HTTP 200, con mensajes controlados sin exponer texto externo.

Una segunda consulta sintética con salida directa devolvió JSON completo, stop, 81 tokens y cero de razonamiento, usage.cost 0. Después se ejecutó **el cliente y el servicio Java corregidos**, leyendo el catálogo y los precios reales mediante sus DAO y enviando una cesta de 1 Nocilla, 2 Saimaza y 1 Font Vella, presupuesto 10 €, CP utilizado solo localmente e imprescindible el agua. Resultado verificado: total original **11,62 €**, total propuesto **7,67 €**, ahorro **3,95 €**, agua conservada. Ninguna escritura en MySQL. No se reinició la aplicación principal ni se aplicó una propuesta a la cesta del navegador.

**45 pruebas dirigidas superadas**, sin fallos ni omisiones: 17 de cliente (antes 14), 24 de servicio y 4 de controlador. Las nuevas regresiones verifican el parámetro de salida directa, el agotamiento de tokens por razonamiento, los errores de cuota/proveedor dentro de HTTP 200 y rechazo de contenido vacío/Markdown. git diff --check superado. No se cambió React; sus 31 pruebas anteriores y la batería completa previa de 149 backend siguen siendo la evidencia de esa versión previa, no se presentan como una nueva ejecución completa.

Esta evidencia acredita una generación real desde el servicio Java con la clave del grupo y validación de precios. Sustituye el pendiente inicial de conexión externa. **Sigue pendiente reiniciar BackendApplication en IntelliJ con la corrección y confirmar el recorrido completo en React**, incluyendo aplicar, cambios de cesta y precios modificados. Revisión independiente pendiente. Sin commit ni push.

## Confirmación manual de Manuel (8/12/2026)

Manuel respondió «hecho» tras solicitar reinicio y después «si» a la comprobación de recibir una propuesta real en React, aplicarla y conservar el agua imprescindible. Se da por confirmado el recorrido principal de interfaz con servicio externo y clave del grupo. No se le atribuyen importes exactos de una propuesta distinta ni una prueba de concurrencia adicional. Quedan pendientes los recorridos manuales de cambiar cesta durante la petición y precios antes de confirmar, prueba en Windows y revisión independiente. Las comprobaciones automatizadas de esas reglas conservan el alcance ya registrado. Sin nuevo commit ni push.
