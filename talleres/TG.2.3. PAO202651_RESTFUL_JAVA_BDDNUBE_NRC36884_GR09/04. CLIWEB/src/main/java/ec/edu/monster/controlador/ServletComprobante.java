package ec.edu.monster.controlador;

import ec.edu.monster.servicios.ClienteEurekaRest;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/** Comprobante de un pago QR (GET /qr/pagos/{referencia} del API REST). */
@WebServlet("/comprobante")
public class ServletComprobante extends HttpServlet {
    private final ClienteEurekaRest cliente = new ClienteEurekaRest();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        var sesion = req.getSession(false);
        if (sesion == null || sesion.getAttribute("usuario") == null || sesion.getAttribute("token") == null) {
            res.sendRedirect(req.getContextPath() + "/login");
            return;
        }
        String ref = req.getParameter("ref");
        try {
            if (ref == null || !ref.matches("[A-Za-z0-9-]{1,50}")) throw new IOException("Referencia de pago inválida.");
            req.setAttribute("pago", cliente.comprobante((String) sesion.getAttribute("token"), ref));
        } catch (Exception e) {
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            req.setAttribute("error", e instanceof IOException && e.getMessage() != null ? e.getMessage() : "No se pudo consultar el comprobante.");
        }
        req.setAttribute("usuario", sesion.getAttribute("usuario"));
        req.setAttribute("csrfToken", sesion.getAttribute("csrfToken"));
        req.getRequestDispatcher("/WEB-INF/vista/comprobante.jsp").forward(req, res);
    }
}
