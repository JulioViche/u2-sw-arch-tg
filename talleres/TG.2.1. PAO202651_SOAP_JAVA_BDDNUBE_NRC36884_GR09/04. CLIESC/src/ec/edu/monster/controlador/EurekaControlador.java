package ec.edu.monster.controlador;

import ec.edu.monster.modelo.Movimiento;
import ec.edu.monster.modelo.Cuenta;
import ec.edu.monster.service.EurekaService;
import ec.edu.monster.vista.VistaEureka;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import javax.swing.SwingUtilities;

public final class EurekaControlador {
    private final EurekaService servicio;
    private boolean autenticado;
    private String usuario;
    private String token;
    private List<Cuenta> cuentas = List.of();
    private TransferenciaPendiente transferenciaPendiente;

    public EurekaControlador(EurekaService servicio) {
        this.servicio = servicio;
    }

    public void iniciar() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::iniciar);
            return;
        }
        new VistaEureka(this).mostrar();
    }

    public boolean iniciarSesion(String u, String contrasena) {
        return iniciarSesion(u, contrasena != null ? contrasena.toCharArray() : new char[0]);
    }

    public boolean iniciarSesion(String u, char[] contrasena) {
        autenticado = false;
        try {
            if (u == null || u.isBlank() || u.strip().length() > 30
                    || contrasena == null || contrasena.length == 0 || contrasena.length > 1024) {
                throw new IllegalArgumentException("Ingrese usuario y contraseña válidos.");
            }
            try {
                token = servicio.crearSesion(u.strip(), new String(contrasena));
                if (token != null && !token.isBlank()) {
                    try {
                        cuentas = servicio.traerCuentas(token);
                        this.usuario = u.strip();
                    } catch (IOException e) {
                        try { servicio.cerrarSesion(token); } catch (IOException cierre) { e.addSuppressed(cierre); }
                        token = null;
                        this.usuario = null;
                        throw new IllegalStateException("No se pudieron cargar las cuentas asignadas.", e);
                    }
                }
            } catch (IOException e) {
                throw new IllegalStateException("No se pudo conectar con EurekaBank.", e);
            }
            autenticado = token != null && !token.isBlank();
            return autenticado;
        } finally {
            if (contrasena != null) {
                Arrays.fill(contrasena, '\0');
            }
        }
    }

    public String usuarioActual() { return usuario; }
    public boolean estaAutenticado() { return autenticado && token != null; }

    public void recargarCuentas() {
        if (estaAutenticado()) {
            try {
                cuentas = servicio.traerCuentas(token);
            } catch (IOException e) {
                expirar(e);
            }
        }
    }

    public List<Movimiento> consultarMovimientos(String cuenta) {
        exigirSesion();
        String numero = cuentaAsignada(cuenta);
        try { return servicio.traerMovimientos(token, numero); }
        catch (IOException e) { expirar(e); throw new IllegalStateException("No se pudieron consultar los movimientos.", e); }
    }

    public boolean registrarDeposito(String cuenta, BigDecimal importe) {
        if (importe == null) throw new IllegalArgumentException("Ingrese un importe válido.");
        return registrarDeposito(cuenta, importe.toPlainString());
    }

    public boolean registrarDeposito(String cuenta, String textoImporte) {
        exigirSesion();
        String numero = cuentaAsignada(cuenta);
        if (textoImporte == null || !textoImporte.strip().matches("[0-9]+(?:[.,][0-9]{1,2})?")) {
            throw new IllegalArgumentException("Ingrese un importe positivo con hasta dos decimales.");
        }
        BigDecimal importe = new BigDecimal(textoImporte.strip().replace(',', '.')).setScale(2);
        if (importe.signum() <= 0 || importe.precision() > 12) {
            throw new IllegalArgumentException("El importe debe estar entre 0,01 y 9.999.999.999,99.");
        }
        try {
            boolean exito = servicio.regDeposito(token, numero, importe) == 1;
            if (exito) recargarCuentas();
            return exito;
        }
        catch (IOException e) { expirar(e); throw new IllegalStateException("No se confirmó el depósito.", e); }
    }

    public boolean registrarRetiro(String cuenta, BigDecimal importe) {
        if (importe == null) throw new IllegalArgumentException("Ingrese un importe válido.");
        return registrarRetiro(cuenta, importe.toPlainString());
    }

    public boolean registrarRetiro(String cuenta, String textoImporte) {
        exigirSesion();
        String numero = cuentaAsignada(cuenta);
        if (textoImporte == null || !textoImporte.strip().matches("[0-9]+(?:[.,][0-9]{1,2})?")) {
            throw new IllegalArgumentException("Ingrese un importe positivo con hasta dos decimales.");
        }
        BigDecimal importe = new BigDecimal(textoImporte.strip().replace(',', '.')).setScale(2);
        if (importe.signum() <= 0 || importe.precision() > 12) {
            throw new IllegalArgumentException("El importe debe estar entre 0,01 y 9.999.999.999,99.");
        }
        try {
            boolean exito = servicio.regRetiro(token, numero, importe) == 1;
            if (exito) recargarCuentas();
            return exito;
        }
        catch (IOException e) { expirar(e); throw new IllegalStateException("No se confirmó el retiro. Verifique saldo disponible.", e); }
    }

    public boolean transferir(String origen, String destino, BigDecimal importe) {
        if (importe == null) throw new IllegalArgumentException("Ingrese un importe válido.");
        return transferir(origen, destino, importe.toPlainString());
    }

    public boolean transferir(String origen, String destino, String textoImporte) {
        exigirSesion();
        String origenValido = cuentaAsignada(origen), destinoValido = validarCuenta(destino);
        if (origenValido.length() != 8 || destinoValido.length() != 8 || origenValido.equals(destinoValido))
            throw new IllegalArgumentException("Use dos cuentas distintas de ocho dígitos.");
        if (textoImporte == null || !textoImporte.strip().matches("[0-9]+(?:[.,][0-9]{1,2})?"))
            throw new IllegalArgumentException("Ingrese un importe positivo con hasta dos decimales.");
        BigDecimal importe = new BigDecimal(textoImporte.strip().replace(',', '.')).setScale(2);
        if (importe.signum() <= 0 || importe.precision() > 12)
            throw new IllegalArgumentException("El importe debe estar entre 0,01 y 9.999.999.999,99.");
        if (transferenciaPendiente == null || !transferenciaPendiente.coincide(origenValido, destinoValido, importe))
            transferenciaPendiente = new TransferenciaPendiente(origenValido, destinoValido, importe, UUID.randomUUID());
        try {
            boolean registrada = servicio.transferir(token, origenValido, destinoValido, importe, transferenciaPendiente.clave());
            transferenciaPendiente = null;
            if (registrada) recargarCuentas();
            return registrada;
        } catch (java.io.IOException e) { expirar(e); throw new IllegalStateException("No se confirmó. Reenvíe la misma solicitud.", e); }
    }

    public void cerrarSesion() {
        String actual = token;
        token = null;
        usuario = null;
        transferenciaPendiente = null;
        cuentas = List.of();
        autenticado = false;
        try { if (actual != null) servicio.cerrarSesion(actual); }
        catch (java.io.IOException e) { throw new IllegalStateException("Sesión cerrada localmente; el servidor la expirará.", e); }
    }

    private record TransferenciaPendiente(String origen, String destino, BigDecimal importe, UUID clave) {
        boolean coincide(String o, String d, BigDecimal i) { return origen.equals(o) && destino.equals(d) && importe.compareTo(i) == 0; }
    }

    private void exigirSesion() {
        if (!autenticado) {
            throw new IllegalStateException("Inicie sesión para realizar esta operación.");
        }
    }

    private void expirar(IOException error) {
        if (error.getMessage() != null && error.getMessage().contains("Token ausente, inválido o caducado")) {
            token = null;
            usuario = null;
            cuentas = List.of();
            autenticado = false;
            transferenciaPendiente = null;
        }
    }

    private String validarCuenta(String cuenta) {
        if (cuenta == null || !cuenta.strip().matches("[0-9]{1,8}")) {
            throw new IllegalArgumentException("Ingrese una cuenta de hasta ocho dígitos.");
        }
        return cuenta.strip();
    }

    public List<Cuenta> cuentas() { return cuentas; }

    public ec.edu.monster.modelo.TasaCambio convertirMoneda(String origen, String destino, BigDecimal monto) {
        exigirSesion();
        try { return servicio.convertirMoneda(token, origen, destino, monto); }
        catch (IOException e) { expirar(e); throw new IllegalStateException(e.getMessage(), e); }
    }

    public List<ec.edu.monster.modelo.Agencia> listarAgencias() {
        exigirSesion();
        try { return servicio.listarAgencias(token); }
        catch (IOException e) { expirar(e); throw new IllegalStateException(e.getMessage(), e); }
    }

    public List<ec.edu.monster.modelo.Establecimiento> listarEstablecimientos() {
        exigirSesion();
        try { return servicio.listarEstablecimientos(token); }
        catch (IOException e) { expirar(e); throw new IllegalStateException(e.getMessage(), e); }
    }

    public String generarQrBase64(String tokenQr) {
        exigirSesion();
        try { return servicio.generarQrBase64(token, tokenQr); }
        catch (IOException e) { expirar(e); throw new IllegalStateException(e.getMessage(), e); }
    }

    public ec.edu.monster.modelo.PagoQr pagarConQr(String cuentaOrigen, String tokenQr, BigDecimal importe) {
        exigirSesion();
        String numero = cuentaAsignada(cuentaOrigen);
        try {
            var pago = servicio.pagarConQr(token, numero, tokenQr, importe, UUID.randomUUID().toString());
            recargarCuentas();
            return pago;
        } catch (IOException e) { expirar(e); throw new IllegalStateException(e.getMessage(), e); }
    }

    public List<ec.edu.monster.modelo.PagoQr> listarPagosQr() {
        exigirSesion();
        try { return servicio.listarPagosQr(token); }
        catch (IOException e) { expirar(e); throw new IllegalStateException(e.getMessage(), e); }
    }

    public boolean anularPagoQr(String referencia) {
        exigirSesion();
        try {
            boolean ok = servicio.anularPagoQr(token, referencia);
            if (ok) recargarCuentas();
            return ok;
        } catch (IOException e) { expirar(e); throw new IllegalStateException(e.getMessage(), e); }
    }

    private String cuentaAsignada(String cuenta) {
        String numero = validarCuenta(cuenta);
        if (cuentas.stream().noneMatch(actual -> actual.numero().equals(numero)))
            throw new IllegalArgumentException("Seleccione una cuenta activa asignada.");
        return numero;
    }
}
