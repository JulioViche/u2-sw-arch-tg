package ec.edu.monster.servicios;

import ec.edu.monster.modelo.AgenciaDto;
import ec.edu.monster.modelo.CuentaDto;
import ec.edu.monster.modelo.EstablecimientoDto;
import ec.edu.monster.modelo.Movimiento;
import ec.edu.monster.modelo.PagoQrDto;
import ec.edu.monster.modelo.SolicitudTransferencia;
import ec.edu.monster.modelo.TasaCambioDto;
import ec.edu.monster.db.EurekaBankDao;
import ec.edu.monster.db.RepositorioEurekaBank;
import ec.edu.monster.seguridad.SesionesActivas;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.util.List;

public final class EurekaBankService {
    private final RepositorioEurekaBank dao;
    private final FrankfurterClient frankfurter = new FrankfurterClient();
    private final QrGenerator qrGenerator = new QrGenerator();
    private static final java.security.SecureRandom ALEATORIO = new java.security.SecureRandom();

    public EurekaBankService() { this(new EurekaBankDao()); }

    public EurekaBankService(RepositorioEurekaBank dao) { this.dao = dao; }

    public String iniciarSesion(String usuario, String contrasena) throws SQLException {
        if (usuario == null || usuario.isBlank() || usuario.strip().length() > 30
                || contrasena == null || contrasena.isEmpty() || contrasena.length() > 1024) return null;
        if (!dao.autenticar(usuario.strip(), contrasena.toCharArray())) return null;
        String codigoCliente = dao.obtenerCodigoCliente(usuario.strip());
        return codigoCliente == null || codigoCliente.isBlank()
                ? null : SesionesActivas.getInstancia().crear(usuario.strip(), codigoCliente, dao.obtenerRol(usuario.strip()));
    }

    public List<CuentaDto> traerCuentas(String token) throws SQLException {
        SesionesActivas.Sesion sesion = SesionesActivas.getInstancia().obtener(token);
        if (sesion == null || sesion.codigoCliente() == null || sesion.codigoCliente().isBlank()) return null;
        return dao.traerCuentas(sesion.codigoCliente());
    }

    public List<Movimiento> traerMovimientos(String token, String cuenta) throws SQLException {
        SesionesActivas.Sesion sesion = SesionesActivas.getInstancia().obtener(token);
        if (sesion == null) return null;
        if (!cuentaValida(cuenta)) return List.of();
        if (sesion.codigoCliente() == null) return List.of();
        return dao.traerMovimientos(cuenta.strip(), sesion.codigoCliente());
    }

    
    public Boolean registrarRetiro(String token, String cuenta, BigDecimal importe) throws SQLException {
        SesionesActivas.Sesion sesion = SesionesActivas.getInstancia().obtener(token);
        if (sesion == null) return null;
        if (sesion.codigoCliente() == null) return false;
        if (!cuentaValida(cuenta) || importe == null) return false;
        try {
            importe = importe.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException e) {
            return false;
        }
        if (importe.signum() <= 0 || importe.precision() > 12) return false;
        return dao.registrarRetiro(cuenta.strip(), importe, sesion.codigoCliente());
    }

    public Boolean registrarDeposito(String token, String cuenta, BigDecimal importe) throws SQLException {
        SesionesActivas.Sesion sesion = SesionesActivas.getInstancia().obtener(token);
        if (sesion == null) return null;
        if (sesion.codigoCliente() == null) return false;
        if (!cuentaValida(cuenta) || importe == null) return false;
        try {
            importe = importe.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException e) {
            return false;
        }
        if (importe.signum() <= 0 || importe.precision() > 12) return false;
        return dao.registrarDeposito(cuenta.strip(), importe, sesion.codigoCliente());
    }

    public Boolean transferir(String token, SolicitudTransferencia solicitud) throws SQLException {
        SesionesActivas.Sesion sesion = SesionesActivas.getInstancia().obtener(token);
        if (sesion == null) return null;
        if (sesion.codigoCliente() == null) return false;
        SolicitudTransferencia normalizada = TransferenciaValidator.normalizar(solicitud);
        if (normalizada == null) return false;
        return dao.transferir(sesion.usuario(), sesion.codigoCliente(), normalizada);
    }

    public void cerrarSesion(String token) { SesionesActivas.getInstancia().revocar(token); }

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

    public String generarQrBase64(String token, String tokenQr) {
        exigirSesion(token);
        return qrGenerator.generarPngBase64(tokenQr);
    }

    public PagoQrDto pagarConQr(String token, String cuentaOrigen, String tokenQr,
                                BigDecimal importe, String claveIdempotencia) throws SQLException {
        SesionesActivas.Sesion sesion = exigirSesion(token);
        if (sesion.codigoCliente() == null) throw new SecurityException("Cliente no asociado a la sesión.");
        if (!cuentaValida(cuentaOrigen) || tokenQr == null || tokenQr.isBlank()) {
            throw new IllegalArgumentException("Cuenta origen y código QR son obligatorios.");
        }
        // Con QR dinámico el importe sale de la solicitud guardada en el servidor; el que envía el cliente no se usa.
        BigDecimal importeNormalizado = null;
        if (!EurekaBankDao.esTokenSolicitud(tokenQr)) {
            if (importe == null) throw new IllegalArgumentException("Indique el importe del pago QR.");
            importeNormalizado = importe.setScale(2, RoundingMode.HALF_UP);
            if (importeNormalizado.signum() <= 0) {
                throw new IllegalArgumentException("El importe del pago QR debe ser mayor que cero.");
            }
        }
        String idemp = (claveIdempotencia == null || claveIdempotencia.isBlank())
                ? java.util.UUID.randomUUID().toString() : claveIdempotencia.strip();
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

    /** Datos del titular de la sesión, con su usuario y rol. */
    public java.util.Map<String, Object> perfil(String token) throws SQLException {
        SesionesActivas.Sesion sesion = exigirSesion(token);
        java.util.Map<String, Object> perfil = new java.util.LinkedHashMap<>(dao.obtenerPerfil(sesion.codigoCliente()));
        perfil.put("usuario", sesion.usuario());
        perfil.put("rol", sesion.esAdmin() ? "ADMIN" : "CLIENTE");
        perfil.put("codigoCliente", sesion.codigoCliente());
        return perfil;
    }

    /** ADMIN: emite un código QR nuevo para el comercio; el anterior queda INACTIVO. */
    public java.util.Map<String, Object> emitirCodigoQr(String token, Integer idEstablecimiento) throws SQLException {
        exigirAdmin(token);
        if (idEstablecimiento == null || idEstablecimiento <= 0) throw new IllegalArgumentException("Indique el comercio.");
        return dao.emitirCodigoQr(idEstablecimiento);
    }

    public List<java.util.Map<String, Object>> listarCodigosQr(String token) throws SQLException {
        exigirAdmin(token);
        return dao.listarCodigosQr();
    }

    /** ADMIN: cobro con QR dinámico; el importe queda fijado en el servidor, vence a los 10 minutos y se paga una vez. */
    public java.util.Map<String, Object> crearSolicitudPago(String token, Integer idEstablecimiento, BigDecimal importe) throws SQLException {
        exigirAdmin(token);
        if (idEstablecimiento == null || idEstablecimiento <= 0) throw new IllegalArgumentException("Indique el comercio.");
        if (importe == null) throw new IllegalArgumentException("Indique el importe del cobro.");
        BigDecimal valor;
        try {
            valor = importe.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException("El importe admite como máximo dos decimales.");
        }
        if (valor.signum() <= 0 || valor.compareTo(new BigDecimal("9999999999.99")) > 0) {
            throw new IllegalArgumentException("El importe debe ser mayor que cero.");
        }
        byte[] aleatorio = new byte[32];
        ALEATORIO.nextBytes(aleatorio);
        String tokenSolicitud = java.util.HexFormat.of().withUpperCase().formatHex(aleatorio);
        java.util.Map<String, Object> s = new java.util.LinkedHashMap<>(dao.crearSolicitudPago(idEstablecimiento, valor, tokenSolicitud));
        s.put("qrBase64", qrGenerator.generarPngBase64(String.valueOf(s.get("contenido"))));
        return s;
    }

    /** Comercio, importe y vigencia de un cobro dinámico, para mostrarlos antes de confirmar el pago. */
    public java.util.Map<String, Object> resolverSolicitudPago(String token, String tokenSolicitud) throws SQLException {
        exigirSesion(token);
        if (!EurekaBankDao.esTokenSolicitud(tokenSolicitud)) {
            throw new IllegalArgumentException("El código no corresponde a un cobro con importe.");
        }
        java.util.Map<String, Object> s = dao.resolverSolicitudPago(tokenSolicitud);
        if (s == null) throw new NoEncontradoException("Solicitud de pago no encontrada.");
        return s;
    }

    /** ADMIN: registra un comercio con su cuenta receptora y le emite su primer QR ACTIVO. */
    public java.util.Map<String, Object> registrarEstablecimiento(String token, EstablecimientoDto d) throws SQLException {
        exigirAdmin(token);
        if (d == null) throw new IllegalArgumentException("Datos del comercio requeridos.");
        String nombre = requerido(d.getNombre(), "nombre", 120);
        String ruc = requerido(d.getRuc(), "RUC", 13);
        if (!ruc.matches("\\d{13}")) throw new IllegalArgumentException("El RUC debe tener 13 dígitos.");
        String direccion = requerido(d.getDireccion(), "dirección", 200);
        String cuenta = requerido(d.getCuentaReceptora(), "cuenta receptora", 8);
        if (!cuentaValida(cuenta)) throw new IllegalArgumentException("La cuenta receptora debe tener 8 caracteres.");
        String telefono = opcional(d.getTelefono(), "teléfono", 20);
        String correo = opcional(d.getCorreo(), "correo", 120);
        if (telefono != null && !telefono.matches("[0-9+ ()-]{6,20}")) throw new IllegalArgumentException("Teléfono inválido.");
        if (correo != null && !correo.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) throw new IllegalArgumentException("Correo inválido.");
        return dao.registrarEstablecimiento(new EstablecimientoDto(0, nombre, ruc, direccion, telefono, correo, cuenta, null, "ACTIVO"));
    }

    /** Decodifica en el servidor la imagen de un QR y devuelve su token y el comercio activo. */
    public java.util.Map<String, Object> leerQr(String token, String imagenBase64) throws SQLException {
        ec.edu.monster.seguridad.LimiteLecturasQr.registrar(exigirSesion(token).usuario());
        if (imagenBase64 == null || imagenBase64.isBlank()) throw new IllegalArgumentException("Adjunte la imagen del código QR.");
        String datos = imagenBase64.strip();
        int coma = datos.indexOf(',');
        if (datos.startsWith("data:") && coma > 0) datos = datos.substring(coma + 1);
        if (datos.length() > 8_000_000) throw new IllegalArgumentException("La imagen supera el tamaño permitido (6 MB).");
        byte[] bytes;
        try {
            bytes = java.util.Base64.getMimeDecoder().decode(datos);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("La imagen no está en Base64 válido.");
        }
        String texto = qrGenerator.decodificar(bytes).strip();
        String tokenQr = texto.startsWith("EUREKABANK|PAY|") ? texto.substring("EUREKABANK|PAY|".length()).strip() : texto;
        EstablecimientoDto comercio = dao.buscarEstablecimientoPorToken(tokenQr);
        if (comercio == null) throw new NoEncontradoException("El código QR no corresponde a un comercio activo.");
        java.util.Map<String, Object> r = new java.util.LinkedHashMap<>();
        r.put("tokenQr", tokenQr);
        r.put("establecimiento", comercio);
        return r;
    }

    public java.util.Map<String, Object> comprobante(String token, String referencia) throws SQLException {
        SesionesActivas.Sesion sesion = exigirSesion(token);
        if (referencia == null || referencia.isBlank() || referencia.length() > 50) throw new IllegalArgumentException("Referencia inválida.");
        java.util.Map<String, Object> c = dao.obtenerComprobante(sesion.codigoCliente(), referencia.strip());
        if (c == null) throw new NoEncontradoException("No existe un pago con esa referencia.");
        return c;
    }

    /** ADMIN (RF02/RF03): clientes del banco, filtrados por código, documento o nombre. */
    public List<java.util.Map<String, Object>> listarClientes(String token, String filtro) throws SQLException {
        exigirAdmin(token);
        return dao.listarClientes(filtro == null ? "" : filtro.strip());
    }

    public java.util.Map<String, Object> obtenerCliente(String token, String codigo) throws SQLException {
        exigirAdmin(token);
        if (codigo == null || !codigo.strip().matches("\\d{5}")) throw new IllegalArgumentException("Código de cliente inválido.");
        java.util.Map<String, Object> c = dao.obtenerCliente(codigo.strip());
        if (c == null) throw new NoEncontradoException("Cliente no encontrado.");
        return c;
    }

    /** ADMIN: registra un cliente con su primera cuenta (saldo 0) y su usuario de acceso con rol CLIENTE. */
    public java.util.Map<String, Object> registrarCliente(String token, java.util.Map<String, Object> body) throws SQLException {
        exigirAdmin(token);
        if (body == null) throw new IllegalArgumentException("Datos del cliente requeridos.");
        java.util.function.Function<String, String> campo = k -> body.get(k) == null ? null : String.valueOf(body.get(k));
        java.util.Map<String, String> d = new java.util.HashMap<>();
        d.put("paterno", requerido(campo.apply("paterno"), "apellido paterno", 25).toUpperCase());
        d.put("materno", requerido(campo.apply("materno"), "apellido materno", 25).toUpperCase());
        d.put("nombre", requerido(campo.apply("nombre"), "nombre", 30).toUpperCase());
        String dni = requerido(campo.apply("dni"), "documento", 8);
        if (!dni.matches("\\d{8}")) throw new IllegalArgumentException("El documento debe tener 8 dígitos.");
        d.put("dni", dni);
        d.put("ciudad", requerido(campo.apply("ciudad"), "ciudad", 30).toUpperCase());
        d.put("direccion", requerido(campo.apply("direccion"), "dirección", 50).toUpperCase());
        String telefono = opcional(campo.apply("telefono"), "teléfono", 20);
        if (telefono != null && !telefono.matches("[0-9 +-]{6,20}")) throw new IllegalArgumentException("Teléfono inválido.");
        d.put("telefono", telefono);
        String correo = opcional(campo.apply("correo"), "correo", 50);
        if (correo != null && !correo.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) throw new IllegalArgumentException("Correo inválido.");
        d.put("correo", correo);
        String usuario = requerido(campo.apply("usuario"), "usuario", 30);
        if (!usuario.matches("[A-Za-z0-9._-]{3,30}"))
            throw new IllegalArgumentException("El usuario debe tener de 3 a 30 letras, dígitos, '.', '_' o '-'.");
        d.put("usuario", usuario);
        String moneda = requerido(campo.apply("moneda"), "moneda", 2);
        if (!moneda.matches("0[123]")) throw new IllegalArgumentException("Moneda no válida (01 soles, 02 dólares, 03 euros).");
        d.put("moneda", moneda);
        String contrasena = campo.apply("contrasena") == null ? "" : campo.apply("contrasena");
        if (contrasena.length() < 8 || contrasena.length() > 128 || contrasena.chars().noneMatch(Character::isLetter)
                || contrasena.chars().noneMatch(Character::isDigit))
            throw new IllegalArgumentException("La contraseña debe tener al menos 8 caracteres, con letras y dígitos.");
        return dao.registrarCliente(d, ec.edu.monster.seguridad.PasswordHasher.crear(contrasena.toCharArray()));
    }

    private static String requerido(String valor, String campo, int max) {
        String v = opcional(valor, campo, max);
        if (v == null) throw new IllegalArgumentException("El campo " + campo + " es obligatorio.");
        return v;
    }

    private static String opcional(String valor, String campo, int max) {
        if (valor == null || valor.isBlank()) return null;
        String v = valor.strip();
        if (v.length() > max) throw new IllegalArgumentException("El campo " + campo + " admite hasta " + max + " caracteres.");
        return v;
    }

    /** El recurso pedido no existe (HTTP 404). */
    public static final class NoEncontradoException extends RuntimeException {
        public NoEncontradoException(String mensaje) { super(mensaje); }
    }

    private void exigirAdmin(String token) {
        if (!exigirSesion(token).esAdmin()) throw new SinPermisoException("Esta operación requiere el rol ADMIN.");
    }

    /** La sesión es válida pero no tiene el rol requerido (HTTP 403). */
    public static final class SinPermisoException extends RuntimeException {
        public SinPermisoException(String mensaje) { super(mensaje); }
    }

    private SesionesActivas.Sesion exigirSesion(String token) {
        SesionesActivas.Sesion sesion = SesionesActivas.getInstancia().obtener(token);
        if (sesion == null) throw new SecurityException("Token ausente, inválido o caducado.");
        return sesion;
    }

    private boolean cuentaValida(String cuenta) {
        return cuenta != null && !cuenta.isBlank() && cuenta.strip().length() == 8;
    }
}
