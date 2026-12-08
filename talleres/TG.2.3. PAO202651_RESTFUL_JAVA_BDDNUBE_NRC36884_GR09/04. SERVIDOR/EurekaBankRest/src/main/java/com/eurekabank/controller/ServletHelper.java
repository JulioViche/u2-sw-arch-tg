package com.eurekabank.controller;

import com.eurekabank.security.CsrfUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;

/**
 * Metodos auxiliares compartidos para los controladores Servlet MVC.
 */
final class ServletHelper {

    private ServletHelper() {
    }

    static Long getClienteId(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return null;
        }
        Object attr = session.getAttribute("clienteId");
        return (attr instanceof Long id) ? id : null;
    }

    static boolean verificarCsrf(HttpServletRequest request, HttpServletResponse response) throws IOException {
        if (!CsrfUtil.esTokenValido(request)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Token CSRF inválido o ausente");
            return false;
        }
        return true;
    }

    static void forward(HttpServletRequest request, HttpServletResponse response, String viewName)
        throws ServletException, IOException {
        request.getRequestDispatcher("/WEB-INF/views/" + viewName).forward(request, response);
    }
}
