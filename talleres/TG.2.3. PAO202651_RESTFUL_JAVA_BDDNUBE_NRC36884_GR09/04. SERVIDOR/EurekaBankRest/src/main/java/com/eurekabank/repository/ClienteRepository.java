package com.eurekabank.repository;

import com.eurekabank.model.Cliente;
import java.util.Optional;

/**
 * Repositorio JPA para consultar datos de clientes bancarios.
 */
public class ClienteRepository extends BaseRepository {

    public Optional<Cliente> buscarPorId(Long idCliente) {
        return executeRead(em -> Optional.ofNullable(em.find(Cliente.class, idCliente)));
    }
}
