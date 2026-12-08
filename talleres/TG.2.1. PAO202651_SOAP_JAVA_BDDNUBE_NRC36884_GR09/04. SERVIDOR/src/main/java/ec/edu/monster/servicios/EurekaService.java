package ec.edu.monster.servicios;

import ec.edu.monster.db.EurekaBankDao;
import ec.edu.monster.modelo.AgenciaDto;
import ec.edu.monster.modelo.CuentaDto;
import ec.edu.monster.modelo.EstablecimientoDto;
import ec.edu.monster.modelo.Movimiento;
import ec.edu.monster.modelo.PagoQrDto;
import ec.edu.monster.modelo.SolicitudTransferencia;
import ec.edu.monster.modelo.TasaCambioDto;
import ec.edu.monster.seguridad.SesionesActivas;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.util.List;

public final class EurekaService {
    private static final String EMPLEADO_DEPOSITO = "0001";
    private final EurekaBankDao dao = new EurekaBankDao();
    private final FrankfurterClient frankfurter = new FrankfurterClient();
    private final QrGenerator qrGenerator = new QrGenerator();

    public boolean iniciarSesion(String usuario, String contrasena) throws SQLException {
        if (usuario == null || usuario.isBlank() || usuario.length() > 30
                || contrasena == null || contrasena.isEmpty() || contrasena.length() > 1024) {
            return false;
        }
        return dao.autenticar(usuario.strip(), contrasena.toCharArray());
    }

    public String crearSesion(String usuario, String contrasena) throws SQLException {
        if (!iniciarSesion(usuario, contrasena)) return null;
        String usuarioNormalizado = usuario.strip();
        String codigoCliente = dao.obtenerCodigoCliente(usuarioNormalizado);
        return codigoCliente == null ? null : SesionesActivas.getInstancia().crear(usuarioNormalizado, codigoCliente);
    }

    public List<CuentaDto> traerCuentas(String token) {
        SesionesActivas.Sesion sesion = SesionesActivas.getInstancia().obtener(token);
        if (sesion == null) throw new SecurityException("Token ausente, inválido o caducado.");
        if (sesion.codigoCliente() == null) return List.of();
        try { return dao.traerCuentas(sesion.codigoCliente()); }
        catch (SQLException e) { throw new IllegalStateException("No se pudieron consultar las cuentas.", e); }
    }

    
    public int registrarRetiro(String token, String cuenta, BigDecimal importe) throws SQLException {
        SesionesActivas.Sesion sesion = SesionesActivas.getInstancia().obtener(token);
        if (sesion == null) throw new SecurityException("Token ausente, inválido o caducado.");
        if (sesion.codigoCliente() == null) return -1;
        if (cuenta == null || cuenta.isBlank() || cuenta.strip().length() > 8 || importe == null) {
            return -1;
        }

        BigDecimal importeNormalizado;
        try {
            importeNormalizado = importe.setScale(2, java.math.RoundingMode.UNNECESSARY);
        } catch (ArithmeticException e) {
            return -1;
        }

        if (importeNormalizado.compareTo(BigDecimal.ZERO) <= 0
                || importeNormalizado.compareTo(new BigDecimal("9999999999.99")) > 0) {
            return -1;
        }

        dao.registrarRetiro(cuenta.strip(), importeNormalizado, "0001", sesion.codigoCliente());
        return 1;
    }

    public boolean transferir(String token, String origen, String destino, BigDecimal importe, String claveOperacion)
            throws SQLException {
        SesionesActivas.Sesion sesion = SesionesActivas.getInstancia().obtener(token);
        if (sesion == null) throw new SecurityException("Token ausente, inválido o caducado.");
        if (sesion.codigoCliente() == null) return false;
        SolicitudTransferencia solicitud = new SolicitudTransferencia();
        solicitud.setCuentaOrigen(origen);
        solicitud.setCuentaDestino(destino);
        solicitud.setImporte(importe);
        solicitud.setClaveOperacion(claveOperacion);
        SolicitudTransferencia normalizada = TransferenciaValidator.normalizar(solicitud);
        return normalizada != null && dao.transferir(sesion.usuario(), sesion.codigoCliente(), normalizada);
    }

    public void cerrarSesion(String token) { SesionesActivas.getInstancia().revocar(token); }

    public List<Movimiento> traerMovimientos(String token, String cuenta) throws SQLException {
        SesionesActivas.Sesion sesion = SesionesActivas.getInstancia().obtener(token);
        if (sesion == null) throw new SecurityException("Token ausente, inválido o caducado.");
        if (sesion.codigoCliente() == null) return List.of();
        if (cuenta == null || cuenta.isBlank() || cuenta.strip().length() > 8) {
            return List.of();
        }
        return dao.traerMovimientos(cuenta.strip(), sesion.codigoCliente());
    }

    public int registrarDeposito(String token, String cuenta, BigDecimal importe) throws SQLException {
        SesionesActivas.Sesion sesion = SesionesActivas.getInstancia().obtener(token);
        if (sesion == null) throw new SecurityException("Token ausente, inválido o caducado.");
        if (sesion.codigoCliente() == null) return -1;
        if (cuenta == null || cuenta.isBlank() || cuenta.strip().length() > 8 || importe == null) {
            return -1;
        }

        BigDecimal importeNormalizado;
        try {
            importeNormalizado = importe.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException e) {
            return -1;
        }

        if (importeNormalizado.signum() <= 0 || importeNormalizado.precision() > 12) {
            return -1;
        }

        dao.registrarDeposito(cuenta.strip(), importeNormalizado, EMPLEADO_DEPOSITO, sesion.codigoCliente());
        return 1;
    }

    public TasaCambioDto convertirMoneda(String token, String origen, String destino, BigDecimal monto) {
        exigirSesion(token);
        return frankfurter.convertir(origen, destino, monto);
    }

    public List<AgenciaDto> listarAgencias(String token) throws SQLException {
        exigirSesion(token);
        return dao.listarAgenciasActivas();
    }

    public List<EstablecimientoDto> listarEstablecimientos(String token) throws SQLException {
        exigirSesion(token);
        return dao.listarEstablecimientos();
    }

    public EstablecimientoDto consultarQr(String token, String tokenQr) throws SQLException {
        exigirSesion(token);
        return dao.consultarQr(tokenQr);
    }

    public String generarQrBase64(String token, String tokenQr) {
        exigirSesion(token);
        return qrGenerator.generarPngBase64(tokenQr);
    }

    public PagoQrDto pagarConQr(String token, String cuentaOrigen, String tokenQr,
                                BigDecimal importe, String claveIdempotencia) throws SQLException {
        SesionesActivas.Sesion sesion = exigirSesion(token);
        if (sesion.codigoCliente() == null) {
            throw new SecurityException("Cliente no asociado a la sesión.");
        }
        if (cuentaOrigen == null || cuentaOrigen.isBlank() || tokenQr == null || tokenQr.isBlank() || importe == null) {
            throw new IllegalArgumentException("Cuenta origen, código QR e importe son obligatorios.");
        }
        BigDecimal importeNormalizado = importe.setScale(2, RoundingMode.HALF_UP);
        if (importeNormalizado.signum() <= 0) {
            throw new IllegalArgumentException("El importe del pago QR debe ser mayor que cero.");
        }
        String idemp = (claveIdempotencia == null || claveIdempotencia.isBlank())
                ? java.util.UUID.randomUUID().toString()
                : claveIdempotencia.strip();
        return dao.pagarConQr(sesion.codigoCliente(), cuentaOrigen.strip(), tokenQr, importeNormalizado, idemp);
    }

    public List<PagoQrDto> listarPagosQr(String token) throws SQLException {
        SesionesActivas.Sesion sesion = exigirSesion(token);
        if (sesion.codigoCliente() == null) return List.of();
        return dao.listarPagosQr(sesion.codigoCliente());
    }

    public boolean anularPagoQr(String token, String referencia) throws SQLException {
        SesionesActivas.Sesion sesion = exigirSesion(token);
        if (sesion.codigoCliente() == null || referencia == null || referencia.isBlank()) return false;
        return dao.anularPagoQr(sesion.codigoCliente(), referencia.strip());
    }

    private SesionesActivas.Sesion exigirSesion(String token) {
        SesionesActivas.Sesion sesion = SesionesActivas.getInstancia().obtener(token);
        if (sesion == null) throw new SecurityException("Token ausente, inválido o caducado.");
        return sesion;
    }
}
