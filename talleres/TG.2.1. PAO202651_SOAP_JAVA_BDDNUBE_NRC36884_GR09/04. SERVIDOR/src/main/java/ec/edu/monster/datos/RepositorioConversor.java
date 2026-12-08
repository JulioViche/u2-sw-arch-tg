package ec.edu.monster.datos;

import java.security.MessageDigest;
import java.security.spec.KeySpec;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Base64;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Acceso JDBC a la base MySQL en la nube (BDDNUBE).
 * La conexión se toma de las variables de entorno DB_URL, DB_USER y DB_PASSWORD.
 * Proyecto: TG.2.1 SOAP Java BDDNUBE - Grupo: GR09
 */
public final class RepositorioConversor {

    private static final Logger LOG = Logger.getLogger(RepositorioConversor.class.getName());

    static {
        // Payara no registra solo el driver empaquetado en el WAR.
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            LOG.log(Level.SEVERE, "Driver MySQL no disponible", e);
        }
    }

    private RepositorioConversor() {
    }

    private static Connection conectar() throws SQLException {
        String url = System.getenv("DB_URL");
        if (url == null || url.isBlank()) {
            url = "jdbc:mysql://localhost:3306/conuni_soap_java?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
        }
        return DriverManager.getConnection(url, System.getenv("DB_USER"), System.getenv("DB_PASSWORD"));
    }

    /** Verifica usuario y clave contra la tabla usuarios (hash PBKDF2). */
    public static boolean validarCredenciales(String usuario, String clave) {
        if (usuario == null || clave == null || usuario.isBlank()) {
            return false;
        }
        String sql = "SELECT password_hash FROM usuarios WHERE username = ? AND activo = 1";
        try (Connection cn = conectar(); PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, usuario.trim());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && verificarHash(rs.getString(1), clave);
            }
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "No se pudo validar credenciales en la base de datos", e);
            return false;
        }
    }

    /** Registra una conversión exitosa en el historial. Un fallo no impide responder al cliente. */
    public static void registrarConversion(String magnitud, double valor, String origen, String destino, double resultado) {
        String sql = "INSERT INTO conversiones (magnitud, valor, unidad_origen, unidad_destino, resultado) VALUES (?, ?, ?, ?, ?)";
        try (Connection cn = conectar(); PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, magnitud);
            ps.setDouble(2, valor);
            ps.setString(3, origen);
            ps.setString(4, destino);
            ps.setDouble(5, resultado);
            ps.executeUpdate();
        } catch (SQLException e) {
            LOG.log(Level.WARNING, "No se pudo registrar la conversión en el historial", e);
        }
    }

    /** Formato: pbkdf2-sha256$iteraciones$salBase64$hashBase64 */
    static boolean verificarHash(String almacenado, String clave) {
        try {
            String[] partes = almacenado.split("\\$");
            if (partes.length != 4 || !"pbkdf2-sha256".equals(partes[0])) {
                return false;
            }
            int iteraciones = Integer.parseInt(partes[1]);
            byte[] sal = Base64.getDecoder().decode(partes[2]);
            byte[] esperado = Base64.getDecoder().decode(partes[3]);
            KeySpec spec = new PBEKeySpec(clave.toCharArray(), sal, iteraciones, esperado.length * 8);
            byte[] calculado = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            return MessageDigest.isEqual(esperado, calculado);
        } catch (Exception e) {
            return false;
        }
    }
}
