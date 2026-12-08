package com.eurekabank;

import com.eurekabank.config.JpaUtil;
import com.eurekabank.dto.AgenciaDTO;
import com.eurekabank.model.Agencia;
import com.eurekabank.service.AgenciaService;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.*;

import static org.junit.jupiter.api.Assertions.*;

class AgenciaServiceTest {

    private AgenciaService agenciaService;

    @BeforeEach
    void setUp() {
        TestDbHelper.initH2Schema();
        agenciaService = new AgenciaService();

        EntityManager em = JpaUtil.getEntityManager();
        em.getTransaction().begin();

        em.persist(crearAgencia("AGE001", "Agencia Centro", "-0.2201640", "-78.5123270", "ACTIVA"));
        em.persist(crearAgencia("AGE002", "Agencia Inactiva", "-0.1518200", "-78.4841200", "INACTIVA"));
        em.persist(crearAgencia("AGE003", "Agencia Coordenada Invalida", "120.0000000", "-78.4841200", "ACTIVA"));

        em.getTransaction().commit();
        em.close();
    }

    @AfterEach
    void tearDown() {
        JpaUtil.close();
    }

    @Test
    void filtraAgenciasInactivasYCoordenadasFueraDeRango() {
        List<AgenciaDTO> disponibles = agenciaService.obtenerAgenciasDisponibles();
        assertEquals(1, disponibles.size());
        assertEquals("AGE001", disponibles.get(0).codigo());
    }

    private Agencia crearAgencia(String codigo, String nombre, String lat, String lng, String estado) {
        Agencia a = new Agencia();
        a.setCodigo(codigo);
        a.setNombre(nombre);
        a.setDireccion("Dir " + codigo);
        a.setCiudad("Quito");
        a.setProvincia("Pichincha");
        a.setLatitud(new BigDecimal(lat));
        a.setLongitud(new BigDecimal(lng));
        a.setEstado(estado);
        return a;
    }
}
