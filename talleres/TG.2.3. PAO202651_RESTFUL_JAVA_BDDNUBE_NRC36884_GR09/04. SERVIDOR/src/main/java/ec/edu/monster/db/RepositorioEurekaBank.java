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
}
