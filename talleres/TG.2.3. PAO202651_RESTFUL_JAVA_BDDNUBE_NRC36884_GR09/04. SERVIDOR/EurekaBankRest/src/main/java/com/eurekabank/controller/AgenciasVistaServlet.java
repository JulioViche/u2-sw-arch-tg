package com.eurekabank.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;

/**
 * Controlador de vista para el localizador de agencias y calculo de rutas.
 */
@WebServlet("/agencias")
public class AgenciasVistaServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
        throws ServletException, IOException {
        ServletHelper.forward(request, response, "agencias.jsp");
    }
}
