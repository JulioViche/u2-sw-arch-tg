package ec.edu.monster.servicios;

import ec.edu.monster.modelo.TasaCambioDto;
import jakarta.json.Json;
import jakarta.json.JsonObject;
import jakarta.json.JsonReader;
import java.io.IOException;
import java.io.StringReader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDate;
import java.util.Locale;

/**
 * Cliente HTTP REST que consume Frankfurter API para obtener tasas de cambio y convertir divisas.
 */
public final class FrankfurterClient {
    private static final String BASE_URL = "https://api.frankfurter.dev/v2/rate/";
    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    public TasaCambioDto convertir(String origen, String destino, BigDecimal monto) {
        if (origen == null || origen.isBlank() || destino == null || destino.isBlank()) {
            throw new IllegalArgumentException("Las monedas origen y destino son obligatorias.");
        }
        if (monto == null || monto.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("El monto a convertir debe ser mayor que cero.");
        }

        String orig = origen.trim().toUpperCase(Locale.ROOT);
        String dest = destino.trim().toUpperCase(Locale.ROOT);

        if (orig.equals(dest)) {
            BigDecimal normalizado = monto.setScale(2, RoundingMode.HALF_UP);
            return new TasaCambioDto(orig, dest, BigDecimal.ONE, LocalDate.now().toString(), normalizado, normalizado);
        }

        String url = BASE_URL + orig.toLowerCase(Locale.ROOT) + "/" + dest.toLowerCase(Locale.ROOT);
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(15))
                    .header("Accept", "application/json")
                    .GET()
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new IllegalStateException("Frankfurter API respondió con HTTP " + response.statusCode());
            }

            try (JsonReader reader = Json.createReader(new StringReader(response.body()))) {
                JsonObject json = reader.readObject();
                if (!json.containsKey("rate")) {
                    throw new IllegalStateException("Respuesta inválida de Frankfurter API.");
                }
                BigDecimal tasa = json.getJsonNumber("rate").bigDecimalValue();
                String fecha = json.containsKey("date") && !json.isNull("date")
                        ? json.getString("date")
                        : LocalDate.now().toString();
                BigDecimal convertido = monto.multiply(tasa).setScale(2, RoundingMode.HALF_UP);
                return new TasaCambioDto(orig, dest, tasa, fecha, monto.setScale(2, RoundingMode.HALF_UP), convertido);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Consulta de tasa de cambio interrumpida.", e);
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo conectar con Frankfurter API.", e);
        }
    }
}
