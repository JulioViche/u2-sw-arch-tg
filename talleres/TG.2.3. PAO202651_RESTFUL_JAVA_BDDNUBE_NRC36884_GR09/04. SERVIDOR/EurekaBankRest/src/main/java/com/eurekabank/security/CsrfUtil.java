package com.eurekabank.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Utilidad para proteccion CSRF por sesion y validacion de claves de idempotencia emitidas en el servidor.
 */
public final class CsrfUtil {

    public static final String CSRF_SESSION_ATTR = "csrfToken";
    public static final String CSRF_PARAM = "csrfToken";
    private static final String IDEMPOTENCY_KEYS_ATTR = "issuedIdempotencyKeys";

    private CsrfUtil() {
    }

    public static String obtenerOGenerarToken(HttpSession session) {
        Object existing = session.getAttribute(CSRF_SESSION_ATTR);
        if (existing instanceof String token && !token.isBlank()) {
            return token;
        }
        String token = UUID.randomUUID().toString();
        session.setAttribute(CSRF_SESSION_ATTR, token);
        return token;
    }

    public static boolean esTokenValido(HttpServletRequest request) {
        return esTokenValido(request.getSession(false), request.getParameter(CSRF_PARAM));
    }

    public static boolean esTokenValido(HttpSession session, String actual) {
        if (session == null || actual == null) {
            return false;
        }
        Object expectedObj = session.getAttribute(CSRF_SESSION_ATTR);
        if (!(expectedObj instanceof String expected)) {
            return false;
        }
        return MessageDigest.isEqual(
            expected.getBytes(StandardCharsets.UTF_8),
            actual.getBytes(StandardCharsets.UTF_8)
        );
    }

    @SuppressWarnings("unchecked")
    public static void registrarClaveIdempotencia(HttpSession session, String clave, String tokenQR) {
        synchronized (session) {
            Map<String, PagoPendiente> claves = (Map<String, PagoPendiente>) session.getAttribute(IDEMPOTENCY_KEYS_ATTR);
            if (claves == null) {
                claves = new HashMap<>();
                session.setAttribute(IDEMPOTENCY_KEYS_ATTR, claves);
            }
            claves.put(clave, new PagoPendiente(tokenQR, null, null, null));
        }
    }

    @SuppressWarnings("unchecked")
    public static boolean vincularClaveIdempotencia(HttpSession session, String clave, String tokenQR,
                                                     Long idCliente, Long idCuenta, BigDecimal importe) {
        if (session == null || clave == null || tokenQR == null || idCliente == null || idCuenta == null
            || importe == null || importe.signum() <= 0 || importe.scale() > 2) {
            return false;
        }
        synchronized (session) {
            Map<String, PagoPendiente> claves = (Map<String, PagoPendiente>) session.getAttribute(IDEMPOTENCY_KEYS_ATTR);
            PagoPendiente pago = claves == null ? null : claves.get(clave);
            if (pago == null || !pago.tokenQR().equals(tokenQR)) {
                return false;
            }
            if (pago.idCliente() == null) {
                claves.put(clave, new PagoPendiente(tokenQR, idCliente, idCuenta, importe));
                return true;
            }
            return pago.idCliente().equals(idCliente) && pago.idCuenta().equals(idCuenta)
                && pago.importe().compareTo(importe) == 0;
        }
    }

    private record PagoPendiente(String tokenQR, Long idCliente, Long idCuenta, BigDecimal importe) {}
}
