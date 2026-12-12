package ec.edu.monster.controlador;

import ec.edu.monster.modelo.Movimiento;
import ec.edu.monster.modelo.Cuenta;
import ec.edu.monster.servicios.ClienteEurekaRest;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;

public final class ControladorCliente {
    private final ClienteEurekaRest cliente = new ClienteEurekaRest();
    private String usuario;
    private String token;
    private String rol = "CLIENTE";
    private TransferenciaPendiente transferenciaPendiente;
    private List<Cuenta> cuentas = List.of();

    public boolean iniciarSesion(String usuario, String contrasena) throws IOException {
        String token = cliente.iniciarSesion(usuario, contrasena);
        if (token == null || token.isBlank()) return false;
        this.usuario = usuario;
        this.token = token;
        try { cuentas = cliente.traerCuentas(token); }
        catch (IOException e) { this.token = null; this.usuario = null; throw e; }
        // El rol solo decide qué opciones se muestran; el servidor vuelve a validarlo en cada llamada ADMIN.
        try { rol = cliente.perfil(token).optString("rol", "CLIENTE"); } catch (Exception e) { rol = "CLIENTE"; }
        return true;
    }

    public void refrescarCuentas() throws IOException {
        exigirSesion();
        try { cuentas = cliente.traerCuentas(token); }
        catch (IOException e) { expirarSiCorresponde(e); throw e; }
    }

    public List<Cuenta> cuentas() { return cuentas; }
    public String usuarioActual() { return usuario; }
    public boolean estaAutenticado() { return usuario != null && token != null; }

    public void cerrarSesion() throws IOException {
        String actual = token; token = null; usuario = null; cuentas = List.of();
        if (actual != null) cliente.cerrarSesion(actual);
    }

    public List<Movimiento> traerMovimientos(String cuenta) throws IOException {
        exigirSesion();
        try { return cliente.traerMovimientos(token, cuenta); }
        catch (IOException e) { expirarSiCorresponde(e); throw e; }
    }

    public boolean registrarDeposito(String cuenta, BigDecimal importe) throws IOException {
        exigirSesion();
        try { return cliente.registrarDeposito(token, cuenta, importe); }
        catch (IOException e) { expirarSiCorresponde(e); throw e; }
    }

    public boolean registrarRetiro(String cuenta, BigDecimal importe) throws IOException {
        exigirSesion();
        try { return cliente.registrarRetiro(token, cuenta, importe); }
        catch (IOException e) { expirarSiCorresponde(e); throw e; }
    }

    public boolean transferir(String origen, String destino, BigDecimal importe) throws IOException {
        exigirSesion();
        if (transferenciaPendiente == null || !transferenciaPendiente.coincide(origen, destino, importe))
            transferenciaPendiente = new TransferenciaPendiente(origen, destino, importe, java.util.UUID.randomUUID().toString());
        boolean resultado;
        try { resultado = cliente.transferir(token, origen, destino, importe, transferenciaPendiente.clave()); }
        catch (IOException e) { expirarSiCorresponde(e); throw e; }
        transferenciaPendiente = null;
        return resultado;
    }

    public boolean esAdmin() { return estaAutenticado() && "ADMIN".equalsIgnoreCase(rol); }

    public org.json.JSONObject perfil() throws IOException {
        exigirSesion();
        try { return cliente.perfil(token); }
        catch (IOException e) { expirarSiCorresponde(e); throw e; }
    }

    public org.json.JSONArray listarCodigosQr() throws IOException {
        exigirSesion();
        try { return cliente.listarCodigosQr(token); }
        catch (IOException e) { expirarSiCorresponde(e); throw e; }
    }

    public org.json.JSONObject registrarEstablecimiento(org.json.JSONObject datos) throws IOException {
        exigirSesion();
        try { return cliente.registrarEstablecimiento(token, datos); }
        catch (IOException e) { expirarSiCorresponde(e); throw e; }
    }

    public org.json.JSONObject leerQr(String imagenBase64) throws IOException {
        exigirSesion();
        try { return cliente.leerQr(token, imagenBase64); }
        catch (IOException e) { expirarSiCorresponde(e); throw e; }
    }

    public org.json.JSONObject resolverSolicitudPago(String tokenSolicitud) throws IOException {
        exigirSesion();
        try { return cliente.resolverSolicitudPago(token, tokenSolicitud); }
        catch (IOException e) { expirarSiCorresponde(e); throw e; }
    }

    public org.json.JSONObject comprobante(String referencia) throws IOException {
        exigirSesion();
        try { return cliente.comprobante(token, referencia); }
        catch (IOException e) { expirarSiCorresponde(e); throw e; }
    }

    public org.json.JSONObject emitirCodigoQr(int idEstablecimiento) throws IOException {
        exigirSesion();
        try { return cliente.emitirCodigoQr(token, idEstablecimiento); }
        catch (IOException e) { expirarSiCorresponde(e); throw e; }
    }

    private void exigirSesion() { if (!estaAutenticado()) throw new IllegalStateException("Inicie sesión para continuar."); }

    public ec.edu.monster.modelo.TasaCambio convertirMoneda(String origen, String destino, BigDecimal monto) throws IOException {
        exigirSesion();
        try { return cliente.convertirMoneda(token, origen, destino, monto); }
        catch (IOException e) { expirarSiCorresponde(e); throw e; }
    }

    public List<ec.edu.monster.modelo.Agencia> listarAgencias() throws IOException {
        exigirSesion();
        try { return cliente.listarAgencias(token); }
        catch (IOException e) { expirarSiCorresponde(e); throw e; }
    }

    public List<ec.edu.monster.modelo.Establecimiento> listarEstablecimientos() throws IOException {
        exigirSesion();
        try { return cliente.listarEstablecimientos(token); }
        catch (IOException e) { expirarSiCorresponde(e); throw e; }
    }

    public String generarQrBase64(String tokenQr) throws IOException {
        exigirSesion();
        try { return cliente.generarQrBase64(token, tokenQr); }
        catch (IOException e) { expirarSiCorresponde(e); throw e; }
    }

    public ec.edu.monster.modelo.PagoQr pagarConQr(String cuentaOrigen, String tokenQr, BigDecimal importe) throws IOException {
        exigirSesion();
        try { return cliente.pagarConQr(token, cuentaOrigen, tokenQr, importe, java.util.UUID.randomUUID().toString()); }
        catch (IOException e) { expirarSiCorresponde(e); throw e; }
    }

    public List<ec.edu.monster.modelo.PagoQr> listarPagosQr() throws IOException {
        exigirSesion();
        try { return cliente.listarPagosQr(token); }
        catch (IOException e) { expirarSiCorresponde(e); throw e; }
    }

    public boolean anularPagoQr(String referencia) throws IOException {
        exigirSesion();
        try { return cliente.anularPagoQr(token, referencia); }
        catch (IOException e) { expirarSiCorresponde(e); throw e; }
    }
    private void expirarSiCorresponde(IOException error) { if (error.getMessage() != null && error.getMessage().contains("HTTP 401")) { token = null; usuario = null; cuentas = List.of(); transferenciaPendiente = null; } }
    private record TransferenciaPendiente(String origen, String destino, BigDecimal importe, String clave) {
        boolean coincide(String o, String d, BigDecimal i) { return origen.equals(o) && destino.equals(d) && importe.compareTo(i) == 0; }
    }
}
