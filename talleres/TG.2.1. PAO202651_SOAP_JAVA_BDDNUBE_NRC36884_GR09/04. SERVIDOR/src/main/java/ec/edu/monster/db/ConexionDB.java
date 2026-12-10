package ec.edu.monster.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class ConexionDB {
    private static final ConexionDB INSTANCIA = new ConexionDB();
    private static final String URL_POR_DEFECTO =
            "jdbc:mysql://127.0.0.1:3306/eurekabank_gr09?sslMode=DISABLED&allowPublicKeyRetrieval=true&serverTimezone=UTC";
    private static final String USER_POR_DEFECTO = "root";
    private static final String PASS_POR_DEFECTO = "rootroot";

    private ConexionDB() {
    }

    private static String url() {
        return getParam("EUREKABANK_TG21_DB_URL", getParam("EUREKABANK_DB_URL", URL_POR_DEFECTO));
    }

    /** Conexión de la unidad de persistencia JPA: la misma base y credenciales que el acceso JDBC. */
    public static java.util.Map<String, String> propiedadesJpa() {
        return java.util.Map.of(
                "jakarta.persistence.jdbc.url", url(),
                "jakarta.persistence.jdbc.user", getParam("EUREKABANK_DB_USER", USER_POR_DEFECTO),
                "jakarta.persistence.jdbc.password", getParam("EUREKABANK_DB_PASSWORD", PASS_POR_DEFECTO));
    }

    public static ConexionDB getInstancia() {
        return INSTANCIA;
    }

    public Connection getConnection() throws SQLException {
        // Variable propia del taller primero: cada taller tiene su base en BDDNUBE; la genérica queda para uso local.
        String url = url();
        String user = getParam("EUREKABANK_DB_USER", USER_POR_DEFECTO);
        String pass = getParam("EUREKABANK_DB_PASSWORD", PASS_POR_DEFECTO);

        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("No se encontró el controlador JDBC de MySQL.", e);
        }

        return DriverManager.getConnection(url, user, pass);
    }

    private static String getParam(String name, String defaultValue) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            value = System.getProperty(name);
        }
        return (value == null || value.isBlank()) ? defaultValue : value;
    }
}
