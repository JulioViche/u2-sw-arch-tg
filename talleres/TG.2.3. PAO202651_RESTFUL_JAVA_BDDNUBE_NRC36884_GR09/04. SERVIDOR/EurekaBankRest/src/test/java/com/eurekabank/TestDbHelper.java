package com.eurekabank;

import com.eurekabank.config.JpaUtil;
import com.eurekabank.model.*;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import org.mindrot.jbcrypt.BCrypt;

/**
 * Utilidad de pruebas que inicializa JpaUtil contra H2 en modo MySQL.
 */
public final class TestDbHelper {

    private TestDbHelper() {
    }

    public static void initH2Schema() {
        Map<String, Object> props = new HashMap<>();
        props.put("jakarta.persistence.jdbc.driver", "org.h2.Driver");
        props.put(
            "jakarta.persistence.jdbc.url",
            "jdbc:h2:mem:eurekabank_test;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1"
        );
        props.put("jakarta.persistence.jdbc.user", "sa");
        props.put("jakarta.persistence.jdbc.password", "");
        props.put("hibernate.dialect", "org.hibernate.dialect.H2Dialect");
        props.put("hibernate.hbm2ddl.auto", "create-drop");
        props.put("hibernate.show_sql", "false");
        JpaUtil.initWithProperties(props);
    }

    public static SeedIds seedBaseline() {
        EntityManager em = JpaUtil.getEntityManager();
        try {
            em.getTransaction().begin();

            Cliente cliente = new Cliente();
            cliente.setIdentificacion("1712345678");
            cliente.setNombre("Juan");
            cliente.setApellido("Pérez");
            cliente.setCorreo("juan@gmail.com");
            cliente.setTelefono("0991234567");
            em.persist(cliente);

            Usuario usuario = new Usuario();
            usuario.setCliente(cliente);
            usuario.setUsername("jperez");
            usuario.setPasswordHash(BCrypt.hashpw("Eureka123!", BCrypt.gensalt(4)));
            usuario.setRol("CLIENTE");
            usuario.setActivo(true);
            em.persist(usuario);

            Cuenta cuentaActiva = new Cuenta();
            cuentaActiva.setCliente(cliente);
            cuentaActiva.setNumeroCuenta("22000012345");
            cuentaActiva.setTipo("AHORROS");
            cuentaActiva.setSaldo(new BigDecimal("2500.00"));
            cuentaActiva.setMoneda("USD");
            cuentaActiva.setEstado("ACTIVA");
            em.persist(cuentaActiva);

            Cuenta cuentaInactiva = new Cuenta();
            cuentaInactiva.setCliente(cliente);
            cuentaInactiva.setNumeroCuenta("22000099999");
            cuentaInactiva.setTipo("CORRIENTE");
            cuentaInactiva.setSaldo(new BigDecimal("400.00"));
            cuentaInactiva.setMoneda("USD");
            cuentaInactiva.setEstado("INACTIVA");
            em.persist(cuentaInactiva);

            Cliente titularComercio = new Cliente();
            titularComercio.setIdentificacion("1799999999001");
            titularComercio.setNombre("Supermercado");
            titularComercio.setApellido("Los Andes");
            titularComercio.setCorreo("pagos@losandes.example");
            em.persist(titularComercio);

            Cuenta cuentaComercio = new Cuenta();
            cuentaComercio.setCliente(titularComercio);
            cuentaComercio.setNumeroCuenta("99000012345");
            cuentaComercio.setTipo("COMERCIAL");
            cuentaComercio.setSaldo(new BigDecimal("1000.00"));
            cuentaComercio.setMoneda("USD");
            cuentaComercio.setEstado("ACTIVA");
            em.persist(cuentaComercio);

            Establecimiento comercio = new Establecimiento();
            comercio.setNombre("Supermercado Los Andes");
            comercio.setRuc("1799999999001");
            comercio.setDireccion("Av. Principal y Calle Central");
            comercio.setCuentaReceptora(cuentaComercio);
            comercio.setEstado("ACTIVO");
            em.persist(comercio);

            CodigoQR qr = new CodigoQR();
            qr.setEstablecimiento(comercio);
            qr.setToken("a3f15d8e-9a21-4e72-8d51-3c7f6b2a91d0");
            qr.setEstado("ACTIVO");
            em.persist(qr);

            em.getTransaction().commit();
            return new SeedIds(
                cliente.getIdCliente(),
                titularComercio.getIdCliente(),
                cuentaActiva.getIdCuenta(),
                cuentaInactiva.getIdCuenta(),
                cuentaComercio.getIdCuenta(),
                comercio.getIdEstablecimiento(),
                qr.getToken()
            );
        } finally {
            em.close();
        }
    }

    public record SeedIds(
        Long idCliente,
        Long idTitularComercio,
        Long idCuentaActiva,
        Long idCuentaInactiva,
        Long idCuentaComercio,
        Long idEstablecimiento,
        String tokenActivo
    ) {
    }
}
