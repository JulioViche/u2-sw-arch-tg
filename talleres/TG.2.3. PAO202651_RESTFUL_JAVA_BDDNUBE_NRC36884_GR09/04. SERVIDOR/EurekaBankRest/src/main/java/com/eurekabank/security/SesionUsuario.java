package com.eurekabank.security;

import com.eurekabank.model.Usuario;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public final class SesionUsuario {
    private static final ConcurrentMap<Long, HttpSession> SESIONES_ACTIVAS = new ConcurrentHashMap<>();
    private static final ConcurrentMap<String, Long> USUARIOS_POR_SESION = new ConcurrentHashMap<>();
    private static final Object BLOQUEO_INICIO = new Object();

    private SesionUsuario() {}

    public static HttpSession iniciar(HttpServletRequest request, Usuario usuario) {
        synchronized (BLOQUEO_INICIO) {
            Long usuarioId = usuario.getIdUsuario();
            HttpSession actual = request.getSession(false);
            HttpSession anterior = SESIONES_ACTIVAS.get(usuarioId);
            if (anterior != null && anterior != actual) {
                invalidar(anterior);
            }
            if (actual != null) {
                invalidar(actual);
            }

            HttpSession sesion = request.getSession(true);
            sesion.setMaxInactiveInterval(30 * 60);
            sesion.setAttribute("usuarioId", usuarioId);
            sesion.setAttribute("clienteId", usuario.getCliente().getIdCliente());
            sesion.setAttribute("clienteNombre", usuario.getCliente().getNombreCompleto());
            sesion.setAttribute("username", usuario.getUsername());
            sesion.setAttribute("rol", usuario.getRol());
            CsrfUtil.obtenerOGenerarToken(sesion);
            SESIONES_ACTIVAS.put(usuarioId, sesion);
            USUARIOS_POR_SESION.put(sesion.getId(), usuarioId);
            return sesion;
        }
    }

    public static void destruir(HttpSession sesion) {
        String sesionId = sesion.getId();
        Long usuarioId = USUARIOS_POR_SESION.remove(sesionId);
        if (usuarioId != null) {
            SESIONES_ACTIVAS.computeIfPresent(usuarioId, (id, activa) ->
                activa.getId().equals(sesionId) ? null : activa);
        }
    }

    private static void invalidar(HttpSession sesion) {
        try {
            sesion.invalidate();
        } catch (IllegalStateException ignorada) {
            destruir(sesion);
        }
    }
}
