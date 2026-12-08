package com.eurekabank;

import com.eurekabank.security.CsrfUtil;
import jakarta.servlet.http.HttpSession;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class PagoSesionTest {
    @Test
    public void vinculaLaClaveAlQrYAlPrimerPagoDeLaSesion() {
        Map<String, Object> atributos = new HashMap<>();
        HttpSession sesion = (HttpSession) Proxy.newProxyInstance(
            HttpSession.class.getClassLoader(), new Class<?>[]{HttpSession.class},
            (proxy, metodo, argumentos) -> switch (metodo.getName()) {
                case "getAttribute" -> atributos.get(argumentos[0]);
                case "setAttribute" -> { atributos.put((String) argumentos[0], argumentos[1]); yield null; }
                default -> throw new UnsupportedOperationException(metodo.getName());
            });

        CsrfUtil.registrarClaveIdempotencia(sesion, "clave", "qr-original");
        assertFalse(CsrfUtil.vincularClaveIdempotencia(sesion, "clave", "qr-modificado", 1L, 2L, new BigDecimal("10.00")));
        assertFalse(CsrfUtil.vincularClaveIdempotencia(sesion, "clave", "qr-original", 1L, 2L, BigDecimal.ZERO));
        assertTrue(CsrfUtil.vincularClaveIdempotencia(sesion, "clave", "qr-original", 1L, 2L, new BigDecimal("10.00")));
        assertTrue(CsrfUtil.vincularClaveIdempotencia(sesion, "clave", "qr-original", 1L, 2L, new BigDecimal("10.0")));
        assertFalse(CsrfUtil.vincularClaveIdempotencia(sesion, "clave", "qr-original", 1L, 2L, new BigDecimal("20.00")));
        assertFalse(CsrfUtil.vincularClaveIdempotencia(sesion, "clave", "qr-original", 1L, 3L, new BigDecimal("10.00")));
        assertFalse(CsrfUtil.vincularClaveIdempotencia(sesion, "clave", "qr-original", 9L, 2L, new BigDecimal("10.00")));
        assertFalse(CsrfUtil.vincularClaveIdempotencia(sesion, "desconocida", "qr-original", 1L, 2L, new BigDecimal("10.00")));
    }
}
