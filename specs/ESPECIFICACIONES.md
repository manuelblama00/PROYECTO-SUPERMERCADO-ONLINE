# Criterios funcionales del proyecto

Los números conservan la correspondencia con los 23 bloques de desarrollo. [Matriz académica](../docs/REQUIREMENTS.md) · [Pruebas](VALIDACION.md).

| Bloque | Condición de aceptación |
|---|---|
| 001 · Comparación | Calcular desde MySQL con cantidades y presupuesto. Identificar importes incompletos sin clasificarlos como ahorro. |
| 002 · Gestión | Autenticar, validar la versión, conservar el historial y bloquear formato y borrado con precios. |
| 003 · CSV | Revisar antes de confirmar. Rechazar errores y duplicados sin escrituras parciales. |
| 004 · Ahorro | Solicitar consentimiento, mantener imprescindibles, recalcular y pedir confirmación antes de alterar la lista. |
| 005 · Tienda | Consultar la ficha y editar la cesta sin iniciar sesión. |
| 006 · Catálogo | Aplicar el último precio válido por cadena con independencia del código postal. Conservar fechas, fuentes y múltiplos. |
| 007 · Navegación | Conservar el estado de la compra durante los cambios de vista. |
| 008 · Ficha | Mostrar precios por cadena y el origen de cada observación. |
| 009 · Básicos | Distinguir equivalentes de productos idénticos. Conservar la URL que identifica cada marca. |
| 010 · Menú | Planificar una semana para una a seis personas con presupuesto y cadena elegidos. |
| 011 · Ingredientes | Asociar cada ingrediente a un formato real del catálogo. |
| 012 · Ampliación | Con 55 ingredientes y 58 platos permitir seis semanas clásicas. |
| 013 · Equipamiento | Ajustar recetas a los aparatos seleccionados. |
| 014 · Semana | Mostrar siete tarjetas con foto, tiempo y coste por ración. |
| 015 · Cocina | Mantener las raciones de la semana al ajustar una receta. Presentar pasos, fotografías y temporizadores. |
| 016 · Acceso | Separar /admin de la tienda pública. Mantener el acceso a la IA sin cuenta administrativa. |
| 017 · Catálogo visual | Buscar por nombre y marca, filtrar categorías y mostrar los precios disponibles. |
| 018 · Lista | Revisar cantidades, presupuesto y productos imprescindibles en un panel. |
| 019 · Comparador | Desglosar cadenas, señalar múltiplos y mostrar diferencias entre cestas completas. |
| 020 · Tiendas | Localizar por CP o ubicación autorizada, consultar tiendas y acceder a indicaciones. |
| 021 · Usabilidad | Comprobar foco, teclado, legibilidad y tamaños de pantalla. |
| 022 · Panel | Mostrar indicadores, filtros, edición, carga de lotes y registro de actividad. |
| 023 · Auditoría | Verificar compilación, reglas, persistencia aislada y ausencia de credenciales detectables en la entrega. |

La limpieza conserva el código utilizado, pruebas, recursos públicos, scripts, datos y fuentes. Se admite retirar únicamente el ejemplo de comparación y la clase de alta obsoleta. La entrega debe instalarse en una carpeta nueva, compilar y pasar las pruebas de ambas aplicaciones.

## Arranque y presupuesto · 16 de diciembre

- Una instalación nueva o con la muestra de 20 productos debe servir 200 productos, 596 precios y 58 recetas con todo el equipo, sin sesión administrativa. Reintentar tras una interrupción debe respetar recibos, cambios y bajas. No cargar el CSV sintético ni poblar una base ajena.
- Para 1 a 6 personas, conservar siete platos distintos compatibles con la cocina y la cadena. Comparar envases semanales completos con el límite, incluida la igualdad. Si la primera semana clásica o de IA es cara, buscar alternativas con los mismos precios. Si ninguna de las examinadas encaja, indicar el exceso sin sustituir la cesta.
- Verificar con MySQL aislado, IA simulada y una petición pública sin credenciales. Mantener el consentimiento y enviar a OpenRouter únicamente identificadores y nombres de platos.
