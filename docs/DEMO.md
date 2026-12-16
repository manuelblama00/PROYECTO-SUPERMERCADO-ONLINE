# Demostración en clase

Preparar la [instalación](../README.md) y esperar a que Spring cargue los [seis lotes](DATOS.md). Usar una cuenta de demostración y ocultar credenciales. Las capturas son de apoyo. Los ejemplos de mapa y actividad proceden de simulaciones.

## Primera intervención · Comprar y comparar

Abrir [el catálogo](capturas/catalogo1440.jpg) y añadir 1 Nocilla, 2 Saimaza y 1 Font Vella. Fijar 12 € en [la cesta](capturas/cesta390.jpg). Con los precios de referencia, Mercadona suma 11,62 € y DIA 13,10 €. En El Corte Inglés se exige un múltiplo de seis. Subir el agua a seis y [comparar](capturas/comparador1440.jpg). Los totales son 15,47 €, 16,75 € y 21,01 €. La diferencia entre los extremos es 5,54 €. Marcar el agua como imprescindible antes de pedir ayuda de ahorro. Revisar la propuesta antes de aceptarla.

Buscar [tiendas cercanas](capturas/simulacion1440.jpg) con el CP 41010. Explicar que la cercanía no determina el precio y que la aplicación no confirma el inventario de una sucursal.

## Segunda intervención · Planificar y cocinar

Elegir dos personas, 60 €, las tres cadenas y el equipamiento disponible. Crear [una semana](capturas/semana1440.jpg). Explicar la diferencia entre el coste del contenido consumido y la compra de envases completos. Abrir una receta, ajustar raciones, marcar lo disponible en casa y mostrar [un paso de cocina](capturas/paso390.jpg). Si falla el proveedor de IA, continuar con el menú clásico e identificar ese recorrido como local.

## Tercera intervención · Mantener el catálogo

Entrar en [administración](capturas/resumen1440.jpg), buscar un producto y mostrar [la protección de borrado](capturas/editar1440.jpg). Revisar un CSV sin confirmar sobre los datos de clase. Para demostrar escrituras, usar la [base de pruebas](../specs/VALIDACION.md). Abrir Actividad y cerrar sesión.

## Defensa técnica

Seguir una petición desde React hasta el DAO con la [guía de API](API.md). Enseñar el [diagrama y los datos](DATOS.md). Explicar qué tareas se hicieron con asistencia de IA, cómo se contrastaron los resultados y qué decisiones siguieron a cargo del equipo. Cada integrante debe explicar su aportación real y ensayar un cambio pequeño en una copia.

## Actualización para la defensa · 16 de diciembre

**Diapositiva 10 · Manuel Blanco.** «Al descargar el proyecto, cada ordenador tiene su propio MySQL. Antes, la muestra de 20 productos no incluía los ingredientes necesarios. Ahora Spring incorpora seis archivos al arrancar y guarda un recibo por archivo. Si se corta el proceso puede continuar sin duplicar los datos». Mostrar `CatalogoInicializador.completarCatalogo` e `ImportacionCsvService.importarInicial`.

**Diapositiva 15 · Manuel Fal.** Mostrar los 200 productos y 596 precios antes de importar el ejemplo adicional en la base de prueba. En `ImportacionCsvDao.importar`, señalar la huella y la transacción. Los administradores pueden seguir añadiendo productos o corrigiendo precios.

**Diapositiva 16 · Manuel Blanco.** Salir de Gestión. Primera semana clásica, dos personas, todos los aparatos y las tres cadenas. Cambiar solo el límite con **Editar preferencias**.

| Presupuesto | Compra observada | Qué explicar |
|---|---|---|
| 60 € | 51,33 € | La primera propuesta cabe. |
| 25 € | 22,35 € | Cambian varios platos. Se aprovechan envases compartidos. |
| 15 € | 14,79 € | La búsqueda puede cambiar también el primer día. |
| 12,55 € | 12,55 € | La igualdad cuenta como presupuesto suficiente. |
| 1 € | 12,55 € | Se avisa de los 11,55 € de exceso y se mantiene la cesta original. |

Para la exposición bastan los dos primeros ejemplos. Reservar los demás para preguntas. Los importes corresponden al catálogo de referencia y pueden cambiar al editar los precios. En `AjusteMenu.elegir`, señalar la sustitución de platos. En `costeExtra`, explicar que si dos recetas gastan 400 g de un mismo paquete de 1 kg cada una, un solo paquete cubre ambas. La IA propone platos y Spring comprueba el importe localmente.

**Diapositiva 18 · Los tres.** 58 recetas compatibles con todo el equipo. 176 pruebas Java y 57 web. La búsqueda compara alternativas y puede encontrar una opción más barata sin asegurar que sea la mínima posible.
