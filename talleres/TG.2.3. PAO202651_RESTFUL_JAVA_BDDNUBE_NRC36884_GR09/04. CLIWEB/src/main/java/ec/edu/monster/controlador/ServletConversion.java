package ec.edu.monster.controlador;

import ec.edu.monster.servicios.ClienteEurekaRest;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;

@WebServlet("/conversion")
public class ServletConversion extends HttpServlet {
    private final ClienteEurekaRest cliente = new ClienteEurekaRest();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        var sesion = request.getSession(false);
        if (sesion == null || sesion.getAttribute("usuario") == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }
        request.setAttribute("usuario", sesion.getAttribute("usuario"));
        request.setAttribute("csrfToken", sesion.getAttribute("csrfToken"));
        request.setAttribute("origen", "USD");
        request.setAttribute("destino", "EUR");
        request.setAttribute("monto", "100.00");
        request.getRequestDispatcher("/WEB-INF/vista/conversion.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        var sesion = request.getSession(false);
        if (sesion == null || sesion.getAttribute("usuario") == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }
        request.setCharacterEncoding("UTF-8");
        String origen = request.getParameter("origen");
        String destino = request.getParameter("destino");
        String montoTxt = request.getParameter("monto");
        request.setAttribute("usuario", sesion.getAttribute("usuario"));
        request.setAttribute("csrfToken", sesion.getAttribute("csrfToken"));
        request.setAttribute("origen", origen);
        request.setAttribute("destino", destino);
        request.setAttribute("monto", montoTxt);

        try {
            String token = (String) sesion.getAttribute("token");
            BigDecimal monto = new BigDecimal(montoTxt.trim().replace(',', '.'));
            request.setAttribute("resultadoConversion", cliente.convertirMoneda(token, origen, destino, monto));
        } catch (Exception e) {
            request.setAttribute("error", true);
            request.setAttribute("mensaje", e.getMessage() == null ? "No se pudo realizar la conversión." : e.getMessage());
        }
        request.getRequestDispatcher("/WEB-INF/vista/conversion.jsp").forward(request, response);
    }
}
