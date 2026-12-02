package demo;

import java.io.InputStream;
import java.io.IOException;
import java.net.ServerSocket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Scanner;
import java.util.UUID;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.exceptions.JedisConnectionException;

public class Catalogo {
    static class Producto {
        final String nombre;
        final int precio;
        int centro, norte, lecturas;
        Producto(String nombre, int precio, int centro, int norte) {
            this.nombre = nombre;
            this.precio = precio;
            this.centro = centro;
            this.norte = norte;
        }
    }

    private final Map<String, Producto> productos = new LinkedHashMap<>();
    private final String sesion = "demo:" + UUID.randomUUID() + ":";

    Catalogo() {
        productos.put("42", new Producto("Teclado", 85, 10, 4));
        productos.put("43", new Producto("Mouse", 45, 8, 6));
        productos.put("44", new Producto("Monitor", 680, 3, 2));
    }

    void ejecutar(Jedis redis, Scanner entrada) {
        System.out.println("Conexion con Redis: " + redis.ping());
        while (true) {
            System.out.println("\n1. Consultar producto   2. Ver TTL   3. Agregar stock   0. Salir");
            if (!entrada.hasNextLine()) return;
            String opcion = entrada.nextLine().trim();
            if (opcion.equals("0")) return;
            if (!opcion.matches("[123]")) {
                System.out.println("Elige una opcion del menu.");
                continue;
            }
            productos.forEach((id, p) -> System.out.println(id + " - " + p.nombre));
            System.out.print("ID del producto: ");
            if (!entrada.hasNextLine()) return;
            String id = entrada.nextLine().trim();
            Producto p = productos.get(id);
            if (p == null) {
                System.out.println("ID desconocido.");
                continue;
            }
            String clave = sesion + "producto:" + id;
            switch (opcion) {
                case "1":
                    String valor = redis.get(clave);
                    if (valor == null) {
                        p.lecturas++;
                        valor = String.format("%s | S/ %d | Stock por sede: Centro=%d, Norte=%d",
                                p.nombre, p.precio, p.centro, p.norte);
                        redis.setex(clave, 60, valor);
                        System.out.println("CACHE MISS | Lectura de la fuente.");
                    } else {
                        System.out.println("CACHE HIT | Lectura de Redis.");
                    }
                    System.out.println(valor);
                    System.out.println("Lecturas de la fuente para ID " + id + ": " + p.lecturas);
                    break;
                case "2":
                    long ttl = redis.ttl(clave);
                    System.out.println(ttl < 0 ? "Sin copia en Redis." : "TTL: " + ttl + " s");
                    break;
                case "3":
                    System.out.print("Sede (1 Centro, 2 Norte): ");
                    if (!entrada.hasNextLine()) return;
                    String sede = entrada.nextLine().trim();
                    if (sede.equals("1")) p.centro++;
                    else if (sede.equals("2")) p.norte++;
                    else {
                        System.out.println("Sede desconocida.");
                        break;
                    }
                    redis.del(clave);
                    System.out.println("Unidad agregada. Copia invalidada para ID " + id + ".");
                    break;
                default: break;
            }
        }
    }

    public static void main(String[] args) throws Exception {
        Process servidor = null;
        int puerto = Integer.getInteger("demo.redis.port", 6380);
        try {
            try (Jedis prueba = new Jedis("127.0.0.1", puerto, 500)) {
                prueba.ping();
            } catch (JedisConnectionException sinServidor) {
                if (!System.getProperty("os.name").startsWith("Windows"))
                    throw new IOException("Inicia Redis en localhost:6380.", sinServidor);
                Path dir = Files.createTempDirectory("catalogo-redis-");
                Path exe = dir.resolve("redis-server.exe");
                dir.toFile().deleteOnExit();
                exe.toFile().deleteOnExit();
                try (InputStream binario = Catalogo.class.getResourceAsStream(
                        "/redis-server-5.0.14.1-windows-amd64.exe")) {
                    if (binario == null) throw new IOException("Falta la dependencia embedded-redis.");
                    Files.copy(binario, exe);
                }
                try (ServerSocket libre = new ServerSocket(0, 1, java.net.InetAddress.getLoopbackAddress())) {
                    puerto = libre.getLocalPort();
                }
                Path config = dir.resolve("demo.conf");
                config.toFile().deleteOnExit();
                Files.writeString(config, "bind 127.0.0.1\nport " + puerto + "\nsave \"\"\nappendonly no\n");
                servidor = new ProcessBuilder(exe.toString(), "demo.conf").directory(dir.toFile())
                        .redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
                Process local = servidor;
                Runtime.getRuntime().addShutdownHook(new Thread(local::destroy));
                for (int intento = 0; intento < 40 && local.isAlive(); intento++) {
                    try (Jedis prueba = new Jedis("127.0.0.1", puerto, 500)) {
                        prueba.ping();
                        break;
                    } catch (JedisConnectionException iniciando) {
                        Thread.sleep(50);
                    }
                }
            }
            try (Jedis redis = new Jedis("127.0.0.1", puerto); Scanner entrada = new Scanner(System.in)) {
                new Catalogo().ejecutar(redis, entrada);
            }
        } finally {
            if (servidor != null) {
                servidor.destroy();
                servidor.waitFor();
            }
        }
    }
}

