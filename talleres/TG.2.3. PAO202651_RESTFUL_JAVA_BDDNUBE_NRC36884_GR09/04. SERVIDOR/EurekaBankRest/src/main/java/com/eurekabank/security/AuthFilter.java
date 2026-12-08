package com.eurekabank.security;

import jakarta.servlet.*;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;

/**
 * Filtro de autenticacion y cabeceras de seguridad para rutas protegidas de EurekaBank.
 */
@WebFilter(urlPatterns = {
    "/dashboard",
    "/perfil",
    "/cuentas",
    "/movimientos",
    "/conversion",
    "/pago-qr",
    "/pago/*",
    "/pagos/*",
    "/qr/*",
    "/agencias"
})
public class AuthFilter implements Filter {

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
        throws IOException, ServletException {

        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;

        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("X-Frame-Options", "SAMEORIGIN");

        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("clienteId") == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }

        // Asegura que siempre exista un token CSRF en la sesion autenticada
        CsrfUtil.obtenerOGenerarToken(session);
        chain.doFilter(req, res);
    }
}
