package ec.edu.monster.mashup;

import com.fasterxml.jackson.databind.JsonNode;
import ec.edu.monster.modelo.Cuenta;
import ec.edu.monster.servicios.ClienteEurekaRest;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import java.util.function.Supplier;

/** Opciones del Mashup en consola: conversión de divisas, pagos con QR y agencias cercanas. */
public final class MashupConsola {
    // Ubicación por defecto: ESPE, Sangolquí. El usuario puede escribir la suya.
    private static final double LAT_ESPE = -0.3126, LON_ESPE = -78.4458;

    private final ClienteEurekaRest cliente;
    private final Supplier<String> token;
    private final Function<String, String> leer;

    public MashupConsola(ClienteEurekaRest cliente, Supplier<String> token, Function<String, String> leer) {
        this.cliente = cliente;
        this.token = token;
        this.leer = leer;
    }

    public void convertir(Cuenta cuenta) {
        intentar(() -> {
            BigDecimal importe = importe("Importe a convertir: ");
            String destino = leer.apply("Moneda de destino (USD, EUR, PEN, GBP...) [origen " + cuenta.moneda() + "]: ").strip().toUpperCase(Locale.ROOT);
            JsonNode r = cliente.convertir(token.get(), importe, cuenta.moneda(), destino);
            System.out.printf("%s %s = %s %s%nTasa %s · referencia %s (Frankfurter, informativo).%n",
                    importe.setScale(2), r.path("monedaOrigen").asText(), r.path("importeConvertido").decimalValue().setScale(2, java.math.RoundingMode.HALF_UP),
                    r.path("monedaDestino").asText(), r.path("tasa").asText(), r.path("fechaReferencia").asText("misma moneda"));
        });
    }

    public void pagarQr(Cuenta cuenta) {
        intentar(() -> {
            String entrada = leer.apply("Contenido del QR o ruta de la imagen PNG/JPG: ").strip().replace("\"", "");
            Path archivo = archivo(entrada);
            String contenido = archivo != null ? cliente.leerQr(token.get(), Files.readAllBytes(archivo)) : entrada;
            JsonNode pendiente = cliente.consultarPagoQr(token.get(), contenido);
            JsonNode comercio = pendiente.path("comercio");
            System.out.printf("Comercio: %s · RUC %s · %s%n", comercio.path("nombre").asText(), comercio.path("ruc").asText(),
                    comercio.path("direccion").asText());
            BigDecimal importe = importe("Importe a pagar desde " + cuenta.numero() + ": ");
            if (!leer.apply("¿Confirmar pago de " + importe + "? (S/N): ").strip().equalsIgnoreCase("S")) {
                System.out.println("Pago cancelado.");
                return;
            }
            String referencia = cliente.pagarQr(token.get(), cuenta.numero(), contenido, importe,
                    pendiente.path("claveIdempotencia").asText());
            System.out.println("Pago confirmado. Comprobante: " + referencia);
        });
    }

    public void historialPagos() {
        intentar(() -> {
            List<JsonNode> pagos = new ArrayList<>();
            cliente.pagos(token.get()).forEach(pagos::add);
            if (pagos.isEmpty()) {
                System.out.println("No hay pagos QR registrados.");
                return;
            }
            for (int i = 0; i < pagos.size(); i++) {
                JsonNode p = pagos.get(i);
                System.out.printf("[%d] %-16.16s %-24s %10s %s %-10s cta %s%n", i + 1, p.path("fechaPago").asText().replace('T', ' '),
                        p.path("comercio").path("nombre").asText(), p.path("importe").decimalValue().setScale(2, java.math.RoundingMode.HALF_UP), p.path("moneda").asText(),
                        p.path("estado").asText(), p.path("numeroCuenta").asText());
            }
            String n = leer.apply("Número del pago a anular (Enter para volver): ").strip();
            if (!n.matches("\\d+") || Integer.parseInt(n) < 1 || Integer.parseInt(n) > pagos.size()) return;
            JsonNode pago = pagos.get(Integer.parseInt(n) - 1);
            if (!"CONFIRMADO".equals(pago.path("estado").asText())) {
                System.out.println("El pago no se puede anular (estado " + pago.path("estado").asText() + ").");
                return;
            }
            cliente.anularPago(token.get(), pago.path("referencia").asText());
            System.out.println("Pago anulado.");
        });
    }

    public void agencias() {
        intentar(() -> {
            double lat = LAT_ESPE, lon = LON_ESPE;
            String[] texto = leer.apply("Su ubicación \"lat,lon\" (Enter = ESPE " + LAT_ESPE + "," + LON_ESPE + "): ").split(",");
            if (texto.length == 2) {
                try {
                    double la = Double.parseDouble(texto[0].strip()), lo = Double.parseDouble(texto[1].strip());
                    if (Math.abs(la) <= 90 && Math.abs(lo) <= 180) { lat = la; lon = lo; }
                } catch (NumberFormatException ignorada) {
                    System.out.println("Coordenadas no válidas: se usa la ESPE.");
                }
            }
            final double la = lat, lo = lon;
            List<JsonNode> agencias = new ArrayList<>();
            cliente.agencias(token.get()).forEach(agencias::add);
            agencias.sort(Comparator.comparingDouble(a -> distancia(la, lo, a)));
            for (JsonNode a : agencias)
                System.out.printf(Locale.ROOT, "%8.1f km  %-30s %s, %s%n", distancia(la, lo, a), a.path("nombre").asText(),
                        a.path("direccion").asText(), a.path("ciudad").asText());
            if (!agencias.isEmpty()) {
                JsonNode c = agencias.get(0);
                System.out.printf(Locale.ROOT, "Ruta a la más cercana (OpenStreetMap): https://www.openstreetmap.org/directions"
                        + "?engine=fossgis_osrm_car&route=%s,%s;%s,%s%n", la, lo, c.path("latitud").asDouble(), c.path("longitud").asDouble());
            }
        });
    }

    /** Devuelve la ruta si la entrada es un archivo existente; el contenido de un QR ("A|B|C") no es una ruta válida en Windows. */
    private static Path archivo(String entrada) {
        try {
            Path ruta = Path.of(entrada);
            return Files.isRegularFile(ruta) ? ruta : null;
        } catch (java.nio.file.InvalidPathException e) {
            return null;
        }
    }

    private static double distancia(double lat, double lon, JsonNode agencia) {
        return ClienteEurekaRest.distanciaKm(lat, lon, agencia.path("latitud").asDouble(), agencia.path("longitud").asDouble());
    }

    private BigDecimal importe(String mensaje) {
        BigDecimal valor = new BigDecimal(leer.apply(mensaje).strip().replace(',', '.'));
        if (valor.signum() <= 0 || valor.scale() > 2) throw new IllegalArgumentException("Ingrese un importe positivo con hasta 2 decimales.");
        return valor;
    }

    private interface Accion { void ejecutar() throws Exception; }

    private static void intentar(Accion accion) {
        try {
            accion.ejecutar();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.out.println("Operación interrumpida.");
        } catch (NumberFormatException e) {
            System.out.println("Ingrese un importe válido.");
        } catch (Exception e) {
            System.out.println("No se pudo completar la operación: " + e.getMessage());
        }
    }
}
