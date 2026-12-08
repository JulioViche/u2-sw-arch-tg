package com.eurekabank.config;

import com.eurekabank.TestDbHelper;
import com.eurekabank.model.Agencia;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JpaUtilBootstrapTest {
    @Test
    void iniciaLaUnidadSinBuscarArchivosInexistentes() {
        Logger logger = Logger.getLogger("org.hibernate.orm.url");
        List<String> advertencias = new ArrayList<>();
        Handler handler = new Handler() {
            @Override
            public void publish(LogRecord record) {
                advertencias.add(record.getMessage());
            }

            @Override public void flush() {}
            @Override public void close() {}
        };
        logger.addHandler(handler);
        try {
            TestDbHelper.initH2Schema();
            try (var em = JpaUtil.getEntityManager()) {
                assertNotNull(em.getMetamodel().entity(Agencia.class));
            }
            assertTrue(advertencias.stream().noneMatch(mensaje -> mensaje.contains("HHH10000002")),
                "Hibernate intentó leer un archivo inexistente al iniciar JPA");
        } finally {
            JpaUtil.close();
            logger.removeHandler(handler);
        }
    }
}
