package ec.edu.monster.db;

import com.mysql.cj.jdbc.MysqlDataSource;
import java.sql.Connection;
import java.sql.SQLException;
import javax.sql.DataSource;

public final class ConexionDB {
    private static final ConexionDB INSTANCIA = new ConexionDB();
    private static final String URL_POR_DEFECTO =
            "jdbc:mysql://127.0.0.1:3306/eurekabank_gr09?sslMode=DISABLED&allowPublicKeyRetrieval=true&serverTimezone=UTC";
    private static final String USER_POR_DEFECTO = "root";
    private static final String PASS_POR_DEFECTO = "rootroot";
    private final DataSource fuente;

    private ConexionDB() {
        MysqlDataSource mysql = new MysqlDataSource();
        String url = getParam("EUREKABANK_DB_URL", URL_POR_DEFECTO);
        mysql.setURL(url);
        fuente = mysql;
    }

    public static ConexionDB getInstancia() {
        return INSTANCIA;
    }

    public Connection getConnection() throws SQLException {
        String user = getParam("EUREKABANK_DB_USER", USER_POR_DEFECTO);
        String pass = getParam("EUREKABANK_DB_PASSWORD", PASS_POR_DEFECTO);
        return fuente.getConnection(user, pass);
    }

    private static String getParam(String variable, String defaultValue) {
        String valor = System.getenv(variable);
        if (valor == null || valor.isBlank()) {
            valor = System.getProperty(variable);
        }
        return (valor == null || valor.isBlank()) ? defaultValue : valor;
    }
}
