package ec.edu.monster.servicios;

import ec.edu.monster.db.RepositorioEurekaBank;
import ec.edu.monster.modelo.CuentaDto;
import ec.edu.monster.modelo.EstablecimientoDto;
import ec.edu.monster.modelo.Movimiento;
import ec.edu.monster.modelo.SolicitudTransferencia;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class PerfilYAdminQrTest {
    @Test void clienteNoPuedeEmitirNiListarCodigosQr() throws SQLException {
        EurekaBankService servicio = new EurekaBankService(new RepositorioPrueba("CLIENTE"));
        String token = servicio.iniciarSesion("cliente", "clave");
        assertThrows(EurekaBankService.SinPermisoException.class, () -> servicio.emitirCodigoQr(token, 1));
        assertThrows(EurekaBankService.SinPermisoException.class, () -> servicio.listarCodigosQr(token));
    }

    @Test void adminEmiteCodigoQr() throws SQLException {
        RepositorioPrueba repositorio = new RepositorioPrueba("ADMIN");
        EurekaBankService servicio = new EurekaBankService(repositorio);
        String token = servicio.iniciarSesion("admin", "clave");
        assertEquals("nuevo-token", servicio.emitirCodigoQr(token, 7).get("tokenQr"));
        assertEquals(7, repositorio.emitidoPara);
        assertThrows(IllegalArgumentException.class, () -> servicio.emitirCodigoQr(token, 0));
    }

    @Test void perfilIncluyeUsuarioRolYDatosDelCliente() throws SQLException {
        EurekaBankService servicio = new EurekaBankService(new RepositorioPrueba("ADMIN"));
        Map<String, Object> perfil = servicio.perfil(servicio.iniciarSesion("admin", "clave"));
        assertEquals("admin", perfil.get("usuario"));
        assertEquals("ADMIN", perfil.get("rol"));
        assertEquals("Ana Pérez", perfil.get("nombre"));
        assertThrows(SecurityException.class, () -> servicio.perfil("token-inexistente"));
    }

    @Test void registrarComercioExigeAdminYValidaRuc() throws SQLException {
        EurekaBankService cliente = new EurekaBankService(new RepositorioPrueba("CLIENTE"));
        String tokenCliente = cliente.iniciarSesion("cliente", "clave");
        assertThrows(EurekaBankService.SinPermisoException.class,
                () -> cliente.registrarEstablecimiento(tokenCliente, comercio("1799999999001")));
        assertThrows(SecurityException.class, () -> cliente.registrarEstablecimiento(null, comercio("1799999999001")));

        RepositorioPrueba repo = new RepositorioPrueba("ADMIN");
        EurekaBankService admin = new EurekaBankService(repo);
        String token = admin.iniciarSesion("admin", "clave");
        assertThrows(IllegalArgumentException.class, () -> admin.registrarEstablecimiento(token, comercio("12345")));
        assertThrows(IllegalArgumentException.class, () -> admin.registrarEstablecimiento(token, comercio("17999999990AB")));
        assertEquals("tok-nuevo", admin.registrarEstablecimiento(token, comercio(" 1799999999001 ")).get("tokenQr"));
        assertEquals("1799999999001", repo.registrado.getRuc());
    }

    @Test void leerQrDecodificaLaImagenGeneradaYBuscaElComercio() throws SQLException {
        EurekaBankService servicio = new EurekaBankService(new RepositorioPrueba("CLIENTE"));
        String token = servicio.iniciarSesion("cliente", "clave");
        String png = new QrGenerator().generarPngBase64("a3f15d8e-9a21-4e72-8d51-3c7f6b2a91d0");
        Map<String, Object> leido = servicio.leerQr(token, "data:image/png;base64," + png);
        assertEquals("a3f15d8e-9a21-4e72-8d51-3c7f6b2a91d0", leido.get("tokenQr"));
        assertNotNull(leido.get("establecimiento"));
        String otro = new QrGenerator().generarPngBase64("desconocido");
        assertThrows(EurekaBankService.NoEncontradoException.class, () -> servicio.leerQr(token, otro));
        assertThrows(IllegalArgumentException.class, () -> servicio.leerQr(token, "bm8gZXMgdW5hIGltYWdlbg=="));
    }

    @Test void comprobanteSoloDelClienteYConReferenciaExistente() throws SQLException {
        EurekaBankService servicio = new EurekaBankService(new RepositorioPrueba("CLIENTE"));
        String token = servicio.iniciarSesion("cliente", "clave");
        assertEquals("1799999999001", servicio.comprobante(token, "QR-1").get("ruc"));
        assertThrows(EurekaBankService.NoEncontradoException.class, () -> servicio.comprobante(token, "QR-OTRO"));
        assertThrows(SecurityException.class, () -> servicio.comprobante(null, "QR-1"));
    }

    private static EstablecimientoDto comercio(String ruc) {
        return new EstablecimientoDto(0, "Tienda", ruc, "Av. 1", null, "a@b.ec", "00100001", null, null);
    }

    private static final class RepositorioPrueba implements RepositorioEurekaBank {
        private final String rol;
        private Integer emitidoPara;
        private RepositorioPrueba(String rol) { this.rol = rol; }
        public boolean autenticar(String usuario, char[] contrasena) { return true; }
        public String obtenerCodigoCliente(String usuario) { return "00005"; }
        public String obtenerRol(String usuario) { return rol; }
        public Map<String, Object> obtenerPerfil(String codigoCliente) { return Map.of("nombre", "Ana Pérez"); }
        private EstablecimientoDto registrado;
        public Map<String, Object> registrarEstablecimiento(EstablecimientoDto d) { registrado = d; return Map.of("tokenQr", "tok-nuevo"); }
        public EstablecimientoDto buscarEstablecimientoPorToken(String t) {
            return t.equals("a3f15d8e-9a21-4e72-8d51-3c7f6b2a91d0") ? comercio("1799999999001") : null;
        }
        public Map<String, Object> obtenerComprobante(String cliente, String ref) {
            return "00005".equals(cliente) && "QR-1".equals(ref) ? Map.of("ruc", "1799999999001") : null;
        }
        public Map<String, Object> emitirCodigoQr(int idEstablecimiento) { emitidoPara = idEstablecimiento; return Map.of("tokenQr", "nuevo-token"); }
        public List<CuentaDto> traerCuentas(String codigoCliente) { return List.of(); }
        public List<Movimiento> traerMovimientos(String cuenta, String codigoCliente) { throw new UnsupportedOperationException(); }
        public boolean registrarDeposito(String cuenta, BigDecimal importe, String codigoCliente) { throw new UnsupportedOperationException(); }
        public boolean registrarRetiro(String cuenta, BigDecimal importe, String codigoCliente) { throw new UnsupportedOperationException(); }
        public boolean transferir(String usuario, String codigoCliente, SolicitudTransferencia solicitud) { throw new UnsupportedOperationException(); }
    }
}
