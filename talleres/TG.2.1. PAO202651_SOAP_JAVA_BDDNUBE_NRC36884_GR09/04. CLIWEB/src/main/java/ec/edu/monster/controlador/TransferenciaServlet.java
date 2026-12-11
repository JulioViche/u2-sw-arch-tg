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

@WebServlet("/transferencias")
public final class TransferenciaServlet extends ControladorProtegido {
    private final EurekaService servicio = new EurekaService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        response.sendRedirect(request.getContextPath() + "/inicio");
    }

    private static String valor(HttpServletRequest request, String nombre) {
        String valor = request.getParameter(nombre);
        return valor == null ? "" : valor.strip();
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!exigirSesion(request, response) || !validarCsrf(request, response)) return;
        request.setCharacterEncoding("UTF-8");
        var sesion = request.getSession(false);
        String token = (String) sesion.getAttribute("token");
        String origen = valor(request, "cuentaOrigen");
        String destino = valor(request, "cuentaDestino");
        String textoImporte = valor(request, "importe");
        String huella = origen + "\u001f" + destino + "\u001f" + textoImporte;

        String claveParam = request.getParameter("claveOperacion");
        UUID clave;
        try {
            clave = (claveParam != null && !claveParam.isBlank()) ? UUID.fromString(claveParam.strip()) : UUID.randomUUID();
        } catch (IllegalArgumentException e) {
            clave = UUID.randomUUID();
        }

        String claveSesion = (String) sesion.getAttribute("transferencia.clave");
        String huellaSesion = (String) sesion.getAttribute("transferencia.huella");
        if (claveSesion == null || !clave.toString().equals(claveSesion)
                || (huellaSesion != null && !huellaSesion.equals(huella))) {
            clave = UUID.randomUUID();
        }
        sesion.setAttribute("transferencia.clave", clave.toString());
        sesion.setAttribute("transferencia.huella", huella);

        request.setAttribute("claveOperacion", clave.toString());
        request.setAttribute("cuentaOrigen", origen);
        request.setAttribute("cuentaDestino", destino);
        request.setAttribute("cuenta", origen);

        try {
            if (!origen.matches("[0-9]{8}") || !destino.matches("[0-9]{8}") || origen.equals(destino))
                throw new IllegalArgumentException("Ingrese cuentas distintas de 8 dígitos.");
            BigDecimal importe = new BigDecimal(textoImporte).setScale(2, RoundingMode.UNNECESSARY);
            if (importe.signum() <= 0 || importe.precision() > 12)
                throw new IllegalArgumentException("El importe debe ser positivo y no superar 10 dígitos.");
            if (!servicio.transferir(token, origen, destino, importe, clave))
                throw new IllegalArgumentException("No se pudo transferir. Verifique que la cuenta de destino exista, esté activa, sea de la misma moneda y que tenga saldo suficiente.");

            sesion.removeAttribute("transferencia.clave");
            sesion.removeAttribute("transferencia.huella");
            String nuevaClave = UUID.randomUUID().toString();
            sesion.setAttribute("transferencia.clave", nuevaClave);
            request.setAttribute("claveOperacion", nuevaClave);

            try {
                sesion.setAttribute("cuentas", servicio.traerCuentas(token));
            } catch (IOException | RuntimeException e) {
                // Conservar estado previo
            }
            try {
                request.setAttribute("movimientos", servicio.traerMovimientos(token, origen));
            } catch (IOException | RuntimeException e) {
                // Conservar movimientos previos
            }
            request.setAttribute("mensaje", "Transferencia de " + importe + " desde " + origen + " hacia " + destino + " registrada exitosamente.");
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
            request.setAttribute("mensaje", "No se confirmó el resultado de la transferencia.");
            request.setAttribute("error", true);
        }

        request.setAttribute("cuenta", origen);
        request.setAttribute("cuentas", sesion.getAttribute("cuentas"));
        request.setAttribute("csrf", tokenCsrf(request));
        request.getRequestDispatcher("/WEB-INF/jsp/inicio.jsp").forward(request, response);
    }
}
