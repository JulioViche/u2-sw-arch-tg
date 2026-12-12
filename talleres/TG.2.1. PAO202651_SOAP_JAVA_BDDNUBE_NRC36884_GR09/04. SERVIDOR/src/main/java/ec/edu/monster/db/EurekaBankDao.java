package ec.edu.monster.db;

import ec.edu.monster.modelo.AgenciaDto;
import ec.edu.monster.modelo.CuentaDto;
import ec.edu.monster.modelo.EstablecimientoDto;
import ec.edu.monster.modelo.Movimiento;
import ec.edu.monster.modelo.PagoQrDto;
import ec.edu.monster.modelo.SolicitudTransferencia;
import ec.edu.monster.seguridad.PasswordHasher;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class EurekaBankDao {
    private static final String CODIGO_TIPO_DEPOSITO = "003";

    public boolean autenticar(String usuario, char[] contrasena) throws SQLException {
        if (contrasena == null) {
            return false;
        }

        try {
            String hashGuardado;
            try (Connection cn = ConexionDB.getInstancia().getConnection();
                    PreparedStatement ps = cn.prepareStatement(
                            "SELECT contrasena FROM Credenciales WHERE usuario = ?")) {
                ps.setString(1, usuario);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        return false;
                    }
                    hashGuardado = rs.getString("contrasena");
                }
            }
            return PasswordHasher.verificar(contrasena, hashGuardado);
        } finally {
            Arrays.fill(contrasena, '\0');
        }
    }

    public String obtenerCodigoCliente(String usuario) throws SQLException {
        try (Connection cn = ConexionDB.getInstancia().getConnection();
                PreparedStatement ps = cn.prepareStatement("SELECT chr_cliecodigo FROM Credenciales WHERE usuario = ?")) {
            ps.setString(1, usuario);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getString(1) != null ? rs.getString(1).strip() : null;
            }
        }
    }

    public List<CuentaDto> traerCuentas(String codigoCliente) throws SQLException {
        List<CuentaDto> cuentas = new ArrayList<>();
        String sql = "SELECT chr_cuencodigo, chr_monecodigo, dec_cuensaldo FROM Cuenta "
                + "WHERE chr_cliecodigo = ? AND vch_cuenestado = 'ACTIVO' ORDER BY chr_cuencodigo";
        try (Connection cn = ConexionDB.getInstancia().getConnection();
                PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, codigoCliente);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) cuentas.add(new CuentaDto(rs.getString(1).strip(), rs.getString(2).strip(), rs.getBigDecimal(3)));
            }
        }
        return cuentas;
    }

    public List<Movimiento> traerMovimientos(String cuenta, String codigoCliente) throws SQLException {
        String sql = "SELECT m.chr_cuencodigo AS cuenta, "
                + "m.int_movinumero AS nromov, m.dtt_movifecha AS fecha, "
                + "t.vch_tipodescripcion AS tipo, t.vch_tipoaccion AS accion, "
                + "m.dec_moviimporte AS importe, m.chr_cuenreferencia AS referencia "
                + "FROM Movimiento m "
                + "INNER JOIN TipoMovimiento t ON t.chr_tipocodigo = m.chr_tipocodigo "
                + "INNER JOIN Cuenta c ON c.chr_cuencodigo = m.chr_cuencodigo "
                + "WHERE m.chr_cuencodigo = ? AND c.chr_cliecodigo = ? AND c.vch_cuenestado = 'ACTIVO' "
                + "ORDER BY m.int_movinumero DESC";
        List<Movimiento> movimientos = new ArrayList<>();

        try (Connection cn = ConexionDB.getInstancia().getConnection();
                PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, cuenta);
            ps.setString(2, codigoCliente);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Movimiento movimiento = new Movimiento();
                    movimiento.setCuenta(rs.getString("cuenta"));
                    movimiento.setNromov(rs.getInt("nromov"));
                    movimiento.setFecha(rs.getDate("fecha"));
                    movimiento.setTipo(rs.getString("tipo"));
                    movimiento.setAccion(rs.getString("accion"));
                    movimiento.setImporte(rs.getBigDecimal("importe"));
                    String referencia = rs.getString("referencia");
                    movimiento.setCuentaReferencia(referencia == null ? null : referencia.strip());
                    movimientos.add(movimiento);
                }
            }
        }

        return movimientos;
    }

    public void registrarDeposito(String cuenta, BigDecimal importe, String codigoEmpleado, String codigoCliente)
            throws SQLException {
        try (Connection cn = ConexionDB.getInstancia().getConnection()) {
            cn.setAutoCommit(false);
            try {
                BigDecimal saldo;
                try (PreparedStatement ps = cn.prepareStatement(
                        "SELECT dec_cuensaldo FROM Cuenta "
                        + "WHERE chr_cuencodigo = ? AND chr_cliecodigo = ? AND vch_cuenestado = 'ACTIVO' "
                        + "FOR UPDATE")) {
                    ps.setString(1, cuenta);
                    ps.setString(2, codigoCliente);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("La cuenta no existe o no está activa.");
                        }
                        saldo = rs.getBigDecimal("dec_cuensaldo");
                    }
                }

                int siguienteMovimiento;
                try (PreparedStatement ps = cn.prepareStatement(
                        "SELECT COALESCE(MAX(int_movinumero), 0) + 1 AS siguiente "
                        + "FROM Movimiento WHERE chr_cuencodigo = ?")) {
                    ps.setString(1, cuenta);
                    try (ResultSet rs = ps.executeQuery()) {
                        rs.next();
                        siguienteMovimiento = rs.getInt("siguiente");
                    }
                }

                try (PreparedStatement ps = cn.prepareStatement(
                        "UPDATE Cuenta SET dec_cuensaldo = ?, "
                        + "int_cuencontmov = int_cuencontmov + 1 "
                        + "WHERE chr_cuencodigo = ? AND vch_cuenestado = 'ACTIVO'")) {
                    ps.setBigDecimal(1, saldo.add(importe));
                    ps.setString(2, cuenta);
                    if (ps.executeUpdate() != 1) {
                        throw new SQLException("No se pudo actualizar el saldo de la cuenta.");
                    }
                }

                try (PreparedStatement ps = cn.prepareStatement(
                        "INSERT INTO Movimiento "
                        + "(chr_cuencodigo, int_movinumero, dtt_movifecha, "
                        + "chr_emplcodigo, chr_tipocodigo, dec_moviimporte) "
                        + "VALUES (?, ?, CURRENT_DATE, ?, ?, ?)")) {
                    ps.setString(1, cuenta);
                    ps.setInt(2, siguienteMovimiento);
                    ps.setString(3, codigoEmpleado);
                    ps.setString(4, CODIGO_TIPO_DEPOSITO);
                    ps.setBigDecimal(5, importe);
                    ps.executeUpdate();
                }

                cn.commit();
            } catch (SQLException | RuntimeException e) {
                try {
                    cn.rollback();
                } catch (SQLException rollbackError) {
                    e.addSuppressed(rollbackError);
                }
                throw e;
            }
        }
    }

    
    public void registrarRetiro(String cuenta, BigDecimal importe, String codigoEmpleado, String codigoCliente)
            throws SQLException {
        try (Connection cn = ConexionDB.getInstancia().getConnection()) {
            cn.setAutoCommit(false);
            try {
                BigDecimal saldo;
                try (PreparedStatement ps = cn.prepareStatement(
                        "SELECT dec_cuensaldo FROM Cuenta "
                        + "WHERE chr_cuencodigo = ? AND chr_cliecodigo = ? AND vch_cuenestado = 'ACTIVO' "
                        + "FOR UPDATE")) {
                    ps.setString(1, cuenta);
                    ps.setString(2, codigoCliente);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("La cuenta no existe o no está activa.");
                        }
                        saldo = rs.getBigDecimal("dec_cuensaldo");
                    }
                }

                if (saldo.compareTo(importe) < 0) {
                    throw new SQLException("Saldo insuficiente para realizar el retiro.");
                }

                int siguienteMovimiento;
                try (PreparedStatement ps = cn.prepareStatement(
                        "SELECT COALESCE(MAX(int_movinumero), 0) + 1 AS siguiente "
                        + "FROM Movimiento WHERE chr_cuencodigo = ?")) {
                    ps.setString(1, cuenta);
                    try (ResultSet rs = ps.executeQuery()) {
                        rs.next();
                        siguienteMovimiento = rs.getInt("siguiente");
                    }
                }

                try (PreparedStatement ps = cn.prepareStatement(
                        "UPDATE Cuenta SET dec_cuensaldo = ?, "
                        + "int_cuencontmov = int_cuencontmov + 1 "
                        + "WHERE chr_cuencodigo = ? AND vch_cuenestado = 'ACTIVO'")) {
                    ps.setBigDecimal(1, saldo.subtract(importe));
                    ps.setString(2, cuenta);
                    if (ps.executeUpdate() != 1) {
                        throw new SQLException("No se pudo actualizar el saldo de la cuenta.");
                    }
                }

                try (PreparedStatement ps = cn.prepareStatement(
                        "INSERT INTO Movimiento "
                        + "(chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte) "
                        + "VALUES (?, ?, CURRENT_DATE, ?, '004', ?)")) {
                    ps.setString(1, cuenta);
                    ps.setInt(2, siguienteMovimiento);
                    ps.setString(3, codigoEmpleado);
                    ps.setBigDecimal(4, importe);
                    ps.executeUpdate();
                }

                cn.commit();
            } catch (SQLException e) {
                cn.rollback();
                throw e;
            }
        }
    }

    public boolean transferir(String usuario, String codigoCliente, SolicitudTransferencia solicitud) throws SQLException {
        String id = java.util.UUID.randomUUID().toString();
        try (Connection cn = ConexionDB.getInstancia().getConnection()) {
            cn.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            cn.setAutoCommit(false);
            try {
                Boolean repetida = resultadoIdempotente(cn, usuario, solicitud);
                if (repetida != null) { cn.commit(); return repetida; }
                Map<String, CuentaTransferencia> cuentas = new HashMap<>();
                var codigos = java.util.stream.Stream.of(solicitud.getCuentaOrigen(), solicitud.getCuentaDestino())
                        .sorted(Comparator.naturalOrder()).toList();
                for (String codigo : codigos) {
                    CuentaTransferencia cuenta = bloquearCuenta(cn, codigo);
                    if (cuenta == null) { cn.rollback(); return false; }
                    cuentas.put(codigo, cuenta);
                }
                repetida = resultadoIdempotente(cn, usuario, solicitud);
                if (repetida != null) { cn.commit(); return repetida; }

                CuentaTransferencia origen = cuentas.get(solicitud.getCuentaOrigen());
                CuentaTransferencia destino = cuentas.get(solicitud.getCuentaDestino());
                if (!origen.codigoCliente().equals(codigoCliente) || !origen.moneda().equals(destino.moneda())
                        || origen.saldo().compareTo(solicitud.getImporte()) < 0) {
                    cn.rollback();
                    return false;
                }

                try (PreparedStatement ps = cn.prepareStatement(
                        "INSERT INTO Transferencias (id_transferencia, usuario, clave_operacion, chr_cliecodigo, "
                                + "chr_cuencodigo_origen, chr_cuencodigo_destino, dec_importe, dtt_fecha) "
                                + "VALUES (?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP)")) {
                    ps.setString(1, id); ps.setString(2, usuario); ps.setString(3, solicitud.getClaveOperacion());
                    ps.setString(4, codigoCliente); ps.setString(5, solicitud.getCuentaOrigen());
                    ps.setString(6, solicitud.getCuentaDestino()); ps.setBigDecimal(7, solicitud.getImporte());
                    ps.executeUpdate();
                }
                actualizarSaldo(cn, solicitud.getCuentaOrigen(), solicitud.getImporte().negate());
                actualizarSaldo(cn, solicitud.getCuentaDestino(), solicitud.getImporte());
                insertarMovimientoTransferencia(cn, solicitud.getCuentaOrigen(), siguienteMovimiento(cn, solicitud.getCuentaOrigen()),
                        solicitud.getCuentaDestino(), "009", solicitud.getImporte(), id);
                insertarMovimientoTransferencia(cn, solicitud.getCuentaDestino(), siguienteMovimiento(cn, solicitud.getCuentaDestino()),
                        solicitud.getCuentaOrigen(), "008", solicitud.getImporte(), id);
                cn.commit();
                return true;
            } catch (SQLException | RuntimeException e) {
                try { cn.rollback(); } catch (SQLException rollback) { e.addSuppressed(rollback); }
                if (esClaveDuplicada(e)) return resultadoIdempotente(usuario, solicitud) == Boolean.TRUE;
                throw e;
            }
        }
    }

    private CuentaTransferencia bloquearCuenta(Connection cn, String cuenta) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement("SELECT chr_cliecodigo, chr_monecodigo, dec_cuensaldo FROM Cuenta "
                + "WHERE chr_cuencodigo = ? AND vch_cuenestado = 'ACTIVO' FOR UPDATE")) {
            ps.setString(1, cuenta);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? new CuentaTransferencia(rs.getString(1).strip(), rs.getString(2).strip(), rs.getBigDecimal(3)) : null;
            }
        }
    }

    private Boolean resultadoIdempotente(Connection cn, String usuario, SolicitudTransferencia solicitud) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement("SELECT chr_cuencodigo_origen, chr_cuencodigo_destino, dec_importe "
                + "FROM Transferencias WHERE usuario = ? AND clave_operacion = ?")) {
            ps.setString(1, usuario); ps.setString(2, solicitud.getClaveOperacion());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                return rs.getString(1).strip().equals(solicitud.getCuentaOrigen())
                        && rs.getString(2).strip().equals(solicitud.getCuentaDestino())
                        && rs.getBigDecimal(3).compareTo(solicitud.getImporte()) == 0;
            }
        }
    }

    private Boolean resultadoIdempotente(String usuario, SolicitudTransferencia solicitud) throws SQLException {
        try (Connection cn = ConexionDB.getInstancia().getConnection()) { return resultadoIdempotente(cn, usuario, solicitud); }
    }

    private static boolean esClaveDuplicada(Throwable error) {
        for (Throwable actual = error; actual != null; actual = actual.getCause()) {
            if (actual instanceof SQLException sql) {
                if (sql.getErrorCode() == 1062) return true;
                for (SQLException siguiente = sql.getNextException(); siguiente != null; siguiente = siguiente.getNextException())
                    if (siguiente.getErrorCode() == 1062) return true;
            }
        }
        return false;
    }

    private void actualizarSaldo(Connection cn, String cuenta, BigDecimal delta) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement("UPDATE Cuenta SET dec_cuensaldo = dec_cuensaldo + ?, "
                + "int_cuencontmov = int_cuencontmov + 1 WHERE chr_cuencodigo = ? AND vch_cuenestado = 'ACTIVO'")) {
            ps.setBigDecimal(1, delta); ps.setString(2, cuenta);
            if (ps.executeUpdate() != 1) throw new SQLException("No se pudo actualizar el saldo de la cuenta.");
        }
    }

    private int siguienteMovimiento(Connection cn, String cuenta) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement("SELECT COALESCE(MAX(int_movinumero), 0) + 1 FROM Movimiento WHERE chr_cuencodigo = ?")) {
            ps.setString(1, cuenta);
            try (ResultSet rs = ps.executeQuery()) { rs.next(); return rs.getInt(1); }
        }
    }

    private void insertarMovimientoTransferencia(Connection cn, String cuenta, int numero, String referencia,
            String tipo, BigDecimal importe, String id) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement("INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, "
                + "dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia, id_transferencia) "
                + "VALUES (?, ?, CURRENT_DATE, '0001', ?, ?, ?, ?)")) {
            ps.setString(1, cuenta); ps.setInt(2, numero); ps.setString(3, tipo); ps.setBigDecimal(4, importe);
            ps.setString(5, referencia); ps.setString(6, id); ps.executeUpdate();
        }
    }

    public List<AgenciaDto> listarAgenciasActivas() throws SQLException {
        String sql = "SELECT chr_agencodigo, vch_agennombre, vch_agendireccion, vch_agenciudad, "
                + "vch_agenprovincia, vch_agentelefono, vch_agencorreo, dec_agenlatitud, dec_agenlongitud, "
                + "vch_agenhorario, vch_agenservicios, vch_agenestado "
                + "FROM Agencia WHERE vch_agenestado = 'ACTIVA' ORDER BY chr_agencodigo";
        List<AgenciaDto> lista = new ArrayList<>();
        try (Connection cn = ConexionDB.getInstancia().getConnection();
             PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(new AgenciaDto(
                        rs.getString("chr_agencodigo"),
                        rs.getString("vch_agennombre"),
                        rs.getString("vch_agendireccion"),
                        rs.getString("vch_agenciudad"),
                        rs.getString("vch_agenprovincia"),
                        rs.getString("vch_agentelefono"),
                        rs.getString("vch_agencorreo"),
                        rs.getBigDecimal("dec_agenlatitud"),
                        rs.getBigDecimal("dec_agenlongitud"),
                        rs.getString("vch_agenhorario"),
                        rs.getString("vch_agenservicios"),
                        rs.getString("vch_agenestado")));
            }
        }
        return lista;
    }

    public List<EstablecimientoDto> listarEstablecimientos() throws SQLException {
        String sql = "SELECT e.int_estid, e.vch_estnombre, e.vch_estruc, e.vch_estdireccion, "
                + "e.vch_esttelefono, e.vch_estcorreo, e.chr_cuencodigo, e.vch_estestado, q.chr_qrtoken "
                + "FROM Establecimiento e "
                + "LEFT JOIN CodigoQR q ON q.int_estid = e.int_estid AND q.vch_qrestado = 'ACTIVO' "
                + "WHERE e.vch_estestado = 'ACTIVO' ORDER BY e.int_estid";
        List<EstablecimientoDto> lista = new ArrayList<>();
        try (Connection cn = ConexionDB.getInstancia().getConnection();
             PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(new EstablecimientoDto(
                        rs.getInt("int_estid"),
                        rs.getString("vch_estnombre"),
                        rs.getString("vch_estruc"),
                        rs.getString("vch_estdireccion"),
                        rs.getString("vch_esttelefono"),
                        rs.getString("vch_estcorreo"),
                        rs.getString("chr_cuencodigo"),
                        rs.getString("chr_qrtoken"),
                        rs.getString("vch_estestado")));
            }
        }
        return lista;
    }

    public EstablecimientoDto consultarQr(String tokenQr) throws SQLException {
        String tokenLimpio = limpiarTokenQr(tokenQr);
        String sql = "SELECT e.int_estid, e.vch_estnombre, e.vch_estruc, e.vch_estdireccion, "
                + "e.vch_esttelefono, e.vch_estcorreo, e.chr_cuencodigo, e.vch_estestado, q.chr_qrtoken "
                + "FROM CodigoQR q "
                + "JOIN Establecimiento e ON e.int_estid = q.int_estid "
                + "WHERE q.chr_qrtoken = ? AND q.vch_qrestado = 'ACTIVO' AND e.vch_estestado = 'ACTIVO' "
                + "AND (q.dtt_qrexpiracion IS NULL OR q.dtt_qrexpiracion > NOW())";
        try (Connection cn = ConexionDB.getInstancia().getConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, tokenLimpio);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                return new EstablecimientoDto(
                        rs.getInt("int_estid"),
                        rs.getString("vch_estnombre"),
                        rs.getString("vch_estruc"),
                        rs.getString("vch_estdireccion"),
                        rs.getString("vch_esttelefono"),
                        rs.getString("vch_estcorreo"),
                        rs.getString("chr_cuencodigo"),
                        rs.getString("chr_qrtoken"),
                        rs.getString("vch_estestado"));
            }
        }
    }

    public PagoQrDto pagarConQr(String codigoCliente, String cuentaOrigen, String tokenQr,
                                BigDecimal importe, String claveIdempotencia) throws SQLException {
        String tokenLimpio = limpiarTokenQr(tokenQr);
        try (Connection cn = ConexionDB.getInstancia().getConnection()) {
            cn.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            cn.setAutoCommit(false);
            try {
                PagoQrDto existente = buscarPagoPorIdempotencia(cn, claveIdempotencia);
                if (existente != null) {
                    cn.commit();
                    return existente;
                }

                Integer idQr = null;
                Integer idSolicitud = null;
                int idEstablecimiento;
                String nombreEstablecimiento;
                String cuentaComercio;
                if (esTokenSolicitud(tokenLimpio)) {
                    // QR dinámico: el importe lo fija la solicitud en el servidor; el que envía el cliente se ignora.
                    // FOR UPDATE bloquea la solicitud: un segundo pago simultáneo espera y luego la ve pagada.
                    try (PreparedStatement ps = cn.prepareStatement(
                            "SELECT s.int_solid, e.int_estid, e.vch_estnombre, e.chr_cuencodigo, s.dec_solimporte, "
                            + "s.bit_solpagada, (s.dtt_solexpiracion > NOW()) AS vigente "
                            + "FROM SolicitudPagoQR s JOIN Establecimiento e ON e.int_estid = s.int_estid "
                            + "WHERE s.chr_soltoken = ? AND e.vch_estestado = 'ACTIVO' FOR UPDATE")) {
                        ps.setString(1, tokenLimpio);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (!rs.next()) {
                                throw new SQLException("La solicitud de pago no existe o el comercio no está activo.");
                            }
                            if (rs.getBoolean("bit_solpagada")) {
                                throw new SQLException("Esta solicitud de pago ya fue pagada.");
                            }
                            if (!rs.getBoolean("vigente")) {
                                throw new SQLException("La solicitud de pago venció; pida al comercio un nuevo código.");
                            }
                            idSolicitud = rs.getInt("int_solid");
                            idEstablecimiento = rs.getInt("int_estid");
                            nombreEstablecimiento = rs.getString("vch_estnombre");
                            cuentaComercio = rs.getString("chr_cuencodigo");
                            importe = rs.getBigDecimal("dec_solimporte");
                        }
                    }
                } else {
                    if (importe == null || importe.signum() <= 0) {
                        throw new SQLException("El importe del pago QR debe ser mayor que cero.");
                    }
                    try (PreparedStatement ps = cn.prepareStatement(
                            "SELECT q.int_qrid, e.int_estid, e.vch_estnombre, e.chr_cuencodigo "
                            + "FROM CodigoQR q JOIN Establecimiento e ON e.int_estid = q.int_estid "
                            + "WHERE q.chr_qrtoken = ? AND q.vch_qrestado = 'ACTIVO' AND e.vch_estestado = 'ACTIVO' "
                            + "AND (q.dtt_qrexpiracion IS NULL OR q.dtt_qrexpiracion > NOW())")) {
                        ps.setString(1, tokenLimpio);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (!rs.next()) {
                                throw new SQLException("El código QR no existe, está inactivo o expiró.");
                            }
                            idQr = rs.getInt("int_qrid");
                            idEstablecimiento = rs.getInt("int_estid");
                            nombreEstablecimiento = rs.getString("vch_estnombre");
                            cuentaComercio = rs.getString("chr_cuencodigo");
                        }
                    }
                }

                if (cuentaOrigen.equals(cuentaComercio)) {
                    throw new SQLException("La cuenta origen no puede ser la misma cuenta comercial.");
                }

                Map<String, CuentaTransferencia> bloqueadas = new HashMap<>();
                for (String cod : java.util.stream.Stream.of(cuentaOrigen, cuentaComercio).sorted().toList()) {
                    CuentaTransferencia c = bloquearCuenta(cn, cod);
                    if (c == null) throw new SQLException("Cuenta no encontrada o inactiva: " + cod);
                    bloqueadas.put(cod, c);
                }

                CuentaTransferencia origen = bloqueadas.get(cuentaOrigen);
                if (!origen.codigoCliente().equals(codigoCliente)) {
                    throw new SQLException("La cuenta origen no pertenece al cliente autenticado.");
                }
                if (origen.saldo().compareTo(importe) < 0) {
                    throw new SQLException("Saldo insuficiente para realizar el pago QR.");
                }

                // El comercio cobra en la moneda de su cuenta: no se mezclan monedas en un pago.
                if (!origen.moneda().equals(bloqueadas.get(cuentaComercio).moneda())) {
                    throw new SQLException("El comercio recibe pagos en " + codigoMoneda(bloqueadas.get(cuentaComercio).moneda())
                            + "; pague desde una cuenta en esa moneda.");
                }
                String moneda = codigoMoneda(origen.moneda());
                String referencia = "QR-" + java.util.UUID.randomUUID().toString().substring(0, 8).toUpperCase();

                actualizarSaldo(cn, cuentaOrigen, importe.negate());
                actualizarSaldo(cn, cuentaComercio, importe);

                int movOrigen = siguienteMovimiento(cn, cuentaOrigen);
                try (PreparedStatement ps = cn.prepareStatement(
                        "INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) "
                        + "VALUES (?, ?, CURRENT_DATE, '0001', '004', ?, ?)")) {
                    ps.setString(1, cuentaOrigen);
                    ps.setInt(2, movOrigen);
                    ps.setBigDecimal(3, importe);
                    ps.setString(4, cuentaComercio);
                    ps.executeUpdate();
                }

                int movDestino = siguienteMovimiento(cn, cuentaComercio);
                try (PreparedStatement ps = cn.prepareStatement(
                        "INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) "
                        + "VALUES (?, ?, CURRENT_DATE, '0001', '003', ?, ?)")) {
                    ps.setString(1, cuentaComercio);
                    ps.setInt(2, movDestino);
                    ps.setBigDecimal(3, importe);
                    ps.setString(4, cuentaOrigen);
                    ps.executeUpdate();
                }

                int idPago;
                try (PreparedStatement ps = cn.prepareStatement(
                        "INSERT INTO PagoQR (vch_pagoreferencia, chr_cliecodigo, chr_cuenorigen, int_estid, int_qrid, dec_pagoimporte, vch_pagomoneda, vch_pagoestado, vch_pagoidempotencia) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, 'PAGADO', ?)", Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, referencia);
                    ps.setString(2, codigoCliente);
                    ps.setString(3, cuentaOrigen);
                    ps.setInt(4, idEstablecimiento);
                    if (idQr == null) ps.setNull(5, Types.INTEGER); else ps.setInt(5, idQr);
                    ps.setBigDecimal(6, importe);
                    ps.setString(7, moneda);
                    ps.setString(8, claveIdempotencia);
                    ps.executeUpdate();
                    try (ResultSet claves = ps.getGeneratedKeys()) {
                        if (!claves.next()) throw new SQLException("No se obtuvo el identificador del pago QR.");
                        idPago = claves.getInt(1);
                    }
                }
                if (idSolicitud != null) {
                    try (PreparedStatement ps = cn.prepareStatement(
                            "UPDATE SolicitudPagoQR SET bit_solpagada = 1, int_pagoid = ? WHERE int_solid = ?")) {
                        ps.setInt(1, idPago);
                        ps.setInt(2, idSolicitud);
                        ps.executeUpdate();
                    }
                }

                cn.commit();
                return new PagoQrDto(referencia, cuentaOrigen, nombreEstablecimiento, importe, moneda, "PAGADO",
                        java.time.LocalDateTime.now().toString());
            } catch (SQLException e) {
                cn.rollback();
                throw e;
            }
        }
    }

    public boolean anularPagoQr(String codigoCliente, String referencia) throws SQLException {
        try (Connection cn = ConexionDB.getInstancia().getConnection()) {
            cn.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            cn.setAutoCommit(false);
            try {
                String cuentaOrigen;
                String cuentaComercio;
                BigDecimal importe;
                try (PreparedStatement ps = cn.prepareStatement(
                        "SELECT p.chr_cuenorigen, e.chr_cuencodigo, p.dec_pagoimporte, p.vch_pagoestado "
                        + "FROM PagoQR p JOIN Establecimiento e ON e.int_estid = p.int_estid "
                        + "WHERE p.vch_pagoreferencia = ? AND p.chr_cliecodigo = ? FOR UPDATE")) {
                    ps.setString(1, referencia);
                    ps.setString(2, codigoCliente);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) { cn.rollback(); return false; }
                        if (!"PAGADO".equals(rs.getString("vch_pagoestado"))) { cn.rollback(); return false; }
                        cuentaOrigen = rs.getString("chr_cuenorigen");
                        cuentaComercio = rs.getString("chr_cuencodigo");
                        importe = rs.getBigDecimal("dec_pagoimporte");
                    }
                }

                Map<String, CuentaTransferencia> bloqueadas = new HashMap<>();
                for (String cod : java.util.stream.Stream.of(cuentaOrigen, cuentaComercio).sorted().toList()) {
                    CuentaTransferencia c = bloquearCuenta(cn, cod);
                    if (c == null) { cn.rollback(); return false; }
                    if (cod.equals(cuentaComercio) && c.saldo().compareTo(importe) < 0) {
                        cn.rollback();
                        return false;
                    }
                    bloqueadas.put(cod, c);
                }
                // Un pago hecho cuando el comercio cobraba en otra moneda no se revierte contra su cuenta actual.
                if (!bloqueadas.get(cuentaOrigen).moneda().equals(bloqueadas.get(cuentaComercio).moneda())) {
                    cn.rollback();
                    return false;
                }

                actualizarSaldo(cn, cuentaComercio, importe.negate());
                actualizarSaldo(cn, cuentaOrigen, importe);

                int movComercio = siguienteMovimiento(cn, cuentaComercio);
                try (PreparedStatement ps = cn.prepareStatement(
                        "INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) "
                        + "VALUES (?, ?, CURRENT_DATE, '0001', '004', ?, ?)")) {
                    ps.setString(1, cuentaComercio); ps.setInt(2, movComercio);
                    ps.setBigDecimal(3, importe); ps.setString(4, cuentaOrigen);
                    ps.executeUpdate();
                }

                int movCliente = siguienteMovimiento(cn, cuentaOrigen);
                try (PreparedStatement ps = cn.prepareStatement(
                        "INSERT INTO Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) "
                        + "VALUES (?, ?, CURRENT_DATE, '0001', '003', ?, ?)")) {
                    ps.setString(1, cuentaOrigen); ps.setInt(2, movCliente);
                    ps.setBigDecimal(3, importe); ps.setString(4, cuentaComercio);
                    ps.executeUpdate();
                }

                try (PreparedStatement ps = cn.prepareStatement(
                        "UPDATE PagoQR SET vch_pagoestado = 'ANULADO' WHERE vch_pagoreferencia = ?")) {
                    ps.setString(1, referencia);
                    ps.executeUpdate();
                }

                cn.commit();
                return true;
            } catch (SQLException e) {
                cn.rollback();
                throw e;
            }
        }
    }

    /** Longitud del token de una SolicitudPagoQR (32 bytes en hexadecimal); el QR estático usa un UUID de 36. */
    public static final int LONGITUD_TOKEN_SOLICITUD = 64;
    private static final int MINUTOS_VIGENCIA_SOLICITUD = 10;

    /** True si el texto leído del QR es el token de un cobro dinámico (SolicitudPagoQR). */
    public static boolean esTokenSolicitud(String tokenQr) {
        String t = limpiarTokenQr(tokenQr);
        return t.length() == LONGITUD_TOKEN_SOLICITUD && t.chars().allMatch(c -> Character.digit(c, 16) >= 0);
    }

    /** Crea un cobro con QR dinámico; la vigencia se calcula con el reloj de MySQL, el mismo que usa el pago. */
    public Map<String, Object> crearSolicitudPago(int idEstablecimiento, BigDecimal importe, String token) throws SQLException {
        try (Connection cn = ConexionDB.getInstancia().getConnection()) {
            String moneda;
            try (PreparedStatement ps = cn.prepareStatement(
                    "SELECT c.chr_monecodigo FROM Establecimiento e JOIN Cuenta c ON c.chr_cuencodigo = e.chr_cuencodigo "
                    + "WHERE e.int_estid = ? AND e.vch_estestado = 'ACTIVO'")) {
                ps.setInt(1, idEstablecimiento);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) throw new IllegalArgumentException("El comercio no existe o no está activo.");
                    moneda = codigoMoneda(rs.getString(1));
                }
            }
            try (PreparedStatement ps = cn.prepareStatement(
                    "INSERT INTO SolicitudPagoQR (chr_soltoken, int_estid, dec_solimporte, vch_solmoneda, dtt_solcreacion, dtt_solexpiracion) "
                    + "VALUES (?, ?, ?, ?, NOW(), NOW() + INTERVAL " + MINUTOS_VIGENCIA_SOLICITUD + " MINUTE)")) {
                ps.setString(1, token);
                ps.setInt(2, idEstablecimiento);
                ps.setBigDecimal(3, importe);
                ps.setString(4, moneda);
                ps.executeUpdate();
            }
            return resolverSolicitudPago(cn, token);
        }
    }

    /** Datos de un cobro dinámico (comercio, importe, vigencia), o null si el token no existe. */
    public Map<String, Object> resolverSolicitudPago(String token) throws SQLException {
        try (Connection cn = ConexionDB.getInstancia().getConnection()) {
            return resolverSolicitudPago(cn, limpiarTokenQr(token));
        }
    }

    private Map<String, Object> resolverSolicitudPago(Connection cn, String token) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement(
                "SELECT s.chr_soltoken, s.int_estid, e.vch_estnombre, e.vch_estruc, s.dec_solimporte, s.vch_solmoneda, "
                + "s.dtt_solexpiracion, s.bit_solpagada, (s.dtt_solexpiracion > NOW()) AS vigente "
                + "FROM SolicitudPagoQR s JOIN Establecimiento e ON e.int_estid = s.int_estid WHERE s.chr_soltoken = ?")) {
            ps.setString(1, token);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                boolean pagada = rs.getBoolean("bit_solpagada");
                Map<String, Object> m = new HashMap<>();
                m.put("token", rs.getString("chr_soltoken"));
                m.put("contenido", "EUREKABANK|PAY|" + rs.getString("chr_soltoken"));
                m.put("idEstablecimiento", rs.getInt("int_estid"));
                m.put("establecimiento", rs.getString("vch_estnombre"));
                m.put("ruc", rs.getString("vch_estruc"));
                m.put("importe", rs.getBigDecimal("dec_solimporte"));
                m.put("moneda", rs.getString("vch_solmoneda"));
                m.put("expira", rs.getTimestamp("dtt_solexpiracion").toLocalDateTime().toString());
                m.put("pagada", pagada);
                m.put("vigente", !pagada && rs.getBoolean("vigente"));
                return m;
            }
        }
    }

    private PagoQrDto buscarPagoPorIdempotencia(Connection cn, String clave) throws SQLException {
        if (clave == null || clave.isBlank()) return null;
        try (PreparedStatement ps = cn.prepareStatement(
                "SELECT p.vch_pagoreferencia, p.chr_cuenorigen, e.vch_estnombre, "
                + "p.dec_pagoimporte, p.vch_pagomoneda, p.vch_pagoestado, p.dtt_pagofecha "
                + "FROM PagoQR p JOIN Establecimiento e ON e.int_estid = p.int_estid "
                + "WHERE p.vch_pagoidempotencia = ?")) {
            ps.setString(1, clave);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                return new PagoQrDto(
                        rs.getString("vch_pagoreferencia"),
                        rs.getString("chr_cuenorigen"),
                        rs.getString("vch_estnombre"),
                        rs.getBigDecimal("dec_pagoimporte"),
                        rs.getString("vch_pagomoneda"),
                        rs.getString("vch_pagoestado"),
                        rs.getTimestamp("dtt_pagofecha").toLocalDateTime().toString());
            }
        }
    }

    private static String limpiarTokenQr(String tokenQr) {
        if (tokenQr == null) return "";
        String t = tokenQr.trim();
        if (t.startsWith("EUREKABANK|PAY|")) {
            return t.substring("EUREKABANK|PAY|".length()).trim();
        }
        return t;
    }

    private static String codigoMoneda(String moneda) {
        return switch (moneda) { case "02" -> "USD"; case "03" -> "EUR"; default -> "PEN"; };
    }

    private record CuentaTransferencia(String codigoCliente, String moneda, BigDecimal saldo) { }
}
