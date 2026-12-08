package ec.edu.monster.controlador;

import ec.edu.monster.modelo.Movimiento;
import ec.edu.monster.modelo.CuentaDto;
import ec.edu.monster.modelo.RespuestaAutenticacion;
import ec.edu.monster.modelo.RespuestaDeposito;
import ec.edu.monster.modelo.RespuestaTransferencia;
import ec.edu.monster.modelo.SolicitudTransferencia;
import ec.edu.monster.modelo.SolicitudRetiro;
import ec.edu.monster.modelo.RespuestaRetiro;
import ec.edu.monster.modelo.SolicitudDeposito;
import ec.edu.monster.modelo.SolicitudLogin;
import ec.edu.monster.servicios.EurekaBankService;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.sql.SQLException;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

@Path("eureka")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class ControladorEureka {
    private static final Logger LOGGER = Logger.getLogger(ControladorEureka.class.getName());
    private final EurekaBankService servicio = new EurekaBankService();

    @POST
    @Path("login")
    public Response iniciarSesion(SolicitudLogin solicitud) {
        if (solicitud == null) return Response.status(400).entity(new RespuestaAutenticacion(false)).build();
        try {
            String token = servicio.iniciarSesion(solicitud.getUsuario(), solicitud.getContrasena());
            return Response.ok(new RespuestaAutenticacion(token != null, token)).build();
        } catch (SQLException | RuntimeException e) {
            LOGGER.log(Level.SEVERE, "No se pudo validar el acceso.", e);
            return Response.serverError().entity(new RespuestaAutenticacion(false)).build();
        }
    }

    @GET
    @Path("cuentas")
    public Response traerCuentas(@HeaderParam("Authorization") String authorization) {
        try {
            List<CuentaDto> cuentas = servicio.traerCuentas(extraerToken(authorization));
            return cuentas == null ? Response.status(Response.Status.UNAUTHORIZED).build() : Response.ok(cuentas).build();
        } catch (SQLException | RuntimeException e) {
            LOGGER.log(Level.SEVERE, "No se pudieron consultar las cuentas.", e);
            return Response.serverError().entity(List.of()).build();
        }
    }

    @GET
    @Path("movimientos")
    public Response consultarMovimientos(@HeaderParam("Authorization") String authorization, @QueryParam("cuenta") String cuenta) {
        if (cuenta == null || cuenta.strip().length() != 8) return Response.status(400).entity(List.of()).build();
        try {
            List<Movimiento> movimientos = servicio.traerMovimientos(extraerToken(authorization), cuenta);
            if (movimientos == null) return Response.status(Response.Status.UNAUTHORIZED).build();
            return Response.ok(movimientos).build();
        } catch (SQLException | RuntimeException e) {
            LOGGER.log(Level.SEVERE, "No se pudieron consultar los movimientos.", e);
            return Response.serverError().entity(List.of()).build();
        }
    }

    @POST
    @Path("depositos")
    public Response registrarDeposito(@HeaderParam("Authorization") String authorization, SolicitudDeposito solicitud) {
        if (solicitud == null) return Response.status(400).entity(new RespuestaDeposito(false)).build();
        try {
            Boolean registrado = servicio.registrarDeposito(extraerToken(authorization), solicitud.getCuenta(), solicitud.getImporte());
            if (registrado == null) return Response.status(Response.Status.UNAUTHORIZED).build();
            return Response.ok(new RespuestaDeposito(registrado)).build();
        } catch (SQLException | RuntimeException e) {
            LOGGER.log(Level.SEVERE, "No se pudo registrar el depósito.", e);
            return Response.serverError().entity(new RespuestaDeposito(false)).build();
        }
    }

    
    @POST
    @Path("retiros")
    public Response registrarRetiro(@HeaderParam("Authorization") String authorization, SolicitudRetiro solicitud) {
        if (solicitud == null) return Response.status(Response.Status.BAD_REQUEST).entity(new RespuestaRetiro(false)).build();
        try {
            boolean registrado = servicio.registrarRetiro(extraerToken(authorization), solicitud.getCuenta(), solicitud.getImporte());
            return Response.ok(new RespuestaRetiro(registrado)).build();
        } catch (SecurityException e) {
            return Response.status(Response.Status.UNAUTHORIZED).build();
        } catch (SQLException | RuntimeException e) {
            LOGGER.log(Level.SEVERE, "No se pudo registrar el retiro.", e);
            return Response.serverError().entity(new RespuestaRetiro(false)).build();
        }
    }

    @POST
    @Path("transferencias")
    public Response transferir(@HeaderParam("Authorization") String authorization, SolicitudTransferencia solicitud) {
        try {
            Boolean registrada = servicio.transferir(extraerToken(authorization), solicitud);
            if (registrada == null) return Response.status(Response.Status.UNAUTHORIZED).build();
            return Response.ok(new RespuestaTransferencia(registrada)).build();
        } catch (SQLException | RuntimeException e) {
            LOGGER.log(Level.SEVERE, "No se pudo registrar la transferencia.", e);
            return Response.serverError().entity(new RespuestaTransferencia(false)).build();
        }
    }

    @POST
    @Path("logout")
    public Response cerrarSesion(@HeaderParam("Authorization") String authorization) {
        servicio.cerrarSesion(extraerToken(authorization));
        return Response.ok(java.util.Map.of("cerrada", true)).build();
    }

    @GET
    @Path("conversion")
    public Response convertirMoneda(
            @HeaderParam("Authorization") String authorization,
            @QueryParam("origen") String origen,
            @QueryParam("destino") String destino,
            @QueryParam("monto") java.math.BigDecimal monto) {
        try {
            return Response.ok(servicio.convertirMoneda(extraerToken(authorization), origen, destino, monto)).build();
        } catch (SecurityException e) {
            return Response.status(Response.Status.UNAUTHORIZED).build();
        } catch (IllegalArgumentException e) {
            return Response.status(Response.Status.BAD_REQUEST).entity(java.util.Map.of("error", e.getMessage())).build();
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Error al convertir moneda.", e);
            return Response.serverError().entity(java.util.Map.of("error", e.getMessage())).build();
        }
    }

    @GET
    @Path("agencias")
    public Response listarAgencias(@HeaderParam("Authorization") String authorization) {
        try {
            return Response.ok(servicio.listarAgencias(extraerToken(authorization))).build();
        } catch (SecurityException e) {
            return Response.status(Response.Status.UNAUTHORIZED).build();
        } catch (SQLException | RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Error al listar agencias.", e);
            return Response.serverError().entity(List.of()).build();
        }
    }

    @GET
    @Path("qr/establecimientos")
    public Response listarEstablecimientos(@HeaderParam("Authorization") String authorization) {
        try {
            return Response.ok(servicio.listarEstablecimientos(extraerToken(authorization))).build();
        } catch (SecurityException e) {
            return Response.status(Response.Status.UNAUTHORIZED).build();
        } catch (SQLException | RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Error al listar establecimientos.", e);
            return Response.serverError().entity(List.of()).build();
        }
    }

    @GET
    @Path("qr/base64")
    public Response generarQrBase64(
            @HeaderParam("Authorization") String authorization,
            @QueryParam("tokenQr") String tokenQr) {
        try {
            String b64 = servicio.generarQrBase64(extraerToken(authorization), tokenQr);
            return Response.ok(java.util.Map.of("qrBase64", b64)).build();
        } catch (SecurityException e) {
            return Response.status(Response.Status.UNAUTHORIZED).build();
        } catch (RuntimeException e) {
            return Response.status(Response.Status.BAD_REQUEST).entity(java.util.Map.of("error", e.getMessage())).build();
        }
    }

    @POST
    @Path("qr/pagar")
    public Response pagarConQr(
            @HeaderParam("Authorization") String authorization,
            java.util.Map<String, Object> body) {
        if (body == null) return Response.status(Response.Status.BAD_REQUEST).build();
        try {
            String cuentaOrigen = String.valueOf(body.getOrDefault("cuentaOrigen", ""));
            String tokenQr = String.valueOf(body.getOrDefault("tokenQr", ""));
            java.math.BigDecimal importe = new java.math.BigDecimal(String.valueOf(body.getOrDefault("importe", "0")));
            String claveIdemp = body.get("claveIdempotencia") == null ? null : String.valueOf(body.get("claveIdempotencia"));
            return Response.ok(servicio.pagarConQr(extraerToken(authorization), cuentaOrigen, tokenQr, importe, claveIdemp)).build();
        } catch (SecurityException e) {
            return Response.status(Response.Status.UNAUTHORIZED).build();
        } catch (IllegalArgumentException | SQLException e) {
            return Response.status(Response.Status.BAD_REQUEST).entity(java.util.Map.of("error", e.getMessage())).build();
        }
    }

    @GET
    @Path("qr/pagos")
    public Response listarPagosQr(@HeaderParam("Authorization") String authorization) {
        try {
            return Response.ok(servicio.listarPagosQr(extraerToken(authorization))).build();
        } catch (SecurityException e) {
            return Response.status(Response.Status.UNAUTHORIZED).build();
        } catch (SQLException | RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Error al listar pagos QR.", e);
            return Response.serverError().entity(List.of()).build();
        }
    }

    @POST
    @Path("qr/anular")
    public Response anularPagoQr(
            @HeaderParam("Authorization") String authorization,
            java.util.Map<String, Object> body) {
        if (body == null) return Response.status(Response.Status.BAD_REQUEST).build();
        try {
            String referencia = String.valueOf(body.getOrDefault("referencia", ""));
            boolean ok = servicio.anularPagoQr(extraerToken(authorization), referencia);
            return Response.ok(java.util.Map.of("anulado", ok)).build();
        } catch (SecurityException e) {
            return Response.status(Response.Status.UNAUTHORIZED).build();
        } catch (SQLException | RuntimeException e) {
            return Response.serverError().entity(java.util.Map.of("anulado", false)).build();
        }
    }

    private static String extraerToken(String authorization) {
        return authorization != null && authorization.regionMatches(true, 0, "Bearer ", 0, 7)
                ? authorization.substring(7).strip() : null;
    }
}
