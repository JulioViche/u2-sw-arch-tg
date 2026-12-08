package com.eurekabank.integration;

import com.eurekabank.dto.TasaCambioDTO;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Locale;

/**
 * Cliente HTTP REST que consume Frankfurter API para obtener tasas de cambio y fecha de referencia.
 */
public class FrankfurterClient implements ExchangeRateProvider {

    private static final String BASE_URL = "https://api.frankfurter.dev/v2/rate/";

    private final HttpClient client;
    private final ObjectMapper mapper;
    private final String baseUrl;

    public FrankfurterClient() {
        this(
            HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build(),
            new ObjectMapper(),
            BASE_URL
        );
    }

    public FrankfurterClient(HttpClient client, ObjectMapper mapper, String baseUrl) {
        this.client = client;
        this.mapper = mapper;
        this.baseUrl = baseUrl;
    }

    @Override
    public TasaCambioDTO consultarTasa(String origen, String destino) {
        String url = baseUrl
            + origen.toLowerCase(Locale.ROOT)
            + "/"
            + destino.toLowerCase(Locale.ROOT);
        try {
            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(15))
                .header("Accept", "application/json")
                .GET()
                .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new IllegalStateException(
                    "El servicio externo de tasas respondió con estado HTTP " + response.statusCode()
                );
            }

            JsonNode json = mapper.readTree(response.body());
            JsonNode rateNode = json.get("rate");
            if (rateNode == null || !rateNode.isNumber()) {
                throw new IllegalStateException("Respuesta inválida del proveedor de tasas de cambio");
            }
            BigDecimal tasa = rateNode.decimalValue();
            String fecha = json.hasNonNull("date") ? json.get("date").asText() : "No informada";
            return new TasaCambioDTO(origen, destino, tasa, fecha, null, null, false);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Consulta de tasa interrumpida", e);
        } catch (IOException e) {
            throw new IllegalStateException("El servicio externo de conversión no está disponible", e);
        }
    }
}
