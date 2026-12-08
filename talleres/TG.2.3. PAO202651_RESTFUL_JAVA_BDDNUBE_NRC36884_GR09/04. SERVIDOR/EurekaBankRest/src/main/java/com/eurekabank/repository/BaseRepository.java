package com.eurekabank.repository;

import com.eurekabank.config.JpaUtil;
import jakarta.persistence.EntityManager;
import java.util.function.Function;

/**
 * Clase base para centralizar la apertura y cierre seguro del EntityManager en consultas JPA.
 */
public abstract class BaseRepository {

    protected <T> T executeRead(Function<EntityManager, T> work) {
        EntityManager em = JpaUtil.getEntityManager();
        try {
            return work.apply(em);
        } finally {
            em.close();
        }
    }
}
