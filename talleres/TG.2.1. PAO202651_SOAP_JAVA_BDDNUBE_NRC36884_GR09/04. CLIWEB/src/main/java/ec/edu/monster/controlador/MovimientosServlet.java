package ec.edu.monster.controlador;

import ec.edu.monster.modelo.Movimiento;
import ec.edu.monster.service.EurekaService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.UUID;

@WebServlet("/movimientos")
public final class MovimientosServlet extends ControladorProtegido {
    private final EurekaService servicio = new EurekaService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String format = request.getParameter("format");
        String accept = request.getHeader("Accept");
        if ("json".equalsIgnoreCase(format) || (accept != null && accept.contains("application/json")) || request.getParameter("cuenta") != null) {
            procesar(request, response);
        } else {
            if (!exigirSesion(request, response)) return;
            var sesion = request.getSession(false);
            @SuppressWarnings("unchecked")
            var cuentas = sesion != null ? (java.util.List<ec.edu.monster.modelo.Cuenta>) sesion.getAttribute("cuentas") : null;
            if (cuentas != null && !cuentas.isEmpty()) {
                response.sendRedirect(request.getContextPath() + "/movimientos?cuenta=" + cuentas.get(0).numero());
            } else {
                procesar(request, response);
            }
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        procesar(request, response);
    }

    private void procesar(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!exigirSesion(request, response)) return;
        request.setCharacterEncoding("UTF-8");
        var sesion = request.getSession(false);
        String token = (String) sesion.getAttribute("token");
        String cuenta = request.getParameter("cuenta");
        String cuentaLimpia = cuenta != null ? cuenta.strip() : "";

        String format = request.getParameter("format");
        String accept = request.getHeader("Accept");
        boolean esJson = "json".equalsIgnoreCase(format) || (accept != null && accept.contains("application/json"));

        request.setAttribute("cuenta", cuentaLimpia);
        request.setAttribute("cuentaConsulta", cuentaLimpia);

        if (cuentaLimpia.isBlank() || cuentaLimpia.length() > 8) {
            if (esJson) {
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                response.setContentType("application/json;charset=UTF-8");
                response.getWriter().write("{\"error\":true,\"mensaje\":\"Ingrese una cuenta válida de hasta 8 caracteres.\"}");
                return;
            }
            request.setAttribute("mensaje", "Ingrese una cuenta válida de hasta 8 caracteres.");
            request.setAttribute("error", true);
        } else {
            try {
                List<Movimiento> movs = servicio.traerMovimientos(token, cuentaLimpia);
                if (esJson) {
                    response.setContentType("application/json;charset=UTF-8");
                    StringBuilder json = new StringBuilder("[");
                    for (int i = 0; i < movs.size(); i++) {
                        Movimiento m = movs.get(i);
                        if (i > 0) json.append(",");
                        json.append("{\"numero\":").append(m.numero())
                            .append(",\"cuenta\":\"").append(escapeJson(m.cuenta())).append("\"")
                            .append(",\"fecha\":\"").append(m.fecha() != null ? m.fecha().toString() : "").append("\"")
                            .append(",\"tipo\":\"").append(escapeJson(m.tipo())).append("\"")
                            .append(",\"accion\":\"").append(escapeJson(m.accion())).append("\"")
                            .append(",\"importe\":").append(m.importe() != null ? m.importe().toPlainString() : "0.00")
                            .append(",\"cuentaReferencia\":\"").append(escapeJson(m.cuentaReferencia())).append("\"")
                            .append("}");
                    }
                    json.append("]");
                    response.getWriter().write(json.toString());
                    return;
                }
                request.setAttribute("movimientos", movs);
                request.setAttribute("error", false);
            } catch (IOException e) {
                if (!cerrarSesionExpirada(request, response, e)) throw e;
                return;
            } catch (RuntimeException e) {
                if (cerrarSesionExpirada(request, response, e)) return;
                if (esJson) {
                    response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
                    response.setContentType("application/json;charset=UTF-8");
                    response.getWriter().write("{\"error\":true,\"mensaje\":\"No se pudieron consultar los movimientos.\"}");
                    return;
                }
                request.setAttribute("mensaje", "No se pudieron consultar los movimientos.");
                request.setAttribute("error", true);
            }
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

    private static String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r");
    }
}