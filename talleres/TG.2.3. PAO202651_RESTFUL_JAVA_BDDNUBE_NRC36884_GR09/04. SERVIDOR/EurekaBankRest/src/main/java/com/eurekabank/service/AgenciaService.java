package com.eurekabank.service;

import com.eurekabank.dto.AgenciaDTO;
import com.eurekabank.model.Agencia;
import com.eurekabank.repository.AgenciaRepository;
import java.util.List;

/**
 * Servicio que aplica validaciones geograficas antes de exponer agencias al mapa.
 */
public class AgenciaService {

    private static final System.Logger LOG = System.getLogger(AgenciaService.class.getName());
    private final AgenciaRepository repository;

    public AgenciaService() {
        this(new AgenciaRepository());
    }

    public AgenciaService(AgenciaRepository repository) {
        this.repository = repository;
    }

    public List<AgenciaDTO> obtenerAgenciasDisponibles() {
        List<Agencia> agencias = repository.listarAgenciasActivas();
        return agencias.stream()
            .filter(this::tieneCoordenadasValidas)
            .map(AgenciaDTO::fromEntity)
            .toList();
    }

    private boolean tieneCoordenadasValidas(Agencia agencia) {
        boolean validas = agencia.getLatitud() != null && agencia.getLongitud() != null
            && Math.abs(agencia.getLatitud().doubleValue()) <= 90
            && Math.abs(agencia.getLongitud().doubleValue()) <= 180;
        if (!validas) {
            LOG.log(System.Logger.Level.WARNING, "Agencia {0} excluida por coordenadas inválidas", agencia.getIdAgencia());
        }
        return validas;
    }
}
