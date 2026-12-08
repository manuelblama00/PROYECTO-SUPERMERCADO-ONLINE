# Validación de COMP-001

Fecha: 8 de diciembre de 2026.
Versión evaluada: base 6c81340 más los cambios locales de comparación y la corrección anterior de recuperación de Overpass. Entrega guardada en el commit local de comparación y marco de trabajo autorizado por Manuel; consultar el historial Git para su identificador.
Revisión: autoevaluación del autor. La revisión independiente por otro integrante sigue pendiente.

## Ejecuciones realizadas

| Comprobación | Entorno y alcance | Resultado |
| --- | --- | --- |
| ComparacionServiceTests | Java 21, DAO sustituido por datos de prueba, fecha fijada. | 9 pruebas superadas. |
| ComparacionControllerTests | MockMvc, validación y conversión JSON reales, servicio sustituido. | 30 pruebas superadas. |
| ComparacionMysqlTests | MySQL local real; cinco bases sintéticas aisladas con limpieza. Scripts del repositorio y JDBC real. | 5 pruebas superadas, sin casos omitidos. |
| GeolocalizacionClientTests | Servidor HTTP local simulado, regresión del cambio anterior. | 5 pruebas superadas. |
| comparacion.test.js | Node, módulos Vite, renderizado React en servidor y fetch sustituido. | 9 pruebas superadas. |
| npm run lint | Frontend del repositorio. | Superado. |
| npm run build | Vite, compilación de producción del frontend. | Superado. |
| API del backend reiniciado por Manuel | HTTP real con el MySQL del equipo; peticiones exclusivamente de cálculo. | Superadas las dos cestas de referencia, zona sin precios, cantidad fraccionaria y producto inexistente. |
| Recorrido manual de React | Manuel, navegador del equipo, 8 de diciembre de 2026. | Confirmó «coincide» a la secuencia de ambas cestas, aviso de desactualización y consulta de fechas y fuentes. |

Total ejecutado: 49 pruebas backend y 9 frontend. La prueba original BackendApplicationTests queda fuera del conjunto seleccionado; inicia el contexto completo con inicialización de datos. Las pruebas MySQL usan exclusivamente bases con prefijo super_comparacion_test_ y restauran su estado mediante eliminación de cada base de prueba.

Una primera ejecución detectó un fallo en la preparación de un mock que se reconfiguraba después de lanzar una excepción. Se corrigió esa preparación y se repitió el conjunto, con 49 resultados correctos. Los detalles de ejecución están en backend/target/surefire-reports y los registros temporales del equipo; las salidas compiladas están excluidas de Git.

## Evidencia por criterio

| Criterio | Resultado y alcance |
| --- | --- |
| AC-01, AC-02 | Superados en servicio y MySQL real aislado. Totales de referencia e incidencia de múltiplo contrastados. |
| AC-03 | Peticiones variables y cuerpo POST comprobados con fetch sustituido, y cálculo real comprobado con MySQL. Backend activo comprobado con ambas cestas y variación de cantidades; Manuel confirmó los resultados en React. |
| AC-04 | Superado con presupuesto igual al total y un céntimo inferior. |
| AC-05 | Superado en servicio y presentación con precio ausente. |
| AC-06 | Superado con MySQL real: varias fechas, precio futuro y otra zona. Fecha única de Madrid comprobada en servicio. |
| AC-07 | Superado en servicio, MySQL y presentación de incidencia. |
| AC-08 | Superado en MockMvc y validación frontend: tipos, fracciones, límites, listas y nulos. |
| AC-09 | Superado en servicio y contrato HTTP con servicio sustituido. |
| AC-10 | Superado con SQLException simulado, 503 en MockMvc y error visible en componentes/API frontend. |
| AC-11 | Tablas sin tiendas verificadas en MySQL y aviso de presentación; precios ausentes verificados en servicio. |
| AC-12 | Superado en servicio y renderizado de resultados, incluidos empates. |
| AC-13 | Superado en MySQL real: migración desde estructura anterior, dos ejecuciones, 56 observaciones conservadas y condición positiva. |
| AC-14 | Manuel confirmó la secuencia de cambio de cantidad y aviso de resultados desactualizados. Las variantes de cambio de presupuesto y código postal siguen sin confirmación manual individual. |
| AC-15 | Compilación backend, pruebas, lint y build frontend superados. Recorrido de las dos cestas confirmado por Manuel en navegador. |

La consistencia adicional se comprobó modificando un precio desde otra conexión entre lecturas del DAO: el cálculo conservó la instantánea anterior y la modificación quedó confirmada fuera de ella.

## Verificación manual confirmada

El 8 de diciembre de 2026, Manuel respondió «coincide» a esta secuencia de verificación en React:

1. Cesta de 1 Nocilla, 2 Saimaza y 1 Font Vella, presupuesto 12 y CP 41010.
2. Mercadona 11,62 €, DIA 13,10 € y El Corte Inglés con incidencia de múltiplos de seis.
3. Cambio de Font Vella a seis unidades, aviso de desactualización y nueva comparación con totales 15,47 €, 16,75 € y 21,01 €.
4. Consulta de fechas y enlaces en Ver precios y fuentes.

La confirmación es una comprobación manual realizada por Manuel. La petición POST fue comprobada por el agente mediante HTTP; carece de confirmación específica de inspección de la pestaña Red del navegador. Los escenarios manuales adicionales de zona sin datos, cantidades inválidas y límites de presupuesto quedan disponibles como comprobaciones complementarias; sus verificaciones automatizadas y de API conservan el alcance descrito arriba.

Este documento acredita los ámbitos indicados. La búsqueda geográfica externa, la auditoría exhaustiva de seguridad y la revisión independiente siguen pendientes según sus propios alcances.
