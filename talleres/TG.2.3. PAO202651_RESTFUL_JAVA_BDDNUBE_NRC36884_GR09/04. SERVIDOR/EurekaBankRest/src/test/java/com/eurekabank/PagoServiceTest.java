package com.eurekabank;

import com.eurekabank.config.JpaUtil;
import com.eurekabank.model.CodigoQR;
import com.eurekabank.model.Cuenta;
import com.eurekabank.model.Movimiento;
import com.eurekabank.model.Pago;
import com.eurekabank.repository.CuentaRepository;
import com.eurekabank.repository.MovimientoRepository;
import com.eurekabank.repository.PagoRepository;
import com.eurekabank.service.PagoService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.*;

import static org.junit.jupiter.api.Assertions.*;

class PagoServiceTest {

    private TestDbHelper.SeedIds seed;
    private PagoService pagoService;
    private CuentaRepository cuentaRepository;
    private MovimientoRepository movimientoRepository;
    private PagoRepository pagoRepository;

    @BeforeEach
    void setUp() {
        TestDbHelper.initH2Schema();
        seed = TestDbHelper.seedBaseline();
        pagoService = new PagoService();
        cuentaRepository = new CuentaRepository();
        movimientoRepository = new MovimientoRepository();
        pagoRepository = new PagoRepository();
    }

    @AfterEach
    void tearDown() {
        JpaUtil.close();
    }

    @Test
    void procesaPagoQRDeFormaAtomicaEImpideDuplicados() {
        // Ajustar saldo inicial del cliente a 500.00 como en la Tabla 27 del taller
        EntityManager em = JpaUtil.getEntityManager();
        em.getTransaction().begin();
        Cuenta cuentaCliente = em.find(Cuenta.class, seed.idCuentaActiva());
        cuentaCliente.setSaldo(new BigDecimal("500.00"));
        em.getTransaction().commit();
        em.close();

        String claveIdempotencia = UUID.randomUUID().toString();
        String referencia = pagoService.procesarPago(
            seed.idCliente(),
            seed.idCuentaActiva(),
            seed.tokenActivo(),
            new BigDecimal("45.50"),
            claveIdempotencia
        );

        assertNotNull(referencia);
        assertTrue(referencia.startsWith("EB-"));

        Cuenta origen = cuentaRepository.buscarPorId(seed.idCuentaActiva()).orElseThrow();
        Cuenta destino = cuentaRepository.buscarPorId(seed.idCuentaComercio()).orElseThrow();
        assertEquals(new BigDecimal("454.50"), origen.getSaldo());
        assertEquals(new BigDecimal("1045.50"), destino.getSaldo());

        List<Movimiento> movOrigen = movimientoRepository.listarPorCuenta(seed.idCuentaActiva());
        List<Movimiento> movDestino = movimientoRepository.listarPorCuenta(seed.idCuentaComercio());
        assertEquals(1, movOrigen.size());
        assertEquals("PAGO_QR_SALIDA", movOrigen.get(0).getTipo());
        assertEquals(1, movDestino.size());
        assertEquals("PAGO_QR_ENTRADA", movDestino.get(0).getTipo());

        // Repetir solicitud con misma clave de idempotencia debe rechazarse sin duplicar pago
        assertThrows(
            IllegalStateException.class,
            () -> pagoService.procesarPago(
                seed.idCliente(),
                seed.idCuentaActiva(),
                seed.tokenActivo(),
                new BigDecimal("45.50"),
                claveIdempotencia
            )
        );
        assertEquals(new BigDecimal("454.50"), cuentaRepository.buscarPorId(seed.idCuentaActiva()).orElseThrow().getSaldo());
    }

    @Test
    void anulaPagoConfirmadoYRevierteSaldosRF21() {
        String clave = UUID.randomUUID().toString();
        String referencia = pagoService.procesarPago(
            seed.idCliente(),
            seed.idCuentaActiva(),
            seed.tokenActivo(),
            new BigDecimal("100.00"),
            clave
        );

        pagoService.anularPago(referencia, seed.idCliente());

        Cuenta origen = cuentaRepository.buscarPorId(seed.idCuentaActiva()).orElseThrow();
        Cuenta destino = cuentaRepository.buscarPorId(seed.idCuentaComercio()).orElseThrow();
        assertEquals(new BigDecimal("2500.00"), origen.getSaldo());
        assertEquals(new BigDecimal("1000.00"), destino.getSaldo());

        Pago pago = pagoRepository.buscarPorReferenciaYCliente(referencia, seed.idCliente()).orElseThrow();
        assertEquals("ANULADO", pago.getEstado());

        assertThrows(
            IllegalStateException.class,
            () -> pagoService.anularPago(referencia, seed.idCliente())
        );
    }

    @Test
    void dosAnulacionesConcurrentesSoloRegistranUnReverso() throws Exception {
        String referencia = pagoService.procesarPago(seed.idCliente(), seed.idCuentaActiva(),
            seed.tokenActivo(), new BigDecimal("100.00"), UUID.randomUUID().toString());
        try (var executor = Executors.newFixedThreadPool(2);
             EntityManager bloqueo = JpaUtil.getEntityManager()) {
            bloqueo.getTransaction().begin();
            bloqueo.find(Cuenta.class, seed.idCuentaActiva(), LockModeType.PESSIMISTIC_WRITE);
            var iniciadas = new CountDownLatch(2);
            Callable<Boolean> anular = () -> {
                iniciadas.countDown();
                try {
                    pagoService.anularPago(referencia, seed.idCliente());
                    return true;
                } catch (IllegalStateException e) {
                    return false;
                }
            };
            var primera = executor.submit(anular);
            var segunda = executor.submit(anular);
            try {
                assertTrue(iniciadas.await(2, TimeUnit.SECONDS));
                Thread.sleep(500);
            } finally {
                bloqueo.getTransaction().rollback();
            }
            assertNotEquals(primera.get(5, TimeUnit.SECONDS), segunda.get(5, TimeUnit.SECONDS));
        }
        assertEquals(1L, movimientoRepository.listarPorCuenta(seed.idCuentaActiva()).stream()
            .filter(m -> "REVERSO_QR_ENTRADA".equals(m.getTipo())).count());
        assertEquals(new BigDecimal("2500.00"), cuentaRepository.buscarPorId(seed.idCuentaActiva()).orElseThrow().getSaldo());
    }

    @Test
    void rechazaQrExpiradoOCuentaAjenaOSaldoInsuficiente() {
        EntityManager em = JpaUtil.getEntityManager();
        em.getTransaction().begin();
        CodigoQR qrExpirado = new CodigoQR();
        qrExpirado.setEstablecimiento(em.find(com.eurekabank.model.Establecimiento.class, seed.idEstablecimiento()));
        qrExpirado.setToken(UUID.randomUUID().toString());
        qrExpirado.setEstado("ACTIVO");
        qrExpirado.setFechaExpiracion(LocalDateTime.now().minusMinutes(5));
        em.persist(qrExpirado);

        com.eurekabank.model.Cliente otroCliente = new com.eurekabank.model.Cliente();
        otroCliente.setIdentificacion("1798765432");
        otroCliente.setNombre("Maria");
        otroCliente.setApellido("Lopez");
        otroCliente.setCorreo("maria@example.com");
        em.persist(otroCliente);

        Cuenta cuentaAjena = new Cuenta();
        cuentaAjena.setCliente(otroCliente);
        cuentaAjena.setNumeroCuenta("22000055555");
        cuentaAjena.setTipo("AHORROS");
        cuentaAjena.setSaldo(new BigDecimal("500.00"));
        cuentaAjena.setMoneda("USD");
        cuentaAjena.setEstado("ACTIVA");
        em.persist(cuentaAjena);

        em.getTransaction().commit();
        em.close();

        assertThrows(
            IllegalArgumentException.class,
            () -> pagoService.procesarPago(
                seed.idCliente(),
                seed.idCuentaActiva(),
                qrExpirado.getToken(),
                new BigDecimal("10.00"),
                UUID.randomUUID().toString()
            )
        );
        assertThrows(
            SecurityException.class,
            () -> pagoService.procesarPago(
                seed.idCliente(),
                cuentaAjena.getIdCuenta(),
                seed.tokenActivo(),
                new BigDecimal("10.00"),
                UUID.randomUUID().toString()
            )
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> pagoService.procesarPago(
                seed.idCliente(),
                seed.idCuentaActiva(),
                seed.tokenActivo(),
                new BigDecimal("99999.00"),
                UUID.randomUUID().toString()
            )
        );
    }
}
