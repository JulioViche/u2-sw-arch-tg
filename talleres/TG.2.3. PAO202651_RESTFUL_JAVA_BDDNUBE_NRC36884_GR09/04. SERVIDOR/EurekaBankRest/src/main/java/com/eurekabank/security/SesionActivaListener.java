package com.eurekabank.security;

import jakarta.servlet.annotation.WebListener;
import jakarta.servlet.http.HttpSessionEvent;
import jakarta.servlet.http.HttpSessionListener;

@WebListener
public final class SesionActivaListener implements HttpSessionListener {
    @Override
    public void sessionDestroyed(HttpSessionEvent evento) {
        SesionUsuario.destruir(evento.getSession());
    }
}
