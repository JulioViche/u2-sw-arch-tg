package ec.edu.monster.persistencia;

import ec.edu.monster.modelo.EstablecimientoDto;
import ec.edu.monster.modelo.PagoQrDto;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Acceso con Hibernate/JPA: perfil, comercios y códigos QR, historial y comprobantes de pagos QR, y clientes.
 * Los movimientos de dinero siguen en EurekaBankDao (JDBC con bloqueo de filas).
 */
public final class RepositorioJpa {
    private static final String SUCURSAL_APERTURA = "001";
    private static final String EMPLEADO_APERTURA = "0001";
    private static final SecureRandom ALEATORIO = new SecureRandom();

    /** Rol del usuario (ADMIN o CLIENTE). */
    public String obtenerRol(String usuario) {
        return Jpa.leer(em -> {
            Credencial c = em.find(Credencial.class, usuario);
            return c != null && "ADMIN".equalsIgnoreCase(texto(c.rol)) ? "ADMIN" : "CLIENTE";
        });
    }

    public Map<String, Object> obtenerPerfil(String codigoCliente) {
        return Jpa.leer(em -> {
            Cliente c = em.find(Cliente.class, codigoCliente);
            Map<String, Object> perfil = new LinkedHashMap<>();
            if (c != null) {
                perfil.put("identificacion", texto(c.dni));
                perfil.put("nombre", c.nombreCompleto());
                perfil.put("ciudad", texto(c.ciudad));
                perfil.put("direccion", texto(c.direccion));
                perfil.put("telefono", texto(c.telefono));
                perfil.put("correo", texto(c.correo));
            }
            return perfil;
        });
    }

    public Map<String, Object> registrarEstablecimiento(EstablecimientoDto d) {
        return Jpa.enTransaccion(em -> {
            Cuenta cuenta = em.find(Cuenta.class, d.getCuentaReceptora(), LockModeType.PESSIMISTIC_WRITE);
            if (cuenta == null) throw new IllegalArgumentException("La cuenta receptora no existe.");
            if (!"ACTIVO".equals(texto(cuenta.estado))) throw new IllegalArgumentException("La cuenta receptora no está ACTIVA.");
            List<Establecimiento> repetidos = em.createQuery(
                    "SELECT e FROM Establecimiento e WHERE e.ruc = :ruc OR e.cuentaReceptora = :cuenta", Establecimiento.class)
                    .setParameter("ruc", d.getRuc()).setParameter("cuenta", d.getCuentaReceptora()).getResultList();
            if (!repetidos.isEmpty()) throw new IllegalArgumentException(d.getRuc().equals(texto(repetidos.get(0).ruc))
                    ? "Ya existe un comercio con ese RUC." : "La cuenta receptora ya pertenece a otro comercio.");
            Establecimiento e = new Establecimiento();
            e.nombre = d.getNombre(); e.ruc = d.getRuc(); e.direccion = d.getDireccion();
            e.telefono = d.getTelefono(); e.correo = d.getCorreo(); e.cuentaReceptora = d.getCuentaReceptora(); e.estado = "ACTIVO";
            em.persist(e);
            CodigoQr qr = nuevoQr(e);
            em.persist(qr);
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("idEstablecimiento", e.id);
            r.put("nombre", e.nombre);
            r.put("ruc", e.ruc);
            r.put("cuentaReceptora", e.cuentaReceptora);
            r.put("tokenQr", qr.token);
            r.put("estado", "ACTIVO");
            return r;
        });
    }

    public Map<String, Object> emitirCodigoQr(int idEstablecimiento) {
        return Jpa.enTransaccion(em -> {
            Establecimiento e = em.find(Establecimiento.class, idEstablecimiento, LockModeType.PESSIMISTIC_WRITE);
            if (e == null || !"ACTIVO".equals(e.estado)) throw new IllegalArgumentException("El comercio no existe o no está activo.");
            // Un comercio tiene un solo QR activo: el nuevo reemplaza al anterior.
            em.createQuery("UPDATE CodigoQr q SET q.estado = 'INACTIVO' WHERE q.establecimiento = :e AND q.estado = 'ACTIVO'")
                    .setParameter("e", e).executeUpdate();
            CodigoQr qr = nuevoQr(e);
            em.persist(qr);
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("idQr", qr.id.longValue());
            r.put("idEstablecimiento", e.id);
            r.put("establecimiento", e.nombre);
            r.put("tokenQr", qr.token);
            r.put("estado", "ACTIVO");
            return r;
        });
    }

    public List<Map<String, Object>> listarCodigosQr() {
        return Jpa.leer(em -> em.createQuery(
                "SELECT q FROM CodigoQr q JOIN FETCH q.establecimiento ORDER BY q.id DESC", CodigoQr.class)
                .getResultList().stream().map(q -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("idQr", q.id.longValue());
                    m.put("idEstablecimiento", q.establecimiento.id);
                    m.put("establecimiento", q.establecimiento.nombre);
                    m.put("tokenQr", q.token);
                    m.put("estado", q.estado);
                    m.put("creacion", String.valueOf(q.creacion).replace('T', ' '));
                    m.put("expiracion", q.expiracion == null ? "" : q.expiracion.toString().replace('T', ' '));
                    return m;
                }).toList());
    }

    public List<PagoQrDto> listarPagosQr(String codigoCliente) {
        return Jpa.leer(em -> em.createQuery(
                "SELECT p FROM Pago p JOIN FETCH p.establecimiento WHERE p.codigoCliente = :c ORDER BY p.id DESC", Pago.class)
                .setParameter("c", codigoCliente).getResultList().stream()
                .map(p -> new PagoQrDto(p.referencia, p.cuentaOrigen, p.establecimiento.nombre, p.importe, p.moneda,
                        p.estado, String.valueOf(p.fecha))).toList());
    }

    /** Comprobante de un pago del cliente, o null si no existe o es de otro cliente. */
    public Map<String, Object> obtenerComprobante(String codigoCliente, String referencia) {
        return Jpa.leer(em -> em.createQuery(
                "SELECT p FROM Pago p JOIN FETCH p.establecimiento WHERE p.referencia = :r AND p.codigoCliente = :c", Pago.class)
                .setParameter("r", referencia).setParameter("c", codigoCliente).getResultStream().findFirst().map(p -> {
                    Map<String, Object> c = new LinkedHashMap<>();
                    c.put("referencia", p.referencia);
                    c.put("fecha", String.valueOf(p.fecha));
                    c.put("establecimiento", p.establecimiento.nombre);
                    c.put("ruc", p.establecimiento.ruc);
                    c.put("cuentaOrigen", p.cuentaOrigen);
                    c.put("cuentaDestino", p.establecimiento.cuentaReceptora);
                    c.put("importe", p.importe);
                    c.put("moneda", p.moneda);
                    c.put("estado", p.estado);
                    return c;
                }).orElse(null));
    }

    public List<Map<String, Object>> listarClientes(String filtro) {
        String f = filtro == null ? "" : filtro.strip().toUpperCase();
        return Jpa.leer(em -> {
            Map<String, String> usuarios = new LinkedHashMap<>();
            em.createQuery("SELECT u FROM Credencial u", Credencial.class).getResultList()
                    .forEach(u -> usuarios.putIfAbsent(u.codigoCliente, u.usuario));
            return em.createQuery("SELECT DISTINCT c FROM Cliente c LEFT JOIN FETCH c.cuentas "
                    + "WHERE :f = '' OR c.codigo LIKE :p OR c.dni LIKE :p OR UPPER(c.nombre) LIKE :p "
                    + "OR UPPER(c.paterno) LIKE :p OR UPPER(c.materno) LIKE :p ORDER BY c.codigo", Cliente.class)
                    .setParameter("f", f).setParameter("p", "%" + f + "%").getResultList().stream().map(c -> {
                        Map<String, Object> m = new LinkedHashMap<>();
                        m.put("codigo", c.codigo);
                        m.put("nombreCompleto", c.nombreCompleto());
                        m.put("dni", c.dni);
                        m.put("ciudad", texto(c.ciudad));
                        m.put("telefono", texto(c.telefono));
                        m.put("correo", texto(c.correo));
                        m.put("usuario", usuarios.getOrDefault(c.codigo, ""));
                        m.put("cuentas", c.cuentas.stream().filter(k -> "ACTIVO".equals(k.estado)).count());
                        return m;
                    }).toList();
        });
    }

    /** Detalle de un cliente con sus cuentas, o null si no existe. */
    public Map<String, Object> obtenerCliente(String codigo) {
        return Jpa.leer(em -> {
            Cliente c = em.find(Cliente.class, codigo);
            if (c == null) return null;
            Credencial u = em.createQuery("SELECT u FROM Credencial u WHERE u.codigoCliente = :c", Credencial.class)
                    .setParameter("c", codigo).getResultStream().findFirst().orElse(null);
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("codigo", c.codigo);
            m.put("paterno", texto(c.paterno));
            m.put("materno", texto(c.materno));
            m.put("nombre", texto(c.nombre));
            m.put("dni", c.dni);
            m.put("ciudad", texto(c.ciudad));
            m.put("direccion", texto(c.direccion));
            m.put("telefono", texto(c.telefono));
            m.put("correo", texto(c.correo));
            m.put("usuario", u == null ? "" : u.usuario);
            m.put("rol", u == null ? "" : texto(u.rol));
            m.put("cuentas", c.cuentas.stream().map(k -> Map.of("numero", k.codigo, "moneda", k.moneda, "saldo", k.saldo)).toList());
            return m;
        });
    }

    /** Alta de cliente con su primera cuenta (saldo 0) y su usuario CLIENTE. Los datos llegan ya validados. */
    public Map<String, Object> registrarCliente(String paterno, String materno, String nombre, String dni, String ciudad,
                                                String direccion, String telefono, String correo, String usuario,
                                                String hashContrasena, String moneda) {
        return Jpa.enTransaccion(em -> {
            // Bloquear los contadores serializa las altas: dos registros simultáneos no pueden tomar el mismo código.
            Contador contador = em.find(Contador.class, "Cliente", LockModeType.PESSIMISTIC_WRITE);
            Sucursal sucursal = em.find(Sucursal.class, SUCURSAL_APERTURA, LockModeType.PESSIMISTIC_WRITE);
            if (em.find(Credencial.class, usuario) != null) throw new IllegalArgumentException("El usuario ya existe.");
            if (!em.createQuery("SELECT c.codigo FROM Cliente c WHERE c.dni = :d", String.class).setParameter("d", dni)
                    .getResultList().isEmpty()) throw new IllegalArgumentException("Ya existe un cliente con ese documento.");
            int numero = em.createQuery("SELECT c.codigo FROM Cliente c", String.class).getResultStream()
                    .mapToInt(RepositorioJpa::entero).max().orElse(0) + 1;
            String codigo = String.format("%05d", numero);
            if (contador != null) contador.item = Math.max(contador.item, numero);
            int correlativo = em.createQuery("SELECT k.codigo FROM Cuenta k WHERE k.sucursal = :s", String.class)
                    .setParameter("s", SUCURSAL_APERTURA).getResultStream()
                    .mapToInt(k -> entero(k.substring(3))).max().orElse(0) + 1;
            sucursal.contadorCuentas = Math.max(sucursal.contadorCuentas, correlativo);
            String numeroCuenta = SUCURSAL_APERTURA + String.format("%05d", correlativo);

            Cliente c = new Cliente();
            c.codigo = codigo; c.paterno = paterno; c.materno = materno; c.nombre = nombre; c.dni = dni;
            c.ciudad = ciudad; c.direccion = direccion; c.telefono = telefono; c.correo = correo;
            em.persist(c);
            Cuenta k = new Cuenta();
            k.codigo = numeroCuenta; k.moneda = moneda; k.sucursal = SUCURSAL_APERTURA; k.empleadoCreacion = EMPLEADO_APERTURA;
            k.cliente = c; k.saldo = BigDecimal.ZERO; k.fechaCreacion = LocalDate.now(); k.estado = "ACTIVO";
            k.contadorMovimientos = 0; k.clave = String.format("%06d", ALEATORIO.nextInt(1_000_000));
            em.persist(k);
            Credencial u = new Credencial();
            u.usuario = usuario; u.contrasena = hashContrasena; u.codigoCliente = codigo; u.rol = "CLIENTE";
            em.persist(u);

            Map<String, Object> r = new LinkedHashMap<>();
            r.put("codigo", codigo);
            r.put("nombreCompleto", c.nombreCompleto());
            r.put("cuenta", numeroCuenta);
            r.put("moneda", moneda);
            r.put("usuario", usuario);
            return r;
        });
    }

    private static CodigoQr nuevoQr(Establecimiento e) {
        CodigoQr qr = new CodigoQr();
        qr.establecimiento = e;
        qr.token = UUID.randomUUID().toString();
        qr.estado = "ACTIVO";
        return qr;
    }

    private static int entero(String s) {
        try { return Integer.parseInt(s.strip()); } catch (NumberFormatException e) { return 0; }
    }

    private static String texto(String valor) { return valor == null ? "" : valor.strip(); }
}
