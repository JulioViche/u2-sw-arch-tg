package com.eurekabank.config;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.jpa.boot.spi.Bootstrap;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/**
 * Administra una unica instancia de EntityManagerFactory para toda la aplicacion.
 * La conexión usa los valores locales por defecto o la configuración externa.
 */
public final class JpaUtil {

    private static final String PERSISTENCE_UNIT = "EurekaBankPU";
    private static final String UTF8_JDBC = "characterEncoding=UTF-8&connectionCollation=utf8mb4_unicode_ci";
    private static volatile EntityManagerFactory factory;

    private JpaUtil() {
    }

    private static EntityManagerFactory getFactory() {
        if (factory == null || !factory.isOpen()) {
            synchronized (JpaUtil.class) {
                if (factory == null || !factory.isOpen()) {
                    factory = crearFactory(cargarPropiedadesOverride());
                }
            }
        }
        return factory;
    }

    private static EntityManagerFactory crearFactory(Map<String, Object> propiedades) {
        // Payara no debe inicializar esta unidad antes de que JpaUtil cargue la conexión.
        return Bootstrap.getEntityManagerFactoryBuilder(
            JpaUtil.class.getResource("/eurekabank/META-INF/persistence.xml"),
            PERSISTENCE_UNIT,
            propiedades
        ).build();
    }

    /**
     * Lee propiedades de conexion desde propiedades JVM, variables de entorno o un unico archivo .env.
     * Si el archivo trae MYSQL_* construye la URL local; si trae RDS_ENDPOINT construye la URL de AWS.
     */
    private static Map<String, Object> cargarPropiedadesOverride() {
        Map<String, Object> props = new HashMap<>();
        Map<String, String> valores = resolverConexion(cargarArchivoEnv());
        putIfPresent(props, valores, "jakarta.persistence.jdbc.driver", "DB_DRIVER");
        putIfPresent(props, valores, "jakarta.persistence.jdbc.url", "DB_URL");
        putIfPresent(props, valores, "jakarta.persistence.jdbc.user", "DB_USER");
        putIfPresent(props, valores, "jakarta.persistence.jdbc.password", "DB_PASSWORD");
        putIfPresent(props, valores, "hibernate.connection.trustCertificateKeyStoreUrl", "DB_TRUSTSTORE_URL");
        putIfPresent(props, valores, "hibernate.connection.trustCertificateKeyStoreType", "DB_TRUSTSTORE_TYPE");
        putIfPresent(props, valores, "hibernate.connection.trustCertificateKeyStorePassword", "DB_TRUSTSTORE_PASSWORD");
        if (props.containsKey("hibernate.connection.trustCertificateKeyStoreUrl")) {
            props.putIfAbsent("hibernate.connection.trustCertificateKeyStoreType", "PKCS12");
        }
        putIfPresent(props, valores, "hibernate.dialect", "HIBERNATE_DIALECT");
        putIfPresent(props, valores, "hibernate.hbm2ddl.auto", "HIBERNATE_HBM2DDL_AUTO");
        putIfPresent(props, valores, "hibernate.show_sql", "HIBERNATE_SHOW_SQL");
        return props;
    }

    private static Map<String, String> resolverConexion(Map<String, String> archivo) {
        Map<String, String> valores = new HashMap<>(archivo);
        if (valor(valores, "DB_URL") != null) {
            return valores;
        }
        String nombre = valorO(valores, "eurekabank_db", "DB_NAME", "MYSQL_DATABASE");
        String puerto = valorO(valores, "3306", "DB_PORT", "MYSQL_PORT");
        String rds = valor(valores, "RDS_ENDPOINT", "DB_HOST");
        if (rds != null) {
            valores.put("DB_URL", "jdbc:mysql://" + rds + ":" + puerto + "/" + nombre
                + "?sslMode=VERIFY_IDENTITY&fallbackToSystemTrustStore=false&fallbackToSystemKeyStore=false"
                + "&serverTimezone=UTC&" + UTF8_JDBC);
            return valores;
        }
        String mysql = valor(valores, "MYSQL_DATABASE");
        if (mysql != null) {
            String host = valorO(valores, "localhost", "MYSQL_HOST");
            valores.put("DB_URL", "jdbc:mysql://" + host + ":" + valorO(valores, "3306", "MYSQL_PORT")
                + "/" + mysql + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&" + UTF8_JDBC);
            ponerSiFalta(valores, "DB_USER", valor(valores, "MYSQL_USER"));
            ponerSiFalta(valores, "DB_PASSWORD", valor(valores, "MYSQL_PASSWORD"));
        }
        return valores;
    }

    private static void ponerSiFalta(Map<String, String> valores, String clave, String nuevo) {
        if (nuevo != null && valor(valores, clave) == null) {
            valores.put(clave, nuevo);
        }
    }

    private static String valor(Map<String, String> valores, String... claves) {
        for (String clave : claves) {
            String texto = valores.get(clave);
            if (texto != null && !texto.isBlank()) {
                return texto;
            }
        }
        return null;
    }

    private static String valorO(Map<String, String> valores, String defecto, String... claves) {
        String texto = valor(valores, claves);
        return texto == null ? defecto : texto;
    }

    private static Map<String, String> cargarArchivoEnv() {
        String ruta = System.getProperty("eurekabank.env.file");
        if (ruta == null || ruta.isBlank()) {
            ruta = System.getenv("EUREKABANK_ENV_FILE");
        }
        if (ruta != null && !ruta.isBlank()) {
            Path archivo = Path.of(ruta);
            if (!Files.exists(archivo)) {
                throw new IllegalStateException("No se pudo leer el archivo .env de EurekaBank: " + archivo);
            }
            return leerEnv(archivo);
        }
        String dominio = System.getProperty("com.sun.aas.instanceRoot");
        if (dominio != null && !dominio.isBlank()) {
            Path archivoDominio = Path.of(dominio, "config", ".env");
            if (Files.exists(archivoDominio)) {
                return leerEnv(archivoDominio);
            }
        }
        for (Path candidato : candidatosEnv()) {
            if (Files.exists(candidato)) {
                return leerEnv(candidato);
            }
        }
        return Map.of();
    }

    private static List<Path> candidatosEnv() {
        LinkedHashSet<Path> directorios = new LinkedHashSet<>();
        for (String propiedad : new String[]{"user.dir", "basedir"}) {
            String texto = System.getProperty(propiedad);
            if (texto != null && !texto.isBlank()) {
                directorios.add(Path.of(texto).toAbsolutePath().normalize());
            }
        }
        directorios.add(Path.of("").toAbsolutePath().normalize());
        List<Path> candidatos = new ArrayList<>();
        for (Path directorio : directorios) {
            Path actual = directorio;
            for (int nivel = 0; nivel < 4 && actual != null; nivel++) {
                candidatos.add(actual.resolve(".env"));
                actual = actual.getParent();
            }
        }
        return candidatos;
    }

    private static Map<String, String> leerEnv(Path archivo) {
        try {
            return parsear(Files.readAllLines(archivo, StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo leer el archivo .env de EurekaBank", e);
        }
    }

    private static Map<String, String> parsear(List<String> lineas) {
        Map<String, String> valores = new HashMap<>();
        for (String linea : lineas) {
            String texto = linea.trim();
            if (texto.isEmpty() || texto.startsWith("#")) continue;
            int separador = texto.indexOf('=');
            if (separador <= 0) throw new IllegalStateException("Formato inválido en archivo .env");
            String clave = texto.substring(0, separador).trim();
            String valor = texto.substring(separador + 1).trim();
            if (valor.startsWith("\"") || valor.startsWith("'")) {
                if (valor.length() < 2 || valor.charAt(valor.length() - 1) != valor.charAt(0)) {
                    throw new IllegalStateException("Comillas sin cerrar en archivo .env");
                }
                valor = valor.substring(1, valor.length() - 1);
            }
            valores.put(clave, valor);
        }
        return valores;
    }

    private static void putIfPresent(Map<String, Object> props, Map<String, String> archivo, String jpaKey, String envKey) {
        String value = System.getProperty(jpaKey);
        if (value == null || value.isBlank()) {
            value = System.getenv(envKey);
        }
        if (value == null || value.isBlank()) {
            value = archivo.get(envKey);
        }
        if (value != null && !value.isBlank()) {
            props.put(jpaKey, value);
        }
    }

    public static EntityManager getEntityManager() {
        return getFactory().createEntityManager();
    }

    /**
     * Reinicializa la fabrica con propiedades personalizadas (util para pruebas de integracion).
     */
    public static synchronized void initWithProperties(Map<String, Object> customProps) {
        close();
        factory = crearFactory(customProps);
    }

    public static synchronized void close() {
        if (factory != null && factory.isOpen()) {
            factory.close();
        }
        factory = null;
    }
}
