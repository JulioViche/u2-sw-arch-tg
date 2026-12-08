package ec.edu.monster.ws;

import ec.edu.monster.modelo.AgenciaDto;
import ec.edu.monster.modelo.CuentaDto;
import ec.edu.monster.modelo.EstablecimientoDto;
import ec.edu.monster.modelo.Movimiento;
import ec.edu.monster.modelo.PagoQrDto;
import ec.edu.monster.modelo.TasaCambioDto;
import ec.edu.monster.servicios.EurekaService;
import jakarta.jws.WebMethod;
import jakarta.jws.WebParam;
import jakarta.jws.WebResult;
import jakarta.jws.WebService;
import jakarta.xml.ws.WebServiceException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

@WebService(serviceName = "WSEureka", targetNamespace = "http://ws.monster.edu.ec/")
public class WSEureka {
    private static final Logger LOGGER = Logger.getLogger(WSEureka.class.getName());
    private final EurekaService service = new EurekaService();

    @WebMethod(operationName = "login")
    @WebResult(name = "login")
    public int iniciarSesion(
            @WebParam(name = "usuario") String usuario,
            @WebParam(name = "contrasena") String contrasena) {
        try {
            return service.iniciarSesion(usuario, contrasena) ? 1 : -1;
        } catch (SQLException | RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Error al iniciar sesión.", e);
            return -1;
        }
    }

    @WebMethod(operationName = "crearSesion")
    @WebResult(name = "token")
    public String crearSesion(
            @WebParam(name = "usuario") String usuario,
            @WebParam(name = "contrasena") String contrasena) {
        try {
            return service.crearSesion(usuario, contrasena);
        } catch (SQLException | RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Error al crear sesión segura.", e);
            return null;
        }
    }

    @WebMethod(operationName = "traerCuentas")
    @WebResult(name = "cuenta")
    public List<CuentaDto> traerCuentas(@WebParam(name = "token") String token) {
        try { return service.traerCuentas(token); }
        catch (SecurityException e) { throw new WebServiceException(e.getMessage()); }
        catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Error al consultar cuentas.", e);
            throw new WebServiceException("No se pudieron consultar las cuentas.", e);
        }
    }

    @WebMethod(operationName = "traerMovimientos")
    @WebResult(name = "movimiento")
    public List<Movimiento> traerMovimientos(@WebParam(name = "token") String token, @WebParam(name = "cuenta") String cuenta) {
        try {
            return service.traerMovimientos(token, cuenta);
        } catch (SecurityException e) {
            throw new WebServiceException(e.getMessage());
        } catch (SQLException | RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Error al consultar movimientos.", e);
            throw new WebServiceException("No se pudieron consultar los movimientos.", e);
        }
    }

    @WebMethod(operationName = "regDeposito")
    @WebResult(name = "resultado")
    public int regDeposito(
            @WebParam(name = "token") String token,
            @WebParam(name = "cuenta") String cuenta,
            @WebParam(name = "importe") BigDecimal importe) {
        try {
            return service.registrarDeposito(token, cuenta, importe);
        } catch (SecurityException e) {
            throw new WebServiceException(e.getMessage());
        } catch (SQLException | RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Error al registrar el depósito.", e);
            return -1;
        }
    }

    
    @WebMethod(operationName = "regRetiro")
    @WebResult(name = "resultado")
    public int registrarRetiro(
            @WebParam(name = "token") String token,
            @WebParam(name = "cuenta") String cuenta,
            @WebParam(name = "importe") BigDecimal importe) {
        try {
            return service.registrarRetiro(token, cuenta, importe);
        } catch (SecurityException e) {
            throw new WebServiceException("Token ausente, inválido o caducado.", e);
        } catch (SQLException | RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Error al registrar retiro.", e);
            return -1;
        }
    }

    @WebMethod(operationName = "transferir")
    @WebResult(name = "resultado")
    public int transferir(
            @WebParam(name = "token") String token,
            @WebParam(name = "cuentaOrigen") String cuentaOrigen,
            @WebParam(name = "cuentaDestino") String cuentaDestino,
            @WebParam(name = "importe") BigDecimal importe,
            @WebParam(name = "claveOperacion") String claveOperacion) {
        try {
            return service.transferir(token, cuentaOrigen, cuentaDestino, importe, claveOperacion) ? 1 : -1;
        } catch (SecurityException e) {
            throw new WebServiceException(e.getMessage());
        } catch (SQLException | RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Error al registrar la transferencia.", e);
            return -1;
        }
    }

    @WebMethod(operationName = "cerrarSesion")
    @WebResult(name = "resultado")
    public int cerrarSesion(@WebParam(name = "token") String token) {
        service.cerrarSesion(token);
        return 1;
    }

    @WebMethod(operationName = "convertirMoneda")
    @WebResult(name = "tasaCambio")
    public TasaCambioDto convertirMoneda(
            @WebParam(name = "token") String token,
            @WebParam(name = "origen") String origen,
            @WebParam(name = "destino") String destino,
            @WebParam(name = "monto") BigDecimal monto) {
        try {
            return service.convertirMoneda(token, origen, destino, monto);
        } catch (SecurityException e) {
            throw new WebServiceException(e.getMessage());
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Error al convertir moneda.", e);
            throw new WebServiceException(e.getMessage(), e);
        }
    }

    @WebMethod(operationName = "listarAgencias")
    @WebResult(name = "agencia")
    public List<AgenciaDto> listarAgencias(@WebParam(name = "token") String token) {
        try {
            return service.listarAgencias(token);
        } catch (SecurityException e) {
            throw new WebServiceException(e.getMessage());
        } catch (SQLException | RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Error al listar agencias.", e);
            throw new WebServiceException("No se pudieron consultar las agencias.", e);
        }
    }

    @WebMethod(operationName = "listarEstablecimientos")
    @WebResult(name = "establecimiento")
    public List<EstablecimientoDto> listarEstablecimientos(@WebParam(name = "token") String token) {
        try {
            return service.listarEstablecimientos(token);
        } catch (SecurityException e) {
            throw new WebServiceException(e.getMessage());
        } catch (SQLException | RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Error al listar establecimientos.", e);
            throw new WebServiceException("No se pudieron consultar los establecimientos.", e);
        }
    }

    @WebMethod(operationName = "consultarQr")
    @WebResult(name = "establecimiento")
    public EstablecimientoDto consultarQr(
            @WebParam(name = "token") String token,
            @WebParam(name = "tokenQr") String tokenQr) {
        try {
            return service.consultarQr(token, tokenQr);
        } catch (SecurityException e) {
            throw new WebServiceException(e.getMessage());
        } catch (SQLException | RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Error al consultar código QR.", e);
            throw new WebServiceException("No se pudo consultar el código QR.", e);
        }
    }

    @WebMethod(operationName = "generarQrBase64")
    @WebResult(name = "qrBase64")
    public String generarQrBase64(
            @WebParam(name = "token") String token,
            @WebParam(name = "tokenQr") String tokenQr) {
        try {
            return service.generarQrBase64(token, tokenQr);
        } catch (SecurityException e) {
            throw new WebServiceException(e.getMessage());
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Error al generar imagen QR.", e);
            throw new WebServiceException(e.getMessage(), e);
        }
    }

    @WebMethod(operationName = "pagarConQr")
    @WebResult(name = "pagoQr")
    public PagoQrDto pagarConQr(
            @WebParam(name = "token") String token,
            @WebParam(name = "cuentaOrigen") String cuentaOrigen,
            @WebParam(name = "tokenQr") String tokenQr,
            @WebParam(name = "importe") BigDecimal importe,
            @WebParam(name = "claveIdempotencia") String claveIdempotencia) {
        try {
            return service.pagarConQr(token, cuentaOrigen, tokenQr, importe, claveIdempotencia);
        } catch (SecurityException e) {
            throw new WebServiceException(e.getMessage());
        } catch (SQLException | RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Error al procesar pago QR.", e);
            throw new WebServiceException(e.getMessage(), e);
        }
    }

    @WebMethod(operationName = "listarPagosQr")
    @WebResult(name = "pagoQr")
    public List<PagoQrDto> listarPagosQr(@WebParam(name = "token") String token) {
        try {
            return service.listarPagosQr(token);
        } catch (SecurityException e) {
            throw new WebServiceException(e.getMessage());
        } catch (SQLException | RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Error al listar pagos QR.", e);
            throw new WebServiceException("No se pudieron consultar los pagos QR.", e);
        }
    }

    @WebMethod(operationName = "anularPagoQr")
    @WebResult(name = "resultado")
    public int anularPagoQr(
            @WebParam(name = "token") String token,
            @WebParam(name = "referencia") String referencia) {
        try {
            return service.anularPagoQr(token, referencia) ? 1 : -1;
        } catch (SecurityException e) {
            throw new WebServiceException(e.getMessage());
        } catch (SQLException | RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Error al anular pago QR.", e);
            return -1;
        }
    }
}
