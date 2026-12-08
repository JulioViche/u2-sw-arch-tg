package com.eurekabank;

import com.eurekabank.config.JpaUtil;
import com.eurekabank.integration.QRGenerator;
import com.eurekabank.service.AuthService;
import com.eurekabank.service.QRService;
import org.junit.jupiter.api.*;

import static org.junit.jupiter.api.Assertions.*;

class AuthAndQRIntegrationTest {

    private TestDbHelper.SeedIds seed;

    @BeforeEach
    void setUp() {
        TestDbHelper.initH2Schema();
        seed = TestDbHelper.seedBaseline();
    }

    @AfterEach
    void tearDown() {
        JpaUtil.close();
    }

    @Test
    void autenticaCredencialesConBCrypt() {
        AuthService authService = new AuthService();
        assertTrue(authService.autenticar("jperez", "Eureka123!").isPresent());
        assertTrue(authService.autenticar("jperez", "Incorrecta").isEmpty());
        assertTrue(authService.autenticar("noexiste", "Eureka123!").isEmpty());
    }

    @Test
    void generaTokenYImagenPngQRValida() {
        QRService qrService = new QRService();
        Long idNuevo = qrService.generarCodigo(seed.idEstablecimiento());
        assertNotNull(idNuevo);

        assertNotNull(qrService.validarCodigoParaPago(seed.tokenActivo()));
        assertThrows(IllegalArgumentException.class, () -> qrService.validarCodigoParaPago("no-es-uuid"));

        byte[] png = new QRGenerator().generarQR("EUREKABANK|PAY|" + seed.tokenActivo());
        assertTrue(png.length > 100);
        // Firma PNG: 0x89 'P' 'N' 'G'
        assertEquals((byte) 0x89, png[0]);
        assertEquals((byte) 'P', png[1]);
        assertEquals((byte) 'N', png[2]);
        assertEquals((byte) 'G', png[3]);
    }
}
