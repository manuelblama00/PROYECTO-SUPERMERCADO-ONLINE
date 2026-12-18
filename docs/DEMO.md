# Demostración en clase

Preparar la [instalación](../README.md) con una base de pruebas aislada. Esperar a que Spring cargue los [seis lotes iniciales](DATOS.md). Abrir la tienda, el planificador y la administración en pestañas separadas. Iniciar sesión antes de proyectar para no mostrar credenciales. Las capturas del mapa y de actividad utilizan datos simulados.

La presentación tiene 17 diapositivas. Al terminar la 16, abrir la aplicación. Volver a la 17 después de la demostración y de comentar las mejoras.

## Bartolomé Ojeda · Comprar y comparar

Abrir el [catálogo](capturas/catalogo1440.jpg), buscar productos y cambiar una cantidad en [Mi cesta](capturas/cesta390.jpg). Indicar el presupuesto y [comparar los totales](capturas/comparador1440.jpg). Conservar la lista para la prueba de ahorro.

Para ensayar con los precios de referencia, usar una Nocilla, dos Saimaza y una Font Vella con 12 €. Mercadona suma 11,62 € y DIA 13,10 €. El Corte Inglés exige un múltiplo de seis. Con seis botellas, los totales son 15,47 €, 16,75 € y 21,01 €.

## Manuel Fal · Mapa y planificador

Buscar [tiendas cercanas](capturas/simulacion1440.jpg) con el código postal 41010. La ubicación permite localizar establecimientos y no acredita las existencias de una sucursal.

En la otra pestaña, elegir dos personas, 60 €, las tres cadenas y todo el equipo disponible. Generar [una semana](capturas/semana1440.jpg) con IA tras dar el consentimiento. Si el proveedor falla, explicar la incidencia y elegir el menú clásico local. Abrir una receta, ajustar las raciones, marcar ingredientes disponibles y mostrar [un paso con temporizador](capturas/paso390.jpg).

## Manuel Blanco · Ahorro y gestión

En la cesta original, marcar un producto imprescindible y pedir una propuesta de ahorro. Revisar la diferencia y las opciones de confirmación.

En [Administración](capturas/resumen1440.jpg), revisar el CSV de demostración. Comprobar los contadores antes de confirmar en la base de pruebas. Repetir la revisión para comprobar el recibo, editar un precio y consultar Actividad. Mostrar la [protección de borrado](capturas/editar1440.jpg) y eliminar solo una ficha de prueba sin precios. Cerrar sesión.

La [plantilla actual](../specs/003-csv-import/plantilla.csv) utiliza la columna `categoria`. El [ejemplo de compatibilidad](../specs/003-csv-import/ejemplo_sintetico.csv) conserva el formato anterior con `codigo_postal`. Ese ejemplo crea un producto con dos precios y es independiente de los seis lotes automáticos.

## Mejoras, cierre y preguntas

Comentar la frecuencia de actualización de los precios, el inventario por sucursal y los límites de los proveedores externos. Volver a la última diapositiva y explicar la aportación de cada integrante.

Para preguntas técnicas, seguir una petición desde React hasta el DAO con la [guía de API](API.md). Localizar `CatalogoInicializador.completarCatalogo`, `ImportacionCsvService.importarInicial` y `AjusteMenu.elegir`. Los [resultados de validación](../specs/VALIDACION.md) distinguen las pruebas automáticas de la demostración real.

## Referencia para ensayar el menú clásico

Con la instalación de referencia, primera semana clásica, dos personas, las tres cadenas y todos los aparatos, cambiar solo el presupuesto con **Editar preferencias**. Los importes pueden variar si se editan los precios.

| Presupuesto | Compra observada | Resultado |
|---|---|---|
| 60 € | 51,33 € | La primera propuesta cabe. |
| 25 € | 22,35 € | Cambian varios platos y se aprovechan envases compartidos. |
| 15 € | 14,79 € | La búsqueda puede cambiar también el primer día. |
| 12,55 € | 12,55 € | La igualdad cuenta como presupuesto suficiente. |
| 1 € | 12,55 € | Se avisa del exceso de 11,55 € y se mantiene la cesta original. |

Spring comprueba el importe localmente. La búsqueda compara un conjunto limitado de alternativas y no garantiza el coste mínimo global.
