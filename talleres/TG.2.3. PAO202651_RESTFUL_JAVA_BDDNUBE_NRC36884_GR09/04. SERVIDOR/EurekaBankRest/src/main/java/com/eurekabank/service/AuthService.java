package com.eurekabank.service;

import com.eurekabank.model.Usuario;
import com.eurekabank.repository.UsuarioRepository;
import java.util.Optional;
import org.mindrot.jbcrypt.BCrypt;

/**
 * Servicio de autenticacion de usuarios contra hashes BCrypt almacenados en MySQL.
 */
public class AuthService {

    private final UsuarioRepository usuarioRepository;

    public AuthService() {
        this(new UsuarioRepository());
    }

    public AuthService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    public Optional<Usuario> autenticar(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isEmpty()) {
            return Optional.empty();
        }
        Optional<Usuario> encontrado = usuarioRepository.buscarPorUsername(username.trim());
        if (encontrado.isEmpty()) {
            return Optional.empty();
        }
        Usuario usuario = encontrado.get();
        if (!usuario.isActivo()) {
            return Optional.empty();
        }
        if (!BCrypt.checkpw(password, usuario.getPasswordHash())) {
            return Optional.empty();
        }
        return Optional.of(usuario);
    }
}
