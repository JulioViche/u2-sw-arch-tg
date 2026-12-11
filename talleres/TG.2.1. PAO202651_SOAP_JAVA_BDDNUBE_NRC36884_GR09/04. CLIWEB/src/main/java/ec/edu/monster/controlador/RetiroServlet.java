package ec.edu.monster.controlador;

import ec.edu.monster.service.EurekaService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

@WebServlet("/retiros")
public final class RetiroServlet extends ControladorProtegido {
    private final EurekaService servicio = new EurekaService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        response.sendRedirect(request.getContextPath() + "/inicio");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!exigirSesion(request, response)) return;
        if (!validarCsrf(request, response)) return;
        request.setCharacterEncoding("UTF-8");
        String cuenta = request.getParameter("cuenta");
        String textoImporte = request.getParameter("importe");
        var sesion = request.getSession(false);
        String token = (String) sesion.getAttribute("token");
        String cuentaLimpia = cuenta != null ? cuenta.strip() : "";

        request.setAttribute("cuenta", cuentaLimpia);
        request.setAttribute("cuentaRetiro", cuentaLimpia);

        try {
            if (cuentaLimpia.isBlank() || cuentaLimpia.length() > 8) {
                throw new IllegalArgumentException("Ingrese una cuenta válida de hasta 8 caracteres.");
            }
            BigDecimal importe = new BigDecimal(textoImporte.strip()).setScale(2, RoundingMode.UNNECESSARY);
            if (importe.signum() <= 0 || importe.precision() > 12) {
                throw new IllegalArgumentException("El importe debe ser positivo y no superar 10 dígitos.");
            }
            if (!servicio.registrarRetiro(token, cuentaLimpia, importe)) {
                throw new IllegalArgumentException("El servidor rechazó el retiro. Verifique saldo disponible.");
            }
            try {
                sesion.setAttribute("cuentas", servicio.traerCuentas(token));
            } catch (IOException | RuntimeException e) {
                // Conservar estado previo
            }
            try {
                request.setAttribute("movimientos", servicio.traerMovimientos(token, cuentaLimpia));
            } catch (IOException | RuntimeException e) {
                // Conservar movimientos previos
            }
            request.setAttribute("mensaje", "Retiro de " + importe + " registrado exitosamente en la cuenta " + cuentaLimpia + ".");
            request.setAttribute("error", false);
        } catch (NumberFormatException | ArithmeticException e) {
            request.setAttribute("mensaje", "Ingrese un importe válido con máximo dos decimales.");
            request.setAttribute("error", true);
        } catch (IllegalArgumentException e) {
            request.setAttribute("mensaje", e.getMessage());
            request.setAttribute("error", true);
        } catch (IOException e) {
            if (!cerrarSesionExpirada(request, response, e)) throw e;
            return;
        } catch (RuntimeException e) {
            if (cerrarSesionExpirada(request, response, e)) return;
            request.setAttribute("mensaje", "No se confirmó el resultado del retiro. Revise movimientos antes de reintentar.");
            request.setAttribute("error", true);
        }

        String clave = (String) sesion.getAttribute("transferencia.clave");
        if (clave == null) {
            clave = UUID.randomUUID().toString();
            sesion.setAttribute("transferencia.clave", clave);
        }
        request.setAttribute("cuentas", sesion.getAttribute("cuentas"));
        request.setAttribute("claveOperacion", clave);
        request.setAttribute("csrf", tokenCsrf(request));
        request.getRequestDispatcher("/WEB-INF/jsp/inicio.jsp").forward(request, response);
    }
}
