package ec.edu.monster.vista;

import ec.edu.monster.modelo.Agencia;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MapaAgenciasHtmlTest {
    @Test
    void incrustaElMapaYLasAgenciasSinQueLosDatosCierrenElScript() throws Exception {
        String html = MapaAgenciasHtml.generar(List.of(
                new Agencia("AG01", "Matriz </script><b>", "Av. \"Amazonas\"", "Quito", "Pichincha", "", "", "",
                        new BigDecimal("-0.180653"), new BigDecimal("-78.467834")),
                new Agencia("AG02", "Sin ubicación", "", "", "", "", "", "", null, null)));

        for (String marcador : List.of("__CSS__", "__JS__", "__LEAFLET_CSS__", "__LEAFLET_JS__", "__LEAFLET_ICONOS__", "__DATOS__"))
            assertFalse(html.contains(marcador), marcador);
        assertTrue(html.contains("\"nombre\":\"Matriz \\u003c/script\\u003e\\u003cb\\u003e\""));
        assertTrue(html.contains("\"direccion\":\"Av. \\\"Amazonas\\\"\""));
        assertTrue(html.contains("\"latitud\":-0.180653,\"longitud\":-78.467834"));
        assertFalse(html.contains("Sin ubicación"), "una agencia sin coordenadas no se puede ubicar en el mapa");
        assertTrue(html.contains("router.project-osrm.org"), "falta mapa.js (rutas OSRM)");
        assertTrue(html.contains("data:image/png;base64,"), "faltan los iconos de Leaflet");
        assertTrue(html.contains("window.L_DISABLE_3D = true"), "sin esto el WebView de JavaFX deja huecos en el mapa");
    }
}
