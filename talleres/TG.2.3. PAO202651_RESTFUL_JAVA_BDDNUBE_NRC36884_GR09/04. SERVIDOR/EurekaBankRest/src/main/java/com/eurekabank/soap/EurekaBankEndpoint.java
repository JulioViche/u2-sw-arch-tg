package com.eurekabank.soap;

import com.eurekabank.integration.QRGenerator;
import com.eurekabank.repository.CodigoQRRepository;
import com.eurekabank.repository.EstablecimientoRepository;
import com.eurekabank.repository.PagoRepository;
import com.eurekabank.security.CsrfUtil;
import com.eurekabank.security.SesionUsuario;
import com.eurekabank.service.*;
import com.eurekabank.soap.RespuestasSoap.*;
import jakarta.annotation.Resource;
import jakarta.jws.WebMethod;
import jakarta.jws.WebParam;
import jakarta.jws.WebResult;
import jakarta.jws.WebService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.xml.ws.WebServiceContext;
import jakarta.xml.ws.handler.MessageContext;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

@WebService(serviceName = "EurekaBankService", name = "EurekaBankPortType",
    portName = "EurekaBankPort", targetNamespace = EurekaBankEndpoint.NAMESPACE)
public class EurekaBankEndpoint {
    public static final String NAMESPACE = "urn:eurekabank:soap:v1";
    private static final System.Logger LOG = System.getLogger(EurekaBankEndpoint.class.getName());

    @Resource
    WebServiceContext contexto;
    private final HttpServletRequest solicitudDirecta;

    public EurekaBankEndpoint() {
        this.solicitudDirecta = null;
    }

    EurekaBankEndpoint(HttpServletRequest solicitudDirecta) {
        this.solicitudDirecta = solicitudDirecta;
    }

    private final AuthService auth = new AuthService();
    private final ClienteService clientes = new ClienteService();
    private final CuentaService cuentas = new CuentaService();
    private final MovimientoService movimientos = new MovimientoService();
    private final ConversionService conversion = new ConversionService();
    private final AgenciaService agencias = new AgenciaService();
    private final PagoService pagos = new PagoService();
    private final PagoRepository historial = new PagoRepository();
    private final QRService qr = new QRService();
    private final CodigoQRRepository codigos = new CodigoQRRepository();
    private final EstablecimientoRepository comercios = new EstablecimientoRepository();
    private final QRGenerator imagenQr = new QRGenerator();

    @WebMethod
    @WebResult(name = "sesion")
    public Sesion iniciarSesion(@WebParam(name = "usuario") String usuario,
                                @WebParam(name = "contrasena") String contrasena) throws EurekaBankFault {
        HttpServletRequest request = solicitud();
        var autenticado = operar(() -> auth.autenticar(usuario, contrasena));
        if (autenticado.isEmpty()) {
            throw EurekaBankFault.de("CREDENCIALES_INVALIDAS", "Usuario o contraseña incorrectos");
        }
        var cliente = autenticado.get();
        HttpSession sesion = SesionUsuario.iniciar(request, cliente);
        return new Sesion(cliente.getCliente().getNombreCompleto(), cliente.getRol(),
            (String) sesion.getAttribute(CsrfUtil.CSRF_SESSION_ATTR));
    }

    @WebMethod
    public void cerrarSesion(@WebParam(name = "csrfToken") String csrfToken) throws EurekaBankFault {
        autorizarCambio(sesion(), csrfToken).invalidate();
    }

    @WebMethod
    @WebResult(name = "perfil")
    public Perfil consultarPerfil() throws EurekaBankFault {
        Long id = clienteId(sesion());
        return operar(() -> new Perfil(clientes.obtenerPorId(id)));
    }

    @WebMethod
    @WebResult(name = "cuenta")
    public List<CuentaVista> listarCuentas() throws EurekaBankFault {
        Long id = clienteId(sesion());
        return operar(() -> cuentas.listarPorCliente(id).stream().map(CuentaVista::new).toList());
    }

    @WebMethod(exclude = true)
    public String prepararRegistroCuenta(String csrfToken) throws EurekaBankFault {
        HttpSession sesion = autorizarCambio(sesion(), csrfToken);
        synchronized (sesion) {
            String clave = UUID.randomUUID().toString();
            sesion.setAttribute("claveRegistroCuenta", clave);
            return clave;
        }
    }

    @WebMethod(exclude = true)
    public void registrarCuenta(String tipo, String clave, String csrfToken) throws EurekaBankFault {
        HttpSession sesion = autorizarCambio(sesion(), csrfToken);
        synchronized (sesion) {
            if (clave == null || !clave.equals(sesion.getAttribute("claveRegistroCuenta"))) {
                throw EurekaBankFault.de("DATOS_INVALIDOS", "El formulario ya no está vigente. Revisa tus cuentas antes de repetir el registro");
            }
            operar(() -> { cuentas.registrar(clienteId(sesion), tipo); return null; });
            sesion.removeAttribute("claveRegistroCuenta");
        }
    }

    @WebMethod(exclude = true)
    public void cambiarEstadoCuenta(Long cuenta, boolean cerrar, String csrfToken) throws EurekaBankFault {
        Long id = clienteId(autorizarCambio(sesion(), csrfToken));
        operar(() -> {
            if (cerrar) cuentas.cerrar(id, cuenta);
            else cuentas.activar(id, cuenta);
            return null;
        });
    }

    @WebMethod
    @WebResult(name = "cuenta")
    public CuentaVista consultarCuenta(@WebParam(name = "idCuenta") Long idCuenta) throws EurekaBankFault {
        Long id = clienteId(sesion());
        return operar(() -> new CuentaVista(movimientos.obtenerCuentaAutorizada(idCuenta, id)));
    }

    @WebMethod
    @WebResult(name = "movimiento")
    public List<MovimientoVista> consultarMovimientos(@WebParam(name = "idCuenta") Long idCuenta) throws EurekaBankFault {
        Long id = clienteId(sesion());
        return operar(() -> movimientos.listarPorCuentaDeCliente(idCuenta, id).stream()
            .map(MovimientoVista::new).toList());
    }

    @WebMethod
    public void depositar(@WebParam(name = "idCuenta") Long idCuenta, @WebParam(name = "importe") BigDecimal importe,
                          @WebParam(name = "descripcion") String descripcion,
                          @WebParam(name = "csrfToken") String csrfToken) throws EurekaBankFault {
        Long id = clienteId(autorizarCambio(sesion(), csrfToken));
        operar(() -> {
            cuentas.depositar(idCuenta, id, importe, descripcion);
            return null;
        });
    }

    @WebMethod
    public void retirar(@WebParam(name = "idCuenta") Long idCuenta, @WebParam(name = "importe") BigDecimal importe,
                        @WebParam(name = "descripcion") String descripcion,
                        @WebParam(name = "csrfToken") String csrfToken) throws EurekaBankFault {
        Long id = clienteId(autorizarCambio(sesion(), csrfToken));
        operar(() -> {
            cuentas.retirar(idCuenta, id, importe, descripcion);
            return null;
        });
    }

    @WebMethod(exclude = true)
    public void transferir(Long idCuenta, String cuentaDestino, BigDecimal importe, String csrfToken) throws EurekaBankFault {
        Long id = clienteId(autorizarCambio(sesion(), csrfToken));
        operar(() -> {
            cuentas.transferir(idCuenta, id, cuentaDestino, importe);
            return null;
        });
    }

    @WebMethod
    @WebResult(name = "conversion")
    public Conversion convertirMoneda(@WebParam(name = "importe") BigDecimal importe,
                                      @WebParam(name = "origen") String origen,
                                      @WebParam(name = "destino") String destino) throws EurekaBankFault {
        sesion();
        return operar(() -> new Conversion(conversion.convertir(importe, origen, destino)));
    }

    @WebMethod
    @WebResult(name = "comercio")
    public List<Comercio> listarComerciosActivos() throws EurekaBankFault {
        admin();
        return operar(() -> comercios.listarActivos().stream().map(Comercio::new).toList());
    }

    @WebMethod
    @WebResult(name = "codigo")
    public List<CodigoQr> listarCodigosQrActivos() throws EurekaBankFault {
        admin();
        return operar(() -> qr.listarActivos().stream().map(CodigoQr::new).toList());
    }

    @WebMethod
    @WebResult(name = "idQr")
    public Long emitirCodigoQr(@WebParam(name = "idEstablecimiento") Long idEstablecimiento,
                                @WebParam(name = "csrfToken") String csrfToken) throws EurekaBankFault {
        autorizarCambio(admin(), csrfToken);
        return operar(() -> qr.generarCodigo(idEstablecimiento));
    }

    @WebMethod
    @WebResult(name = "png")
    public byte[] obtenerImagenQr(@WebParam(name = "idQr") Long idQr) throws EurekaBankFault {
        admin();
        return operar(() -> {
            var codigo = codigos.buscarPorId(idQr).filter(c -> "ACTIVO".equals(c.getEstado()))
                .orElseThrow(() -> new IllegalArgumentException("Código QR no encontrado o inactivo"));
            return imagenQr.generarQR("EUREKABANK|PAY|" + codigo.getToken());
        });
    }

    @WebMethod
    @WebResult(name = "pagoPendiente")
    public PagoPendiente consultarComercioQr(@WebParam(name = "token") String token) throws EurekaBankFault {
        HttpSession sesion = sesion();
        return operar(() -> {
            var codigo = qr.validarCodigoParaPago(token);
            String clave = UUID.randomUUID().toString();
            CsrfUtil.registrarClaveIdempotencia(sesion, clave, token);
            return new PagoPendiente(codigo.getEstablecimiento(), clave);
        });
    }

    @WebMethod
    @WebResult(name = "referencia")
    public String confirmarPagoQr(@WebParam(name = "idCuenta") Long idCuenta, @WebParam(name = "token") String token,
                                  @WebParam(name = "importe") BigDecimal importe,
                                  @WebParam(name = "claveIdempotencia") String claveIdempotencia,
                                  @WebParam(name = "csrfToken") String csrfToken) throws EurekaBankFault {
        HttpSession sesion = autorizarCambio(sesion(), csrfToken);
        Long id = clienteId(sesion);
        if (!CsrfUtil.vincularClaveIdempotencia(sesion, claveIdempotencia, token, id, idCuenta, importe)) {
            throw EurekaBankFault.de("DATOS_INVALIDOS", "El pago o su clave de idempotencia no son válidos");
        }
        return operar(() -> pagos.procesarPago(id, idCuenta, token, importe, claveIdempotencia));
    }

    @WebMethod
    public void anularPagoQr(@WebParam(name = "referencia") String referencia,
                             @WebParam(name = "csrfToken") String csrfToken) throws EurekaBankFault {
        Long id = clienteId(autorizarCambio(sesion(), csrfToken));
        operar(() -> {
            pagos.anularPago(referencia, id);
            return null;
        });
    }

    @WebMethod
    @WebResult(name = "pago")
    public List<PagoVista> listarPagos() throws EurekaBankFault {
        Long id = clienteId(sesion());
        return operar(() -> historial.listarPorCliente(id).stream().map(PagoVista::new).toList());
    }

    @WebMethod
    @WebResult(name = "pago")
    public PagoVista consultarComprobante(@WebParam(name = "referencia") String referencia) throws EurekaBankFault {
        Long id = clienteId(sesion());
        if (referencia == null || referencia.isBlank()) {
            throw EurekaBankFault.de("DATOS_INVALIDOS", "Referencia requerida");
        }
        var encontrado = operar(() -> historial.buscarPorReferenciaYCliente(referencia.trim(), id));
        if (encontrado.isEmpty()) {
            throw EurekaBankFault.de("NO_ENCONTRADO", "Comprobante no encontrado");
        }
        return operar(() -> new PagoVista(encontrado.get()));
    }

    @WebMethod
    @WebResult(name = "agencia")
    public List<AgenciaVista> listarAgencias() throws EurekaBankFault {
        sesion();
        return operar(() -> agencias.obtenerAgenciasDisponibles().stream().map(AgenciaVista::new).toList());
    }

    private HttpServletRequest solicitud() throws EurekaBankFault {
        var request = solicitudDirecta != null ? solicitudDirecta
            : (HttpServletRequest) contexto.getMessageContext().get(MessageContext.SERVLET_REQUEST);
        String origen = request.getRemoteAddr();
        // Las llamadas HTTP sin TLS solo se usan directamente desde el equipo de desarrollo.
        if (!request.isSecure() && !("127.0.0.1".equals(origen) || "::1".equals(origen)
            || "0:0:0:0:0:0:0:1".equals(origen))) {
            throw EurekaBankFault.de("HTTPS_REQUERIDO", "Conéctese al servicio SOAP por HTTPS");
        }
        return request;
    }

    private HttpSession sesion() throws EurekaBankFault {
        HttpSession sesion = solicitud().getSession(false);
        if (sesion == null || !(sesion.getAttribute("clienteId") instanceof Long)) {
            throw EurekaBankFault.de("NO_AUTENTICADO", "Inicie sesión para continuar");
        }
        return sesion;
    }

    private HttpSession admin() throws EurekaBankFault {
        HttpSession sesion = sesion();
        if (!"ADMIN".equals(sesion.getAttribute("rol"))) {
            throw EurekaBankFault.de("NO_AUTORIZADO", "Esta operación requiere el rol ADMIN");
        }
        return sesion;
    }

    private HttpSession autorizarCambio(HttpSession sesion, String token) throws EurekaBankFault {
        if (!CsrfUtil.esTokenValido(sesion, token)) {
            throw EurekaBankFault.de("CSRF_INVALIDO", "Token CSRF inválido o ausente");
        }
        return sesion;
    }

    private Long clienteId(HttpSession sesion) {
        return (Long) sesion.getAttribute("clienteId");
    }

    private <T> T operar(Supplier<T> accion) throws EurekaBankFault {
        try {
            return accion.get();
        } catch (SecurityException e) {
            throw EurekaBankFault.de("NO_AUTORIZADO", e.getMessage());
        } catch (IllegalArgumentException e) {
            throw EurekaBankFault.de("DATOS_INVALIDOS", e.getMessage());
        } catch (IllegalStateException e) {
            throw EurekaBankFault.de("OPERACION_RECHAZADA", e.getMessage());
        } catch (RuntimeException e) {
            LOG.log(System.Logger.Level.ERROR, "Falló una operación SOAP", e);
            throw EurekaBankFault.de("ERROR_INTERNO", "No fue posible completar la operación");
        }
    }
}
