package ec.edu.monster.controlador;

import java.io.IOException;

/**
 * Texto claro para el usuario a partir de un fallo. Los errores técnicos (de red, en inglés) nunca se
 * muestran tal cual; los mensajes de negocio del servidor sí, porque ya vienen en español.
 */
public final class MensajeError {
    public static final String SESION = "Su sesión caducó. Cierre sesión e ingrese nuevamente.";
    public static final String SIN_CONEXION = "No hay conexión con el servidor. Verifique su red y que el servidor esté en ejecución.";
    public static final String TIEMPO = "El servidor tardó demasiado en responder. Revise su conexión e inténtelo de nuevo.";
    public static final String COMUNICACION = "No se pudo comunicar con el servidor. Inténtelo de nuevo.";
    public static final String IMPORTE = "Ingrese un importe mayor a cero, con hasta dos decimales (por ejemplo 25.50).";

    private MensajeError() { }

    /** @param porDefecto texto cuando el fallo no trae un mensaje útil para el usuario */
    public static String de(Throwable error, String porDefecto) {
        for (Throwable t = error; t != null; t = t.getCause()) {
            String m = t.getMessage();
            if (m != null && (m.contains("Token ausente") || m.contains("HTTP 401"))) return SESION;
            if (t instanceof java.net.SocketTimeoutException) return TIEMPO;
            if (t instanceof java.net.ConnectException || t instanceof java.net.UnknownHostException
                    || t instanceof java.net.NoRouteToHostException || t instanceof java.net.SocketException) return SIN_CONEXION;
        }
        String m = error == null ? null : error.getMessage();
        boolean conTexto = m != null && !m.isBlank();
        // El faultstring SOAP o el {"error"} REST llegan como IOException simple; sus subclases son fallos de red.
        if (error != null && error.getClass() == IOException.class && conTexto) return m;
        if (error instanceof IOException) return COMUNICACION;
        if (error instanceof IllegalArgumentException && conTexto) return m;
        return porDefecto;
    }
}
