package com.eurekabank.config;

import java.lang.reflect.Method;
import java.lang.reflect.InvocationTargetException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

public class JpaUtilEnvTest {
    @Test
    public void cargaElArchivoYDaPrioridadALaPropiedadJvm(@TempDir Path dir) throws Exception {
        assumeTrue(System.getenv("DB_URL") == null && System.getenv("DB_PASSWORD") == null);
        Path env = dir.resolve(".env");
        Files.writeString(env, "# configuracion\nDB_URL=jdbc:mysql://rds/eurekabank_db?x=1&y=2\n"
            + "DB_USER=usuario_archivo\nDB_PASSWORD='clave=con#simbolos'\n");
        String oldFile = System.getProperty("eurekabank.env.file");
        String oldUser = System.getProperty("jakarta.persistence.jdbc.user");
        try {
            System.setProperty("eurekabank.env.file", env.toString());
            System.setProperty("jakarta.persistence.jdbc.user", "usuario_jvm");
            @SuppressWarnings("unchecked") Map<String, Object> properties = propiedades();
            assertEquals("jdbc:mysql://rds/eurekabank_db?x=1&y=2", properties.get("jakarta.persistence.jdbc.url"));
            assertEquals("usuario_jvm", properties.get("jakarta.persistence.jdbc.user"));
            assertEquals("clave=con#simbolos", properties.get("jakarta.persistence.jdbc.password"));
        } finally {
            if (oldFile == null) System.clearProperty("eurekabank.env.file");
            else System.setProperty("eurekabank.env.file", oldFile);
            if (oldUser == null) System.clearProperty("jakarta.persistence.jdbc.user");
            else System.setProperty("jakarta.persistence.jdbc.user", oldUser);
        }
    }

    @Test
    public void derivaConexionDockerDesdeVariablesMysql(@TempDir Path dir) throws Exception {
        assumeTrue(System.getenv("DB_URL") == null && System.getenv("DB_USER") == null
            && System.getenv("DB_PASSWORD") == null);
        Path env = dir.resolve(".env");
        Files.writeString(env, "MYSQL_DATABASE=eurekabank_db\nMYSQL_USER=eureka_app\nMYSQL_PASSWORD=eureka_dev_pass\n");
        String oldFile = System.getProperty("eurekabank.env.file");
        String oldUrl = System.getProperty("jakarta.persistence.jdbc.url");
        String oldUser = System.getProperty("jakarta.persistence.jdbc.user");
        String oldPassword = System.getProperty("jakarta.persistence.jdbc.password");
        try {
            System.setProperty("eurekabank.env.file", env.toString());
            System.clearProperty("jakarta.persistence.jdbc.url");
            System.clearProperty("jakarta.persistence.jdbc.user");
            System.clearProperty("jakarta.persistence.jdbc.password");
            @SuppressWarnings("unchecked") Map<String, Object> properties = propiedades();
            assertEquals("jdbc:mysql://localhost:3306/eurekabank_db?useSSL=false&allowPublicKeyRetrieval=true"
                + "&serverTimezone=UTC&characterEncoding=UTF-8&connectionCollation=utf8mb4_unicode_ci",
                properties.get("jakarta.persistence.jdbc.url"));
            assertEquals("eureka_app", properties.get("jakarta.persistence.jdbc.user"));
            assertEquals("eureka_dev_pass", properties.get("jakarta.persistence.jdbc.password"));
        } finally {
            restaurar("eurekabank.env.file", oldFile);
            restaurar("jakarta.persistence.jdbc.url", oldUrl);
            restaurar("jakarta.persistence.jdbc.user", oldUser);
            restaurar("jakarta.persistence.jdbc.password", oldPassword);
        }
    }

    @Test
    public void derivaConexionAwsDesdeEndpointRds(@TempDir Path dir) throws Exception {
        assumeTrue(System.getenv("DB_URL") == null && System.getenv("DB_USER") == null
            && System.getenv("DB_PASSWORD") == null);
        Path env = dir.resolve(".env");
        Files.writeString(env, "RDS_ENDPOINT=mi-rds.xxxxxx.us-east-1.rds.amazonaws.com\n"
            + "DB_NAME=eurekabank_db\nDB_USER=usuario_app\nDB_PASSWORD=secreto\n");
        String oldFile = System.getProperty("eurekabank.env.file");
        String oldUrl = System.getProperty("jakarta.persistence.jdbc.url");
        String oldUser = System.getProperty("jakarta.persistence.jdbc.user");
        String oldPassword = System.getProperty("jakarta.persistence.jdbc.password");
        try {
            System.setProperty("eurekabank.env.file", env.toString());
            System.clearProperty("jakarta.persistence.jdbc.url");
            System.clearProperty("jakarta.persistence.jdbc.user");
            System.clearProperty("jakarta.persistence.jdbc.password");
            @SuppressWarnings("unchecked") Map<String, Object> properties = propiedades();
            assertEquals("jdbc:mysql://mi-rds.xxxxxx.us-east-1.rds.amazonaws.com:3306/eurekabank_db"
                + "?sslMode=VERIFY_IDENTITY&fallbackToSystemTrustStore=false&fallbackToSystemKeyStore=false"
                + "&serverTimezone=UTC&characterEncoding=UTF-8&connectionCollation=utf8mb4_unicode_ci",
                properties.get("jakarta.persistence.jdbc.url"));
            assertEquals("usuario_app", properties.get("jakarta.persistence.jdbc.user"));
            assertEquals("secreto", properties.get("jakarta.persistence.jdbc.password"));
        } finally {
            restaurar("eurekabank.env.file", oldFile);
            restaurar("jakarta.persistence.jdbc.url", oldUrl);
            restaurar("jakarta.persistence.jdbc.user", oldUser);
            restaurar("jakarta.persistence.jdbc.password", oldPassword);
        }
    }

    @Test
    public void cargaElArchivoDelDominioPayara(@TempDir Path dir) throws Exception {
        assumeTrue(System.getenv("EUREKABANK_ENV_FILE") == null && System.getenv("DB_URL") == null);
        Path config = Files.createDirectories(dir.resolve("config"));
        Files.writeString(config.resolve(".env"), "DB_URL=jdbc:mysql://rds/dominio\n");
        String oldFile = System.getProperty("eurekabank.env.file");
        String oldDomain = System.getProperty("com.sun.aas.instanceRoot");
        String oldUrl = System.getProperty("jakarta.persistence.jdbc.url");
        try {
            System.clearProperty("eurekabank.env.file");
            System.clearProperty("jakarta.persistence.jdbc.url");
            System.setProperty("com.sun.aas.instanceRoot", dir.toString());
            @SuppressWarnings("unchecked") Map<String, Object> properties = propiedades();
            assertEquals("jdbc:mysql://rds/dominio", properties.get("jakarta.persistence.jdbc.url"));
        } finally {
            restaurar("eurekabank.env.file", oldFile);
            restaurar("com.sun.aas.instanceRoot", oldDomain);
            restaurar("jakarta.persistence.jdbc.url", oldUrl);
        }
    }

    @Test
    public void configuraTrustStorePkcs12PorDefectoDesdeEnv(@TempDir Path dir) throws Exception {
        Path env = dir.resolve(".env");
        Files.writeString(env, "DB_URL=jdbc:mysql://rds/eurekabank_db?sslMode=VERIFY_IDENTITY&fallbackToSystemKeyStore=false\n"
            + "DB_USER=app\nDB_PASSWORD=secreto\nDB_TRUSTSTORE_URL=file:///C:/ruta%20con%20espacios/rds.p12\n"
            + "DB_TRUSTSTORE_PASSWORD=changeit\n");
        String oldFile = System.getProperty("eurekabank.env.file");
        String oldTrustStore = System.getProperty("javax.net.ssl.trustStore");
        String oldType = System.getProperty("javax.net.ssl.trustStoreType");
        String oldPassword = System.getProperty("javax.net.ssl.trustStorePassword");
        try {
            System.setProperty("eurekabank.env.file", env.toString());
            System.clearProperty("javax.net.ssl.trustStore");
            System.clearProperty("javax.net.ssl.trustStoreType");
            System.clearProperty("javax.net.ssl.trustStorePassword");
            @SuppressWarnings("unchecked") Map<String, Object> properties = propiedades();
            assertEquals("jdbc:mysql://rds/eurekabank_db?sslMode=VERIFY_IDENTITY&fallbackToSystemKeyStore=false",
                properties.get("jakarta.persistence.jdbc.url"));
            assertEquals("file:///C:/ruta%20con%20espacios/rds.p12",
                properties.get("hibernate.connection.trustCertificateKeyStoreUrl"));
            assertEquals("PKCS12", properties.get("hibernate.connection.trustCertificateKeyStoreType"));
            assertEquals("changeit", properties.get("hibernate.connection.trustCertificateKeyStorePassword"));
            assertNull(System.getProperty("javax.net.ssl.trustStore"));
            assertNull(System.getProperty("javax.net.ssl.trustStoreType"));
            assertNull(System.getProperty("javax.net.ssl.trustStorePassword"));
        } finally {
            restaurar("eurekabank.env.file", oldFile);
            restaurar("javax.net.ssl.trustStore", oldTrustStore);
            restaurar("javax.net.ssl.trustStoreType", oldType);
            restaurar("javax.net.ssl.trustStorePassword", oldPassword);
        }
    }

    @Test
    public void fallaSiElArchivoExplicitoNoExiste(@TempDir Path dir) throws Exception {
        String oldFile = System.getProperty("eurekabank.env.file");
        try {
            System.setProperty("eurekabank.env.file", dir.resolve("no-existe").toString());
            InvocationTargetException error = assertThrows(InvocationTargetException.class, () -> propiedades());
            assertInstanceOf(IllegalStateException.class, error.getCause());
        } finally {
            restaurar("eurekabank.env.file", oldFile);
        }
    }

    private static void restaurar(String clave, String valor) {
        if (valor == null) System.clearProperty(clave);
        else System.setProperty(clave, valor);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> propiedades() throws Exception {
        Method method = JpaUtil.class.getDeclaredMethod("cargarPropiedadesOverride");
        method.setAccessible(true);
        return (Map<String, Object>) method.invoke(null);
    }
}
