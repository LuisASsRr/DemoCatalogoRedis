# DemoCatalogoRedis

En Windows x64 con JDK 11 o superior, descarga el ZIP desde GitHub (Code > Download ZIP), descomprímelo y abre Iniciar.cmd. La primera ejecución necesita internet para obtener las bibliotecas y Redis. Las siguientes usan la copia local. También puedes abrir la carpeta que contiene pom.xml en NetBeans y elegir Ejecutar. Maven obtiene las dependencias automáticamente.

La demo usa Redis en 127.0.0.1:6380 si está disponible. En Windows x64 inicia su propio Redis temporal cuando hace falta y lo cierra al salir. Cada ejecución comienza con su propio catálogo simulado. Las entradas caducan a los 60 segundos.

## Guion de exposición

[Guía paso a paso: qué teclear, qué mostrar y qué decir](GUIA_EXPOSICION.md)

1. Consulta (opción 1) el ID 42. Verás un MISS y dos registros de stock para el mismo teclado, Centro=10 y Norte=4.
2. Repite la consulta. Verás un HIT y una sola lectura de la fuente para ese ID.
3. Consulta el ID 43. Su primera lectura es un MISS. Ahora ambos productos están en Redis.
4. Agrega stock (opción 3) al ID 42, sede 2 (Norte). Se invalida la copia del teclado.
5. Consulta el ID 43 antes de que pasen 60 segundos. Sigue dando HIT. Consulta el 42 y verás MISS, Centro=10 y Norte=5.
6. Usa la opción 2 para ver el TTL de cualquier ID. Después de que venza, vuelve a consultar para reconstruir su copia. Sal con 0.
