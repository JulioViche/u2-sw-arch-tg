package com.eurekabank;

import com.eurekabank.config.JpaUtil;
import com.eurekabank.model.Cuenta;
import com.eurekabank.model.Movimiento;
import com.eurekabank.repository.CuentaRepository;
import com.eurekabank.repository.MovimientoRepository;
import com.eurekabank.service.CuentaService;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.*;

import static org.junit.jupiter.api.Assertions.*;

class CuentaServiceTest {

    private TestDbHelper.SeedIds seed;
    private CuentaService cuentaService;
    private CuentaRepository cuentaRepository;
    private MovimientoRepository movimientoRepository;

    @BeforeEach
    void setUp() {
        TestDbHelper.initH2Schema();
        seed = TestDbHelper.seedBaseline();
        cuentaService = new CuentaService();
        cuentaRepository = new CuentaRepository();
        movimientoRepository = new MovimientoRepository();
    }

    @AfterEach
    void tearDown() {
        JpaUtil.close();
    }

    @Test
    void limitaASeisYPermiteRegistrarOtraTrasCerrarUnaCuentaVacia() {
        for (int i = 0; i < 4; i++) {
            cuentaService.registrar(seed.idCliente(), "AHORROS");
        }
        assertThrows(IllegalArgumentException.class, () -> cuentaService.registrar(seed.idCliente(), "CORRIENTE"));
        assertThrows(IllegalArgumentException.class, () -> cuentaService.cerrar(seed.idCliente(), seed.idCuentaActiva()));
        Long nueva = cuentaService.listarPorCliente(seed.idCliente()).getLast().getIdCuenta();
        assertThrows(SecurityException.class, () -> cuentaService.cerrar(seed.idTitularComercio(), nueva));
        cuentaService.cerrar(seed.idCliente(), nueva);
        assertEquals("CERRADA", cuentaRepository.buscarPorId(nueva).orElseThrow().getEstado());
        cuentaService.registrar(seed.idCliente(), "CORRIENTE");
        assertEquals(6, cuentaService.listarPorCliente(seed.idCliente()).size());
    }

    @Test
    void registraCuentaPersonalInactivaSinSaldoNiMovimientos() {
        assertThrows(IllegalArgumentException.class,
            () -> cuentaService.registrar(seed.idCliente(), "COMERCIAL"));
        cuentaService.registrar(seed.idCliente(), "AHORROS");

        List<Cuenta> cuentas = cuentaService.listarPorCliente(seed.idCliente());
        assertEquals(3, cuentas.size());
        Cuenta nueva = cuentas.getLast();
        assertTrue(nueva.getNumeroCuenta().matches("22[0-9]{9}"));
        assertEquals("AHORROS", nueva.getTipo());
        assertEquals("USD", nueva.getMoneda());
        assertEquals(new BigDecimal("0.00"), nueva.getSaldo());
        assertEquals("INACTIVA", nueva.getEstado());
        assertTrue(movimientoRepository.listarPorCuenta(nueva.getIdCuenta()).isEmpty());
    }

    @Test
    void soloElTitularPuedeActivarYElSaldoSeConserva() {
        Long idCuenta = seed.idCuentaInactiva();
        assertThrows(SecurityException.class,
            () -> cuentaService.activar(seed.idTitularComercio(), idCuenta));
        assertEquals("INACTIVA", cuentaRepository.buscarPorId(idCuenta).orElseThrow().getEstado());

        cuentaService.activar(seed.idCliente(), idCuenta);
        cuentaService.activar(seed.idCliente(), idCuenta);

        Cuenta cuenta = cuentaRepository.buscarPorId(idCuenta).orElseThrow();
        assertEquals("ACTIVA", cuenta.getEstado());
        assertEquals(new BigDecimal("400.00"), cuenta.getSaldo());
        assertTrue(movimientoRepository.listarPorCuenta(idCuenta).isEmpty());
    }

    @Test
    void transferenciaActualizaAmbasCuentasYRechazaSaldoInsuficiente() {
        cuentaService.transferir(seed.idCuentaActiva(), seed.idCliente(), "99000012345", new BigDecimal("25.00"));
        assertEquals(new BigDecimal("2475.00"), cuentaRepository.buscarPorId(seed.idCuentaActiva()).orElseThrow().getSaldo());
        assertEquals(new BigDecimal("1025.00"), cuentaRepository.buscarPorId(seed.idCuentaComercio()).orElseThrow().getSaldo());
        assertEquals("TRANSFERENCIA_SALIDA", movimientoRepository.listarPorCuenta(seed.idCuentaActiva()).get(0).getTipo());
        assertEquals("TRANSFERENCIA_ENTRADA", movimientoRepository.listarPorCuenta(seed.idCuentaComercio()).get(0).getTipo());
        assertThrows(IllegalArgumentException.class, () -> cuentaService.transferir(seed.idCuentaActiva(), seed.idCliente(), "99000012345", new BigDecimal("5000.00")));
        assertEquals(new BigDecimal("1025.00"), cuentaRepository.buscarPorId(seed.idCuentaComercio()).orElseThrow().getSaldo());
    }

    @Test
    void depositarYRetirarActualizanSaldoYRegistranMovimientos() {
        cuentaService.depositar(seed.idCuentaActiva(), seed.idCliente(), new BigDecimal("500.00"), "Depósito prueba");
        cuentaService.retirar(seed.idCuentaActiva(), seed.idCliente(), new BigDecimal("300.00"), "Retiro prueba");

        Cuenta cuenta = cuentaRepository.buscarPorId(seed.idCuentaActiva()).orElseThrow();
        assertEquals(new BigDecimal("2700.00"), cuenta.getSaldo());

        List<Movimiento> movimientos = movimientoRepository.listarPorCuenta(seed.idCuentaActiva());
        assertEquals(2, movimientos.size());
        assertEquals("RETIRO", movimientos.get(0).getTipo());
        assertEquals("DEPOSITO", movimientos.get(1).getTipo());
    }

    @Test
    void rechazaRetiroMayorAlSaldo() {
        assertThrows(
            IllegalArgumentException.class,
            () -> cuentaService.retirar(seed.idCuentaActiva(), seed.idCliente(), new BigDecimal("5000.00"), null)
        );
    }

    @Test
    void rechazaValoresNegativosOCero() {
        assertThrows(
            IllegalArgumentException.class,
            () -> cuentaService.depositar(seed.idCuentaActiva(), new BigDecimal("-100.00"))
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> cuentaService.retirar(seed.idCuentaActiva(), BigDecimal.ZERO)
        );
    }

    @Test
    void rechazaCuentaInexistenteInactivaYAjena() {
        assertThrows(
            IllegalArgumentException.class,
            () -> cuentaService.depositar(99999L, new BigDecimal("10.00"))
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> cuentaService.depositar(seed.idCuentaInactiva(), new BigDecimal("10.00"))
        );
        assertThrows(
            SecurityException.class,
            () -> cuentaService.depositar(seed.idCuentaComercio(), seed.idCliente(), new BigDecimal("10.00"), null)
        );
    }
}
