package ec.edu.monster.servicios;

import ec.edu.monster.db.EurekaBankDao;
import ec.edu.monster.modelo.Administracion;
import ec.edu.monster.modelo.AgenciaDto;
import ec.edu.monster.modelo.CuentaDto;
import ec.edu.monster.modelo.EstablecimientoDto;
import ec.edu.monster.modelo.Movimiento;
import ec.edu.monster.modelo.PagoQrDto;
import ec.edu.monster.modelo.SolicitudTransferencia;
import ec.edu.monster.modelo.TasaCambioDto;
import ec.edu.monster.seguridad.PasswordHasher;
import ec.edu.monster.seguridad.SesionesActivas;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

public final class EurekaService {
    private static final String EMPLEADO_DEPOSITO = "0001";
    private static final java.security.SecureRandom ALEATORIO = new java.security.SecureRandom();
    private final EurekaBankDao dao = new EurekaBankDao();
    private final FrankfurterClient frankfurter = new FrankfurterClient();
    private final QrGenerator qrGenerator = new QrGenerator();
    /** Perfil, comercios/QR, historial, comprobantes y clientes con Hibernate/JPA; el dinero sigue en el DAO (JDBC). */
    private final ec.edu.monster.persistencia.RepositorioJpa jpa = new ec.edu.monster.persistencia.RepositorioJpa();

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
        return codigoCliente == null ? null : SesionesActivas.getInstancia().crear(usuarioNormalizado, codigoCliente, jpa.obtenerRol(usuarioNormalizado));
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

    /** Decodifica la imagen (Base64, admite prefijo data:image/...;base64,) y devuelve el token QR del comercio. */
    public String leerQr(String token, String imagenBase64) {
        ec.edu.monster.seguridad.LimiteLecturasQr.registrar(exigirSesion(token).usuario());
        if (imagenBase64 == null || imagenBase64.isBlank()) throw new IllegalArgumentException("Adjunte la imagen del código QR.");
        String datos = imagenBase64.strip();
        int coma = datos.indexOf(',');
        if (datos.startsWith("data:") && coma > 0) datos = datos.substring(coma + 1);
        if (datos.length() > 11_200_000) throw new IllegalArgumentException("La imagen supera el tamaño permitido (8 MB).");
        byte[] bytes;
        try {
            bytes = java.util.Base64.getMimeDecoder().decode(datos);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("La imagen no está en Base64 válido.");
        }
        String texto = qrGenerator.decodificar(bytes).strip();
        return texto.startsWith("EUREKABANK|PAY|") ? texto.substring("EUREKABANK|PAY|".length()).strip() : texto;
    }

    public PagoQrDto pagarConQr(String token, String cuentaOrigen, String tokenQr,
                                BigDecimal importe, String claveIdempotencia) throws SQLException {
        SesionesActivas.Sesion sesion = exigirSesion(token);
        if (sesion.codigoCliente() == null) {
            throw new SecurityException("Cliente no asociado a la sesión.");
        }
        if (cuentaOrigen == null || cuentaOrigen.isBlank() || tokenQr == null || tokenQr.isBlank()) {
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
                ? java.util.UUID.randomUUID().toString()
                : claveIdempotencia.strip();
        return dao.pagarConQr(sesion.codigoCliente(), cuentaOrigen.strip(), tokenQr, importeNormalizado, idemp);
    }

    public List<PagoQrDto> listarPagosQr(String token) throws SQLException {
        SesionesActivas.Sesion sesion = exigirSesion(token);
        if (sesion.codigoCliente() == null) return List.of();
        return jpa.listarPagosQr(sesion.codigoCliente());
    }

    public boolean anularPagoQr(String token, String referencia) throws SQLException {
        SesionesActivas.Sesion sesion = exigirSesion(token);
        if (sesion.codigoCliente() == null || referencia == null || referencia.isBlank()) return false;
        return dao.anularPagoQr(sesion.codigoCliente(), referencia.strip());
    }

    public Administracion.Perfil perfil(String token) {
        SesionesActivas.Sesion sesion = exigirSesion(token);
        Administracion.Perfil p = Administracion.de(jpa.obtenerPerfil(sesion.codigoCliente()), new Administracion.Perfil());
        p.codigoCliente = sesion.codigoCliente();
        p.usuario = sesion.usuario();
        p.rol = sesion.esAdmin() ? "ADMIN" : "CLIENTE";
        return p;
    }

    public Administracion.Comprobante comprobante(String token, String referencia) {
        SesionesActivas.Sesion sesion = exigirSesion(token);
        if (referencia == null || referencia.isBlank() || referencia.length() > 50) throw new IllegalArgumentException("Referencia inválida.");
        Map<String, Object> c = jpa.obtenerComprobante(sesion.codigoCliente(), referencia.strip());
        if (c == null) throw new IllegalArgumentException("No existe un pago con esa referencia.");
        return Administracion.de(c, new Administracion.Comprobante());
    }

    /** ADMIN: registra un comercio con su cuenta receptora y le emite su primer QR ACTIVO. */
    public Administracion.ComercioRegistrado registrarEstablecimiento(String token, String nombre, String ruc, String direccion,
                                                                      String telefono, String correo, String cuenta) {
        exigirAdmin(token);
        String n = requerido(nombre, "nombre", 120), r = requerido(ruc, "RUC", 13);
        if (!r.matches("\\d{13}")) throw new IllegalArgumentException("El RUC debe tener 13 dígitos.");
        String d = requerido(direccion, "dirección", 200), k = requerido(cuenta, "cuenta receptora", 8);
        if (!k.matches("\\d{8}")) throw new IllegalArgumentException("La cuenta receptora debe tener 8 dígitos.");
        String t = opcional(telefono, "teléfono", 20), c = opcional(correo, "correo", 120);
        if (t != null && !t.matches("[0-9+ ()-]{6,20}")) throw new IllegalArgumentException("Teléfono inválido.");
        if (c != null && !c.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) throw new IllegalArgumentException("Correo inválido.");
        return Administracion.de(jpa.registrarEstablecimiento(new EstablecimientoDto(0, n, r, d, t, c, k, null, "ACTIVO")),
                new Administracion.ComercioRegistrado());
    }

    /** ADMIN: emite un QR nuevo para el comercio; el anterior queda INACTIVO. */
    public Administracion.CodigoQr emitirCodigoQr(String token, int idEstablecimiento) {
        exigirAdmin(token);
        if (idEstablecimiento <= 0) throw new IllegalArgumentException("Indique el comercio.");
        return Administracion.de(jpa.emitirCodigoQr(idEstablecimiento), new Administracion.CodigoQr());
    }

    public List<Administracion.CodigoQr> listarCodigosQr(String token) {
        exigirAdmin(token);
        return jpa.listarCodigosQr().stream().map(m -> Administracion.de(m, new Administracion.CodigoQr())).toList();
    }

    /** ADMIN: cobro con QR dinámico; el importe queda fijado en el servidor, vence a los 10 minutos y se paga una vez. */
    public Administracion.SolicitudPago crearSolicitudPago(String token, int idEstablecimiento, BigDecimal importe) {
        exigirAdmin(token);
        if (idEstablecimiento <= 0) throw new IllegalArgumentException("Indique el comercio.");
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
        try {
            Administracion.SolicitudPago s = Administracion.de(
                    dao.crearSolicitudPago(idEstablecimiento, valor, tokenSolicitud), new Administracion.SolicitudPago());
            s.qrBase64 = qrGenerator.generarPngBase64(s.contenido);
            return s;
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudo crear la solicitud de pago.", e);
        }
    }

    /** Comercio, importe y vigencia de un cobro dinámico, para mostrarlos antes de confirmar el pago. */
    public Administracion.SolicitudPago resolverSolicitudPago(String token, String tokenSolicitud) {
        exigirSesion(token);
        if (!EurekaBankDao.esTokenSolicitud(tokenSolicitud)) {
            throw new IllegalArgumentException("El código no corresponde a un cobro con importe.");
        }
        try {
            Map<String, Object> m = dao.resolverSolicitudPago(tokenSolicitud);
            if (m == null) throw new IllegalArgumentException("Solicitud de pago no encontrada.");
            return Administracion.de(m, new Administracion.SolicitudPago());
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudo consultar la solicitud de pago.", e);
        }
    }

    /** ADMIN (RF02/RF03): clientes filtrados por código, documento o nombre. */
    public List<Administracion.ClienteResumen> listarClientes(String token, String filtro) {
        exigirAdmin(token);
        return jpa.listarClientes(filtro).stream().map(m -> Administracion.de(m, new Administracion.ClienteResumen())).toList();
    }

    public Administracion.ClienteDetalle obtenerCliente(String token, String codigo) {
        exigirAdmin(token);
        if (codigo == null || !codigo.strip().matches("\\d{5}")) throw new IllegalArgumentException("Código de cliente inválido.");
        Map<String, Object> c = jpa.obtenerCliente(codigo.strip());
        if (c == null) throw new IllegalArgumentException("Cliente no encontrado.");
        return Administracion.de(c, new Administracion.ClienteDetalle());
    }

    /** ADMIN: registra un cliente con su primera cuenta (saldo 0) y su usuario de acceso con rol CLIENTE. */
    public Administracion.ClienteRegistrado registrarCliente(String token, String paterno, String materno, String nombre, String dni,
            String ciudad, String direccion, String telefono, String correo, String usuario, String contrasena, String moneda) {
        exigirAdmin(token);
        String doc = requerido(dni, "documento", 8);
        if (!doc.matches("\\d{8}")) throw new IllegalArgumentException("El documento debe tener 8 dígitos.");
        String tel = opcional(telefono, "teléfono", 20);
        if (tel != null && !tel.matches("[0-9 +-]{6,20}")) throw new IllegalArgumentException("Teléfono inválido.");
        String mail = opcional(correo, "correo", 50);
        if (mail != null && !mail.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) throw new IllegalArgumentException("Correo inválido.");
        String usr = requerido(usuario, "usuario", 30);
        if (!usr.matches("[A-Za-z0-9._-]{3,30}"))
            throw new IllegalArgumentException("El usuario debe tener de 3 a 30 letras, dígitos, '.', '_' o '-'.");
        String mon = requerido(moneda, "moneda", 2);
        if (!mon.matches("0[123]")) throw new IllegalArgumentException("Moneda no válida (01 soles, 02 dólares, 03 euros).");
        String clave = contrasena == null ? "" : contrasena;
        if (clave.length() < 8 || clave.length() > 128 || clave.chars().noneMatch(Character::isLetter)
                || clave.chars().noneMatch(Character::isDigit))
            throw new IllegalArgumentException("La contraseña debe tener al menos 8 caracteres, con letras y dígitos.");
        return Administracion.de(jpa.registrarCliente(requerido(paterno, "apellido paterno", 25).toUpperCase(),
                requerido(materno, "apellido materno", 25).toUpperCase(), requerido(nombre, "nombre", 30).toUpperCase(), doc,
                requerido(ciudad, "ciudad", 30).toUpperCase(), requerido(direccion, "dirección", 50).toUpperCase(), tel, mail, usr,
                PasswordHasher.crearHash(clave.toCharArray()), mon), new Administracion.ClienteRegistrado());
    }

    private void exigirAdmin(String token) {
        if (!exigirSesion(token).esAdmin()) throw new SinPermisoException("Esta operación requiere el rol ADMIN.");
    }

    private static String requerido(String valor, String campo, int max) {
        String v = opcional(valor, campo, max);
        if (v == null) throw new IllegalArgumentException("El campo " + campo + " es obligatorio.");
        return v;
    }

    private static String opcional(String valor, String campo, int max) {
        if (valor == null || valor.isBlank()) return null;
        String v = valor.strip();
        if (v.length() > max) throw new IllegalArgumentException("El campo " + campo + " admite máximo " + max + " caracteres.");
        return v;
    }

    /** Operación permitida solo al rol ADMIN. */
    public static final class SinPermisoException extends RuntimeException {
        public SinPermisoException(String mensaje) { super(mensaje); }
    }

    private SesionesActivas.Sesion exigirSesion(String token) {
        SesionesActivas.Sesion sesion = SesionesActivas.getInstancia().obtener(token);
        if (sesion == null) throw new SecurityException("Token ausente, inválido o caducado.");
        return sesion;
    }
}
