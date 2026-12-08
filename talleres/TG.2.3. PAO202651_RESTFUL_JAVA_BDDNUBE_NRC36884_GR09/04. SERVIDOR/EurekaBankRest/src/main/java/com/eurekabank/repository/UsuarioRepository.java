package com.eurekabank.repository;

import com.eurekabank.model.Usuario;
import java.util.Optional;

/**
 * Repositorio JPA para consultar credenciales y usuarios del sistema.
 */
public class UsuarioRepository extends BaseRepository {

    public Optional<Usuario> buscarPorUsername(String username) {
        return executeRead(em -> em.createQuery(
            "SELECT u FROM Usuario u JOIN FETCH u.cliente WHERE u.username = :username",
            Usuario.class)
            .setParameter("username", username)
            .getResultStream()
            .findFirst());
    }

    public Optional<Usuario> buscarPorId(Long id) {
        return executeRead(em -> Optional.ofNullable(em.find(Usuario.class, id)));
    }
}
