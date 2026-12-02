# Cómo exponer Redis Cache con el catálogo en NetBeans

Al terminar la diapositiva **«Caso práctico: catálogo de productos»**, pregunta al público: **«Si dos personas consultan el mismo teclado, ¿cuántas veces tiene que leer la tienda su catálogo?»** Deja que respondan y abre la demo. [Diapositivas de la exposición](https://www.figma.com/slides/8JEj1syN3modGrPgsa6Jfl/Plantillas-de-Diapositivas--copia-)

## 1. Prepara la pantalla

1. En Windows de 64 bits con JDK 11 o superior, descarga y descomprime el proyecto. La primera ejecución necesita internet para descargar las dependencias.
2. En NetBeans, selecciona **Archivo → Abrir proyecto** y elige la carpeta que contiene `pom.xml`.
3. Haz clic derecho en **DemoCatalogoRedis → Ejecutar**. Si te pide la clase principal, selecciona `demo.Catalogo`.
4. Abre la ventana **Salida**. Cuando veas `Conexion con Redis: PONG`, puedes comenzar. Durante el ensayo, usa **0** para salir y vuelve a ejecutar el proyecto para empezar con el stock inicial.

## 2. Conecta el diagrama con el programa

En **«Arquitectura de Redis Cache»**, señala el backend, Redis y la fuente principal. Puedes decir: «En la diapositiva, una API recibe la consulta y MySQL guarda los productos. Aquí escribiré la consulta en la consola. Un catálogo en memoria representa la base de datos y Java se conecta a Redis para guardar y recuperar la copia temporal».

## 3. Haz la demostración

Pulsa **Enter** después de cada número. Por ejemplo, **1 → 42** significa elegir la opción **1** y luego introducir el ID **42**. Haz los pasos 1 y 2 seguidos. Desde la primera consulta del mouse hasta que vuelvas a consultarlo deben pasar menos de 60 segundos para que su copia siga disponible.

| Paso y diapositiva | Qué teclear | Qué mostrar y qué decir |
|---|---|---|
| 1. Flujo de una lectura con caché | **1 → 42** | Señala **CACHE MISS** y el contador **1**. «Pedí el teclado. Java buscó su clave en Redis. Como faltaba la copia, leyó el catálogo y guardó el resultado durante 60 segundos. El teclado tiene el mismo ID en ambas sedes: Centro tiene 10 unidades y Norte tiene 4». |
| 2. Cache hit y cache miss | **1 → 42** | Señala **CACHE HIT** y el contador, que sigue en **1**. «Es la segunda solicitud del teclado. Redis entregó la copia y nos ahorró otra lectura del catálogo». |
| 3. Ciclo de vida de una clave | **2 → 42** | Lee los segundos que aparezcan. «Este es el TTL, el tiempo de vida que le queda a la copia. Volver a leerla no reinicia el reloj». |
| 4. Caso práctico del catálogo | **1 → 43** | Señala **Mouse** y **CACHE MISS**. «El mouse tiene otro ID. Su primera consulta crea una copia independiente». |
| 5. Expiración e invalidación | **3 → 42 → 2** | El último **2** selecciona la sede **Norte**. «Llegó un teclado a Norte. Primero actualizamos el stock. Después eliminamos la copia del teclado, porque todavía mostraba cuatro unidades». |
| 6. Cache-aside | **1 → 43**, luego **1 → 42** | Compara las dos respuestas. «El mouse sigue dando HIT. El teclado da MISS y Java reconstruye su copia. Ahora Norte tiene **5**, Centro conserva **10** y las lecturas del teclado subieron a **2**». |
| 7. Expiración por tiempo | **2 → 42**. Espera los segundos indicados más uno. Repite **2 → 42** y luego **1 → 42**. | Señala **Sin copia en Redis** y después **CACHE MISS**. «Esta vez nadie actualizó el stock. La copia venció por tiempo. El catálogo conserva las cinco unidades de Norte y nos permite reconstruir la copia». |

Si tienes poco tiempo, cierra después del paso 6. Si el mouse da MISS mientras expones, recuerda que también tiene su propio TTL. Consúltalo otra vez enseguida para mostrar el HIT.

## 4. Cierra con el resultado

Pulsa **0** para salir. Retoma la pregunta inicial: «Hicimos dos consultas seguidas al teclado y el contador quedó en uno. Redis atendió la segunda. Luego cambiamos el stock y vimos cómo Java recuperó el valor actualizado para la siguiente consulta».

## Si te preguntan por el código

Abre el método `ejecutar` de [Catalogo.java](src/main/java/demo/Catalogo.java). En la opción **1**, `redis.get(clave)` busca la copia. Cuando devuelve `null`, Java obtiene los datos del catálogo y llama a `redis.setex(clave, 60, valor)`. En la opción **2**, `redis.ttl(clave)` consulta los segundos restantes. En la opción **3**, `redis.del(clave)` elimina la copia después de actualizar el stock.

**¿Por qué hay dos cantidades para el mismo ID?** El ID identifica al producto y la sede indica dónde está el stock. Redis guarda ambas cantidades juntas en la ficha del teclado. Por eso un cambio en Norte invalida la ficha completa del teclado y el mouse conserva su propia copia hasta que vence.
