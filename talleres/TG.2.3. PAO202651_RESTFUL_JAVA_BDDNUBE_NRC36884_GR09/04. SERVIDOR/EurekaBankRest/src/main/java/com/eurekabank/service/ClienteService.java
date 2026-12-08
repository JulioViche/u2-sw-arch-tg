package com.eurekabank.service;

import com.eurekabank.model.Cliente;
import com.eurekabank.repository.ClienteRepository;

/**
 * Servicio de consulta de informacion personal del cliente autenticado.
 */
public class ClienteService {

    private final ClienteRepository clienteRepository;

    public ClienteService() {
        this(new ClienteRepository());
    }

    public ClienteService(ClienteRepository clienteRepository) {
        this.clienteRepository = clienteRepository;
    }

    public Cliente obtenerPorId(Long idCliente) {
        if (idCliente == null) {
            throw new IllegalArgumentException("Identificador de cliente inválido");
        }
        return clienteRepository.buscarPorId(idCliente)
            .orElseThrow(() -> new IllegalArgumentException("Cliente no encontrado"));
    }
}
