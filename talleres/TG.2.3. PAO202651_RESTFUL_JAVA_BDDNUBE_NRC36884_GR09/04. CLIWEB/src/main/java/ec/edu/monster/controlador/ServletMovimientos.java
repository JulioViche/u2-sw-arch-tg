package ec.edu.monster.controlador;

import ec.edu.monster.modelo.Cuenta;
import ec.edu.monster.modelo.Movimiento;
import ec.edu.monster.servicios.ClienteEurekaRest;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.List;
import java.util.UUID;

@WebServlet("/movimientos")
public class ServletMovimientos extends HttpServlet {
    private final ClienteEurekaRest cliente = new ClienteEurekaRest();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        procesar(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        procesar(request, response);
    }

    @SuppressWarnings("unchecked")
    private void procesar(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession sesion = request.getSession(false);
        if (sesion == null || sesion.getAttribute("usuario") == null) {
            String format = request.getParameter("format");
            String accept = request.getHeader("Accept");
            if ("json".equalsIgnoreCase(format) || (accept != null && accept.contains("application/json"))) {
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                response.setContentType("application/json;charset=UTF-8");
                response.getWriter().write("{\"error\":true,\"mensaje\":\"Sesión expirada o no iniciada.\"}");
                return;
            }
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }

        List<Cuenta> cuentas = (List<Cuenta>) sesion.getAttribute("cuentas");
        String cuenta = request.getParameter("cuenta");
        if ((cuenta == null || cuenta.isBlank()) && cuentas != null && !cuentas.isEmpty()) {
            cuenta = cuentas.get(0).numero();
        }
        String format = request.getParameter("format");
        String accept = request.getHeader("Accept");
        boolean esJson = "json".equalsIgnoreCase(format) || (accept != null && accept.contains("application/json"));

        request.setAttribute("usuario", sesion.getAttribute("usuario"));
        request.setAttribute("cuenta", cuenta == null ? "" : cuenta.strip());

        try {
            if (cuenta == null || !cuenta.strip().matches("[0-9]{6,20}")) {
                if (esJson) {
                    response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                    response.setContentType("application/json;charset=UTF-8");
                    response.getWriter().write("{\"error\":true,\"mensaje\":\"Ingrese una cuenta válida.\"}");
                    return;
                }
                request.setAttribute("mensaje", "Ingrese una cuenta válida.");
                request.setAttribute("error", true);
            } else {
                List<Movimiento> movs = cliente.traerMovimientos(
                        (String) sesion.getAttribute("token"), cuenta.strip());
                if (esJson) {
                    response.setContentType("application/json;charset=UTF-8");
                    StringBuilder json = new StringBuilder("[");
                    for (int i = 0; i < movs.size(); i++) {
                        Movimiento m = movs.get(i);
                        if (i > 0) json.append(",");
                        json.append("{\"numero\":").append(m.getNumero())
                            .append(",\"cuenta\":\"").append(escapeJson(m.getCuenta())).append("\"")
                            .append(",\"fecha\":\"").append(m.getFecha() != null ? m.getFecha().toString() : "").append("\"")
                            .append(",\"tipo\":\"").append(escapeJson(m.getTipo())).append("\"")
                            .append(",\"accion\":\"").append(escapeJson(m.getAccion())).append("\"")
                            .append(",\"importe\":").append(m.getImporte() != null ? m.getImporte().toPlainString() : "0.00")
                            .append("}");
                    }
                    json.append("]");
                    response.getWriter().write(json.toString());
                    return;
                }
                request.setAttribute("movimientos", movs);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            if (esJson) {
                response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
                response.setContentType("application/json;charset=UTF-8");
                response.getWriter().write("{\"error\":true,\"mensaje\":\"La solicitud fue interrumpida.\"}");
                return;
            }
            request.setAttribute("mensaje", "La solicitud fue interrumpida.");
            request.setAttribute("error", true);
        } catch (Exception e) {
            if (e.getMessage() != null && e.getMessage().contains("HTTP 401")) {
                sesion.invalidate();
                if (esJson) {
                    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    response.setContentType("application/json;charset=UTF-8");
                    response.getWriter().write("{\"error\":true,\"mensaje\":\"Token expirado.\"}");
                    return;
                }
                response.sendRedirect(request.getContextPath() + "/login?expirada=1");
                return;
            }
            if (esJson) {
                response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
                response.setContentType("application/json;charset=UTF-8");
                response.getWriter().write("{\"error\":true,\"mensaje\":\"No se pudieron consultar los movimientos.\"}");
                return;
            }
            request.setAttribute("mensaje", "No se pudieron consultar los movimientos.");
            request.setAttribute("error", true);
        }

        request.setAttribute("cuentas", cuentas);
        if (cuenta != null && cuentas != null) {
            String numeroCuenta = cuenta.strip();
            request.setAttribute("cuentaActual", cuentas.stream()
                    .filter(c -> c.numero().equals(numeroCuenta)).findFirst().orElse(null));
        }
        if (sesion.getAttribute("csrfToken") == null) {
            byte[] bytes = new byte[32];
            new java.security.SecureRandom().nextBytes(bytes);
            sesion.setAttribute("csrfToken", java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(bytes));
        }
        request.setAttribute("csrfToken", sesion.getAttribute("csrfToken"));
        request.setAttribute("claveOperacion", UUID.randomUUID().toString());
        request.getRequestDispatcher("/WEB-INF/vista/movimientos.jsp").forward(request, response);
    }

    private static String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r");
    }
}
