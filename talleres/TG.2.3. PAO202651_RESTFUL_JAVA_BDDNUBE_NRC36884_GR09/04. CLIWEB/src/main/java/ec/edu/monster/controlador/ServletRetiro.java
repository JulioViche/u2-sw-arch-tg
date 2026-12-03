package ec.edu.monster.controlador;

import ec.edu.monster.modelo.Movimiento;
import ec.edu.monster.servicios.ClienteEurekaRest;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@WebServlet("/retiro")
public class ServletRetiro extends HttpServlet {
    private final ClienteEurekaRest cliente = new ClienteEurekaRest();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        response.sendRedirect(request.getContextPath() + "/inicio");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (request.getSession(false) == null || request.getSession(false).getAttribute("usuario") == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }
        request.setCharacterEncoding("UTF-8");
        String cuenta = request.getParameter("cuenta");
        request.setAttribute("usuario", request.getSession(false).getAttribute("usuario"));
        request.setAttribute("cuenta", cuenta == null ? "" : cuenta);
        request.setAttribute("cuentaRetiro", cuenta == null ? "" : cuenta);
        String mensaje;
        boolean error = false;
        try {
            BigDecimal importe = new BigDecimal(request.getParameter("importe"));
            if (cuenta == null || !cuenta.matches("[0-9]{8}") || importe.signum() <= 0 || importe.scale() > 2) {
                mensaje = "La cuenta o el importe no son válidos. Use un importe positivo de hasta dos decimales.";
                error = true;
            } else if (cliente.registrarRetiro((String) request.getSession(false).getAttribute("token"), cuenta, importe)) {
                mensaje = "Retiro registrado exitosamente.";
                String token = (String) request.getSession(false).getAttribute("token");
                List<Movimiento> movimientos = cliente.traerMovimientos(token, cuenta);
                request.setAttribute("movimientos", movimientos);
                try {
                    request.getSession(false).setAttribute("cuentas", cliente.traerCuentas(token));
                } catch (Exception recarga) {
                    // Conservar estado previo
                }
            } else {
                mensaje = "No se pudo registrar el retiro. Verifique saldo disponible y estado de la cuenta.";
                error = true;
            }
        } catch (NumberFormatException e) {
            mensaje = "Ingrese un importe decimal válido.";
            error = true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            mensaje = "La solicitud fue interrumpida.";
            error = true;
        } catch (Exception e) {
            if (e.getMessage() != null && e.getMessage().contains("HTTP 401")) {
                request.getSession(false).invalidate();
                response.sendRedirect(request.getContextPath() + "/login?expirada=1");
                return;
            }
            mensaje = "No se pudo comunicar con EurekaBank.";
            error = true;
        }
        request.setAttribute("cuentas", request.getSession(false).getAttribute("cuentas"));
        request.setAttribute("csrfToken", request.getSession(false).getAttribute("csrfToken"));
        request.setAttribute("claveOperacion", UUID.randomUUID().toString());
        request.setAttribute("mensaje", mensaje);
        request.setAttribute("error", error);
        request.getRequestDispatcher("/WEB-INF/vista/inicio.jsp").forward(request, response);
    }
}
