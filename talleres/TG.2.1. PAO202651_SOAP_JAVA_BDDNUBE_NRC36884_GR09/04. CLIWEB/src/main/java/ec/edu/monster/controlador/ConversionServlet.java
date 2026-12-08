package ec.edu.monster.controlador;

import ec.edu.monster.service.EurekaService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;

@WebServlet("/conversion")
public final class ConversionServlet extends ControladorProtegido {
    private final EurekaService servicio = new EurekaService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!exigirSesion(request, response)) return;
        request.setAttribute("csrf", tokenCsrf(request));
        request.setAttribute("origen", "USD");
        request.setAttribute("destino", "EUR");
        request.setAttribute("monto", "100.00");
        request.getRequestDispatcher("/WEB-INF/jsp/conversion.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!exigirSesion(request, response)) return;
        if (!validarCsrf(request, response)) return;

        String origen = request.getParameter("origen");
        String destino = request.getParameter("destino");
        String montoTexto = request.getParameter("monto");
        request.setAttribute("origen", origen);
        request.setAttribute("destino", destino);
        request.setAttribute("monto", montoTexto);
        request.setAttribute("csrf", tokenCsrf(request));

        try {
            String token = (String) request.getSession(false).getAttribute("token");
            BigDecimal monto = new BigDecimal(montoTexto.trim().replace(',', '.'));
            var resultado = servicio.convertirMoneda(token, origen, destino, monto);
            request.setAttribute("resultadoConversion", resultado);
        } catch (Exception e) {
            request.setAttribute("error", true);
            request.setAttribute("mensaje", e.getMessage() == null ? "No se pudo realizar la conversión." : e.getMessage());
        }
        request.getRequestDispatcher("/WEB-INF/jsp/conversion.jsp").forward(request, response);
    }
}
