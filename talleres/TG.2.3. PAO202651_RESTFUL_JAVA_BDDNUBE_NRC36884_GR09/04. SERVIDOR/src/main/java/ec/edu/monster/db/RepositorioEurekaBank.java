package ec.edu.monster.db;

import ec.edu.monster.modelo.AgenciaDto;
import ec.edu.monster.modelo.CuentaDto;
import ec.edu.monster.modelo.EstablecimientoDto;
import ec.edu.monster.modelo.Movimiento;
import ec.edu.monster.modelo.PagoQrDto;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

public interface RepositorioEurekaBank {
    boolean autenticar(String usuario, char[] contrasena) throws SQLException;
    String obtenerCodigoCliente(String usuario) throws SQLException;
    List<CuentaDto> traerCuentas(String codigoCliente) throws SQLException;
    List<Movimiento> traerMovimientos(String cuenta, String codigoCliente) throws SQLException;
    boolean registrarRetiro(String cuenta, BigDecimal importe, String codigoCliente) throws SQLException;
    boolean registrarDeposito(String cuenta, BigDecimal importe, String codigoCliente) throws SQLException;
    boolean transferir(String usuario, String codigoCliente, ec.edu.monster.modelo.SolicitudTransferencia solicitud) throws SQLException;

    default List<AgenciaDto> listarAgenciasActivas() throws SQLException { return List.of(); }
    default List<EstablecimientoDto> listarEstablecimientos() throws SQLException { return List.of(); }
    default PagoQrDto pagarConQr(String codigoCliente, String cuentaOrigen, String tokenQr,
                                 BigDecimal importe, String claveIdempotencia) throws SQLException {
        throw new UnsupportedOperationException("No implementado");
    }
    default List<PagoQrDto> listarPagosQr(String codigoCliente) throws SQLException { return List.of(); }
    default boolean anularPagoQr(String codigoCliente, String referencia) throws SQLException { return false; }
    default String obtenerRol(String usuario) throws SQLException { return "CLIENTE"; }
    default java.util.Map<String, Object> obtenerPerfil(String codigoCliente) throws SQLException { return java.util.Map.of(); }
    default java.util.Map<String, Object> emitirCodigoQr(int idEstablecimiento) throws SQLException {
        throw new UnsupportedOperationException("No implementado");
    }
    default List<java.util.Map<String, Object>> listarCodigosQr() throws SQLException { return List.of(); }
    /** Cobro con QR dinámico: importe fijado en el servidor, vigencia corta y un solo pago. */
    default java.util.Map<String, Object> crearSolicitudPago(int idEstablecimiento, BigDecimal importe, String token) throws SQLException {
        throw new UnsupportedOperationException("No implementado");
    }
    /** Datos del cobro dinámico con ese token, o null si no existe. */
    default java.util.Map<String, Object> resolverSolicitudPago(String token) throws SQLException { return null; }
    default java.util.Map<String, Object> registrarEstablecimiento(EstablecimientoDto datos) throws SQLException {
        throw new UnsupportedOperationException("No implementado");
    }
    /** Comercio ACTIVO dueño del QR ACTIVO con ese token, o null. */
    default EstablecimientoDto buscarEstablecimientoPorToken(String tokenQr) throws SQLException { return null; }
    /** Comprobante de un pago del cliente, o null si no existe o es de otro cliente. */
    default java.util.Map<String, Object> obtenerComprobante(String codigoCliente, String referencia) throws SQLException { return null; }
    default List<java.util.Map<String, Object>> listarClientes(String filtro) throws SQLException { return List.of(); }
    /** Detalle del cliente con sus cuentas, o null si no existe. */
    default java.util.Map<String, Object> obtenerCliente(String codigo) throws SQLException { return null; }
    /** Datos validados del cliente nuevo (claves: paterno, materno, nombre, dni, ciudad, direccion, telefono, correo, usuario, moneda). */
    default java.util.Map<String, Object> registrarCliente(java.util.Map<String, String> datos, String hashContrasena) throws SQLException {
        throw new UnsupportedOperationException("No implementado");
    }
}
