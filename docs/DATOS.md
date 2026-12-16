# Base de datos y catálogo

## Carga de una instalación nueva


Spring prepara la estructura y los 20 productos con 56 precios de los SQL. Después, `CatalogoInicializador.completarCatalogo` recorre estos seis recursos que Maven empaqueta desde `specs`. La tienda y el menú clásico funcionan sin cuenta de administrador. El ejemplo sintético y la plantilla se reservan para la importación manual.

| Orden y archivo | Productos nuevos | Precios nuevos |
|---|---:|---:|
| 1. [Catálogo general](../specs/006-catalogo-general/catalogo_general.csv) | 100 | 300 |
| 2. [Ampliación de 23](../specs/006-catalogo-general/ampliacion_23.csv) | 23 | 69 |
| 3. [Ampliación de 11](../specs/006-catalogo-general/ampliacion_11.csv) | 11 | 33 |
| 4. [Básicos](../specs/009-ingredientes/basicos.csv) | 8 | 24 |
| 5. [Ingredientes](../specs/011-recetario/ingredientes.csv) | 27 | 81 |
| 6. [Ampliación del recetario](../specs/012-recetario-ampliado/ampliacion.csv) | 11 | 33 |

La instalación de referencia queda en **200 productos, 596 precios y tres cadenas**. Cuatro combinaciones carecen de precio. El recetario contiene 58 platos y 55 formatos de ingredientes. Los precios son por cadena y no indican existencias en la sucursal.

### Actualizaciones y reinicios

- Spring reconoce sus bases de ejemplo por `modo_ejemplo`. Para una muestra anterior sin esa marca, comprueba los 20 productos, las 20 marcas originales y las tres cadenas. La marca `ampliar_muestra` conserva la decisión durante la migración. Las bases personalizadas sin estas condiciones mantienen sus datos.
- Cada lote usa la validación del importador y una transacción independiente. El recibo SHA-256 evita repetir un archivo ya confirmado. Si el arranque se interrumpe, el siguiente retoma los lotes pendientes. Tras el sexto se registra `catalogo_csv_v1`. Reiniciar no restaura bajas ni sustituye ediciones. La actividad automática figura como `sistema-inicial`.
- Si hay un conflicto de datos en un lote pendiente, se revierte ese lote y se detiene el arranque. Revisar el dato en conflicto antes de reiniciar. No retirar recibos ni borrar el esquema. Las incorporaciones posteriores se revisan y confirman en **Administración → Importar CSV**.
- Cada ordenador usa su MySQL. Git distribuye los ficheros de referencia. Los cambios locales posteriores permanecen en la base de cada equipo.

## Modelo de datos

La tabla intermedia precio_producto representa la relación de muchos a muchos entre productos y cadenas. Cada observación conserva fecha, fuente y condiciones de compra. Separar las categorías y tiendas evita repetir sus datos. Los precios se almacenan en DECIMAL. El identificador de un producto se mantiene aunque se edite su ficha. Los cambios conservan instantáneas JSON para poder consultarse tras una baja.

```mermaid
erDiagram
    categoria o|--o{ producto : clasifica
    producto ||--o{ precio_producto : tiene
    tienda ||--o{ precio_producto : ofrece
    categoria {
        varchar nombre PK
    }
    producto {
        bigint id PK
        varchar nombre
        varchar marca
        decimal contenido
        varchar unidad_medida
        int unidades_pack
        varchar ean
        varchar imagen_url
        varchar categoria FK
        bigint version
    }
    tienda {
        bigint id PK
        varchar nombre
    }
    precio_producto {
        bigint id PK
        bigint producto_id FK
        bigint tienda_id FK
        decimal precio
        date fecha_consulta
        char codigo_postal
        varchar fuente_url
        int multiplo_compra
        bigint version
    }
    cambio_catalogo {
        bigint id PK
        varchar entidad
        bigint entidad_id
        varchar accion
        varchar usuario
        timestamp instante
        json anterior
        json posterior
    }
    importacion_csv {
        bigint id PK
        char sha256
        int version_formato
        varchar usuario
        timestamp instante
        int filas
        int productos_creados
        int precios_creados
        int filas_sin_cambios
    }
    inicializacion_catalogo {
        varchar operacion PK
        timestamp completada
    }
```

El historial, los recibos y el control de arranque se gestionan por separado. La pareja entidad e identificador del historial permite consultar bajas sin exigir una clave foránea hacia el registro eliminado.

Maven empaqueta los nueve [scripts SQL](../database/). CatalogoInicializador coordina el arranque con un bloqueo de MySQL y registra las operaciones aplicadas. Los scripts 03 y 04 introducen datos iniciales. Evitar ejecutarlos a mano en una base con cambios. Las restricciones y tipos completos están en los scripts.

## Referencias y atribución

### Ampliación del catálogo general · 14 de diciembre de 2026

Se buscaron hasta 500 altas. Se aceptaron 23 tras contrastar marca, variedad, cantidad y pack de las tres cadenas, excluyendo referencias ya registradas y formatos dudosos. La comparación es documental, sin verificación por EAN ni inventario de sucursal. Cada fila conserva precio orientativo, fecha y fuente. Las fotografías proceden de las fichas de Mercadona. Se supone venta por unidad de pack.

El segundo lote añade 23 productos y 69 precios sobre las 120 referencias anteriores. Para verificarlo se puede buscar Cacaolat y consultar las tres cadenas. Al revisar ese mismo CSV en Gestión, el importador recupera el recibo anterior.

Fuentes consultadas el 14 de diciembre de 2026. Catálogos de Mercadona y DIA y datos de [CholloSúper](https://chollosuper.com/datos) bajo [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). Se normalizaron unidades y categorías y se cruzaron referencias. La última columna enlaza las fichas de contraste. Los enlaces de cada tienda están en el CSV.

| Producto | Referencia DIA | Referencia El Corte Inglés |
|---|---|---|
| Yogur sabor fresa Danone | Yogur sabor fresa Danone 4 x 120 g | [yogur sabor fresa sin gluten pack 4 unidades 120 g - Danone](https://chollosuper.com/precio/yogur-sabor-a-fresa-danone-pack-4x120-g-p4182) |
| Bífidus natural probióticos Activia 0% MG  0% azúcares añadidos | Bífidus natural desnatado Activia 8 x 120 g | [Zero bífidus natural desnatado 0% m.g. pack 8 unidades 120 g pack ahorro - Danone Activia](https://chollosuper.com/precio/activia-0-natural-pack-de-8-8-x-120-gr-p4069) |
| Cerveza especial San Miguel | Cerveza San Miguel pack 12 x 33 cl | [cerveza rubia especial pack 12 latas 33 cl - San Miguel](https://chollosuper.com/precio/san-miguel-cerveza-p810) |
| Cava semi seco Freixenet | Cava semiseco Freixenet Carta Nevada 75 cl | [Premium cava semiseco botella 75 cl - Freixenet Carta Nevada](https://chollosuper.com/precio/cava-semi-seco-freixenet-carta-nevada-botella-75-cl-p941) |
| Desodorante roll-on Zero Sanex | Desodorante roll-on extra control zero Sanex 50 ml | [desodorante roll-on Zero% Extra Control 48h unisex envase 50 ml 0% alcohol y sales de aluminio - Sanex](https://chollosuper.com/precio/desodorante-control-sanex-zero-roll-on-50-ml-p2402) |
| Ginebra Dry Gin Seagram's | Ginebra Seagram's 70 cl | [ginebra Dry Gin botella 70 cl - Seagram's](https://chollosuper.com/precio/ginebra-seagram-s-70-cl-p891) |
| Desodorante roll-on Sensitive Byly | Desodorante roll-on sensitive Byly 50 ml | [desodorante roll-on Sensitive sin perfume con seda envase 50 ml - Byly](https://chollosuper.com/precio/desodorante-sensitive-byly-roll-on-50-ml-p2392) |
| Mayonesa Hellmann's | Mayonesa Hellmann's 450 ml | [mayonesa sin gluten sin lactosa formato ahorro frasco 450 ml - Hellmann's](https://chollosuper.com/precio/mayonesa-hellmann-s-p92) |
| Dentífrico Blanqueante Sensodyne | Pasta de dientes blanqueante Sensodyne 75 ml | [pasta de dientes blanqueante tubo 75 ml - Sensodyne](https://chollosuper.com/precio/sensodyne-pasta-amb-fluor-dents-sensibles-p8982) |
| Dentífrico Max White Colgate | Pasta de dientes blanqueadora Colgate Max White One 75 ml | [pasta de dientes blanqueadora One tubo 75 ml - Colgate Max White](https://chollosuper.com/precio/dentifrico-max-white-one-colgate-tubo-75-ml-p8984) |
| Crema corporal Nivea | Crema corporal hidratante Nivea 250 ml | [Creme crema corporal lata 250 ml - Nivea](https://chollosuper.com/precio/crema-corporal-nivea-lata-250-ml-p9189) |
| Dentífrico Repair & Protect Sensodyne | Pasta de dientes repair & protect Sensodyne 75 ml | [pasta de dientes Repair & Proctect menta tubo 75 ml - Sensodyne](https://chollosuper.com/precio/pasta-de-dientes-sensodyne-75ml-repair-p8996) |
| Chocolate puro Valor | Chocolate puro Valor 300 g | [chocolate puro con cacao natural y sin gluten tableta 300 g - Valor](https://chollosuper.com/precio/chocolate-puro-valor-p622) |
| Batido de cacao Cacaolat | Batido de chocolate Cacaolat botella 1 L | [batido de cacao sin gluten botella 1 l - Cacaolat](https://chollosuper.com/precio/batido-de-cacao-cacaolat-botella-1-litro-p2994) |
| Cerveza doble malta Voll-Damm | Cerveza doble malta Voll Damm 33 cl | [cerveza rubia extra doble malta lata 33 cl - Voll Damm](https://chollosuper.com/precio/cerveza-voll-damm-7-2o-p807) |
| Fabada asturiana Litoral | Fabada asturiana Litoral 420 g | [fabada asturiana sin gluten lata 420 g - Litoral](https://chollosuper.com/precio/fabada-asturiana-litoral-p4024) |
| Café soluble natural Nescafé classic | Café soluble natural Nescafé 100 g | [café soluble natural intensidad 8 frasco 100 g - Nescafe Classic](https://chollosuper.com/precio/cafe-nescafe-natural-100gr-p9785) |
| Bebida cider con gas Ladrón de manzanas | Cider Ladrón de manzanas 25 cl | [cider de manzana botella 25 cl - Ladron De Manzanas](https://chollosuper.com/precio/cider-de-manzana-botella-25-cl-ladron-de-manzanas-p39206) |
| Whisky escocés Black Label Johnnie Walker | Whisky black label Johnnie Walker 70 cl | [Black Label whisky escocés 12 años botella 70 cl - Johnnie Walker](https://chollosuper.com/precio/whisky-johnnie-walker-70-cl-p11711) |
| Agua mineral con gas grande Fonter | Agua mineral con gas Fonter 1 L | [agua mineral natural con gas botella 1 l - Fonter](https://chollosuper.com/precio/agua-mineral-con-gas-fonter-botella-1-litro-p7997) |
| Vino blanco semidulce Diamante DO Rioja | Vino blanco semidulce D.O. Rioja Diamante 75 cl | [vino blanco semidulce DOCa Rioja botella 75 cl - Diamante](https://chollosuper.com/precio/vino-blanco-semi-rioja-diamante-botella-75-cl-p8491) |
| Bebida energética Mango Loco Juiced Monster Energy | Monster mango loco 500 ml | [Mango Loco bebida energética con taurina y ginseng lata 50 cl - Monster Energy](https://chollosuper.com/precio/bebida-energetica-mango-loco-lata-0-5-l-p226) |
| Vino tinto crianza Viña Albali DO Valdepeñas | Vino tinto crianza D.O. Valdepeñas Viña Albalí 75 cl | [vino tinto crianza DO Valdepeñas botella 75 cl - Viña Albali](https://chollosuper.com/precio/vino-tinto-crianza-d-o-valdepenas-vina-albali-botella-75-cl-p8391) |
