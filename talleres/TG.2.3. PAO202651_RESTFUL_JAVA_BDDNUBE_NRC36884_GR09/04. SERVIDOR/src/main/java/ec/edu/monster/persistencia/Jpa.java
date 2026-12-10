package ec.edu.monster.persistencia;

import ec.edu.monster.db.ConexionDB;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.Persistence;
import java.util.function.Function;

/** Fábrica JPA (Hibernate) de la unidad "eurekabankPU", con la misma URL y credenciales que ConexionDB. */
final class Jpa {
    private static volatile EntityManagerFactory fabrica;

    private Jpa() { }

    private static EntityManagerFactory fabrica() {
        if (fabrica == null) {
            synchronized (Jpa.class) {
                if (fabrica == null) fabrica = Persistence.createEntityManagerFactory("eurekabankPU", ConexionDB.propiedadesJpa());
            }
        }
        return fabrica;
    }

    static <T> T leer(Function<EntityManager, T> consulta) {
        try (EntityManager em = fabrica().createEntityManager()) {
            return consulta.apply(em);
        }
    }

    static <T> T enTransaccion(Function<EntityManager, T> trabajo) {
        try (EntityManager em = fabrica().createEntityManager()) {
            EntityTransaction tx = em.getTransaction();
            tx.begin();
            try {
                T resultado = trabajo.apply(em);
                tx.commit();
                return resultado;
            } catch (RuntimeException e) {
                if (tx.isActive()) tx.rollback();
                throw e;
            }
        }
    }
}
