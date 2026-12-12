package ec.edu.monster.controlador;

import ec.edu.monster.modelo.Agencia;
import ec.edu.monster.modelo.Cuenta;
import ec.edu.monster.modelo.Establecimiento;
import ec.edu.monster.modelo.Movimiento;
import ec.edu.monster.modelo.PagoQr;
import ec.edu.monster.modelo.TasaCambio;
import ec.edu.monster.service.EurekaService;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import android.os.Handler;
import android.os.Looper;

public final class EurekaControlador {
    private static final ExecutorService RED = Executors.newFixedThreadPool(2);
    private static final Handler UI = new Handler(Looper.getMainLooper());
    private final EurekaService servicio;

    public EurekaControlador() { this(new EurekaService()); }
    public EurekaControlador(EurekaService servicio) { this.servicio = servicio; }

    public void iniciarSesion(String usuario, String contrasena, Consumer<String> respuesta) {
        iniciarSesion(usuario, contrasena, respuesta, null);
    }

    public void iniciarSesion(String usuario, String contrasena, Consumer<String> respuesta, Consumer<String> error) {
        RED.execute(() -> {
            try {
                if (usuario == null || usuario.isBlank() || contrasena == null || contrasena.isEmpty()) {
                    if (error != null) UI.post(() -> error.accept("Ingrese usuario y contrasena."));
                    else UI.post(() -> respuesta.accept(null));
                    return;
                }
                String token = servicio.crearSesion(usuario.strip(), contrasena);
                if (token != null && !token.isBlank()) {
                    UI.post(() -> respuesta.accept(token));
                } else {
                    if (error != null) UI.post(() -> error.accept("Usuario o contraseña incorrectos."));
                    else UI.post(() -> respuesta.accept(null));
                }
            } catch (IOException e) {
                if (error != null) UI.post(() -> error.accept("No se pudo conectar con el servidor. Verifique que esté en ejecución."));
                else UI.post(() -> respuesta.accept(null));
            }
        });
    }

    public void traerMovimientos(String token, String cuenta, Consumer<List<Movimiento>> respuesta,
                                 Consumer<String> error) {
        if (cuenta == null || cuenta.isBlank() || cuenta.strip().length() > 8) {
            error.accept("Ingrese una cuenta válida de hasta 8 caracteres.");
            return;
        }
        RED.execute(() -> {
            try {
                List<Movimiento> resultado = servicio.traerMovimientos(token, cuenta.strip());
                UI.post(() -> respuesta.accept(resultado));
            } catch (IOException | RuntimeException e) {
                UI.post(() -> error.accept(tokenExpirado(e) ? "La sesión caducó. Inicie sesión nuevamente." : "No se pudieron consultar los movimientos."));
            }
        });
    }

    public void traerHistorial(String token, Cuenta cuentaSeleccionada,
                                Consumer<java.util.Map<Cuenta, List<Movimiento>>> respuesta, Consumer<String> error) {
        RED.execute(() -> {
            try {
                List<Cuenta> cuentas = cuentaSeleccionada == null
                        ? servicio.traerCuentas(token) : List.of(cuentaSeleccionada);
                var historial = new java.util.LinkedHashMap<Cuenta, List<Movimiento>>();
                for (Cuenta cuenta : cuentas) {
                    List<Movimiento> movimientos = servicio.traerMovimientos(token, cuenta.numero());
                    if (!movimientos.isEmpty()) historial.put(cuenta, movimientos);
                }
                UI.post(() -> respuesta.accept(historial));
            } catch (IOException | RuntimeException e) {
                UI.post(() -> error.accept(tokenExpirado(e) ? "La sesión caducó. Inicie sesión nuevamente."
                        : "No se pudo cargar el historial de movimientos."));
            }
        });
    }

    public void traerCuentas(String token, Consumer<List<Cuenta>> respuesta, Consumer<String> error) {
        RED.execute(() -> {
            try {
                List<Cuenta> cuentas = servicio.traerCuentas(token);
                UI.post(() -> respuesta.accept(cuentas));
            } catch (IOException | RuntimeException e) {
                UI.post(() -> error.accept(tokenExpirado(e) ? "La sesión caducó. Inicie sesión nuevamente." : "No se pudieron cargar las cuentas."));
            }
        });
    }

    public void registrarDeposito(String token, String cuenta, String texto, Consumer<Boolean> respuesta,
                                  Consumer<String> error) {
        try {
            if (cuenta == null || cuenta.isBlank() || cuenta.strip().length() > 8)
                throw new IllegalArgumentException("Ingrese una cuenta válida de hasta 8 caracteres.");
            BigDecimal importe = new BigDecimal(texto.strip()).setScale(2, RoundingMode.UNNECESSARY);
            if (importe.signum() <= 0 || importe.precision() > 12)
                throw new IllegalArgumentException("El importe debe ser positivo y no superar 10 dígitos.");
            RED.execute(() -> {
                try {
                    boolean resultado = servicio.registrarDeposito(token, cuenta.strip(), importe);
                    UI.post(() -> respuesta.accept(resultado));
                }
                catch (IOException | RuntimeException e) {
                    UI.post(() -> error.accept(tokenExpirado(e) ? "La sesión caducó. Inicie sesión nuevamente." : "Resultado incierto. Consulte movimientos antes de reintentar."));
                }
            });
        } catch (NumberFormatException | ArithmeticException e) {
            error.accept("Ingrese un importe válido con máximo dos decimales.");
        } catch (IllegalArgumentException e) { error.accept(e.getMessage()); }
    }

    public void registrarRetiro(String token, String cuenta, String texto, Consumer<Boolean> respuesta,
                                Consumer<String> error) {
        try {
            if (cuenta == null || cuenta.isBlank() || cuenta.strip().length() > 8)
                throw new IllegalArgumentException("Ingrese una cuenta válida de hasta 8 caracteres.");
            BigDecimal importe = new BigDecimal(texto.strip()).setScale(2, RoundingMode.UNNECESSARY);
            if (importe.signum() <= 0 || importe.precision() > 12)
                throw new IllegalArgumentException("El importe debe ser positivo y no superar 10 dígitos.");
            RED.execute(() -> {
                try {
                    boolean resultado = servicio.registrarRetiro(token, cuenta.strip(), importe);
                    UI.post(() -> respuesta.accept(resultado));
                }
                catch (IOException | RuntimeException e) {
                    UI.post(() -> error.accept(tokenExpirado(e) ? "La sesión caducó. Inicie sesión nuevamente." : "Resultado incierto. Consulte movimientos antes de reintentar."));
                }
            });
        } catch (NumberFormatException | ArithmeticException e) {
            error.accept("Ingrese un importe válido con máximo dos decimales.");
        } catch (IllegalArgumentException e) { error.accept(e.getMessage()); }
    }

    public void transferir(String token, String origen, String destino, String texto, UUID clave,
                           Consumer<Boolean> respuesta, Consumer<String> error) {
        try {
            if (token == null || token.isBlank()) throw new IllegalArgumentException("Inicie sesión otra vez.");
            if (origen == null || !origen.matches("[0-9]{8}")
                    || destino == null || !destino.matches("[0-9]{8}"))
                throw new IllegalArgumentException("Ingrese dos cuentas válidas de 8 dígitos.");
            if (origen.equals(destino)) throw new IllegalArgumentException("Las cuentas deben ser distintas.");
            BigDecimal importe = new BigDecimal(texto.strip()).setScale(2, RoundingMode.UNNECESSARY);
            if (importe.signum() <= 0 || importe.precision() > 12)
                throw new IllegalArgumentException("El importe debe ser positivo y no superar 10 dígitos.");
            RED.execute(() -> {
                try {
                    boolean resultado = servicio.transferir(token, origen, destino, importe, clave);
                    UI.post(() -> respuesta.accept(resultado));
                } catch (IOException | RuntimeException e) {
                    UI.post(() -> error.accept(tokenExpirado(e) ? "La sesión caducó. Inicie sesión nuevamente." : "No se confirmó la transferencia. Reintente sin cambiar los datos."));
                }
            });
        } catch (NumberFormatException | ArithmeticException e) {
            error.accept("Ingrese un importe válido con máximo dos decimales.");
        } catch (IllegalArgumentException e) { error.accept(e.getMessage()); }
    }

    public void cerrarSesion(String token) {
        RED.execute(() -> { try { servicio.cerrarSesion(token); } catch (IOException ignored) { } });
    }

    public void convertirMoneda(String token, String origen, String destino, String montoTxt,
                                Consumer<TasaCambio> respuesta, Consumer<String> error) {
        try {
            BigDecimal monto = new BigDecimal(montoTxt.strip());
            if (monto.signum() <= 0) throw new IllegalArgumentException("El monto debe ser positivo.");
            RED.execute(() -> {
                try {
                    TasaCambio res = servicio.convertirMoneda(token, origen, destino, monto);
                    UI.post(() -> respuesta.accept(res));
                } catch (IOException | RuntimeException e) {
                    UI.post(() -> error.accept(e.getMessage() != null ? e.getMessage() : "Error al convertir moneda."));
                }
            });
        } catch (NumberFormatException e) {
            error.accept("Ingrese un monto numérico válido.");
        } catch (IllegalArgumentException e) {
            error.accept(e.getMessage());
        }
    }

    public void listarAgencias(String token, Consumer<List<Agencia>> respuesta, Consumer<String> error) {
        RED.execute(() -> {
            try {
                List<Agencia> lista = servicio.listarAgencias(token);
                UI.post(() -> respuesta.accept(lista));
            } catch (IOException | RuntimeException e) {
                UI.post(() -> error.accept("No se pudieron cargar las agencias."));
            }
        });
    }

    public void cargarDatosQr(String token, Consumer<List<Establecimiento>> comerciosCb,
                              Consumer<List<PagoQr>> pagosCb, Consumer<String> error) {
        RED.execute(() -> {
            try {
                List<Establecimiento> comercios = servicio.listarEstablecimientos(token);
                List<PagoQr> pagos = servicio.listarPagosQr(token);
                UI.post(() -> {
                    comerciosCb.accept(comercios);
                    pagosCb.accept(pagos);
                });
            } catch (IOException | RuntimeException e) {
                UI.post(() -> error.accept("No se pudieron cargar los datos de Pagos QR."));
            }
        });
    }

    public void generarQrBase64(String token, String tokenQr, Consumer<String> respuesta) {
        RED.execute(() -> {
            try {
                String b64 = servicio.generarQrBase64(token, tokenQr);
                UI.post(() -> respuesta.accept(b64));
            } catch (Exception ignored) { }
        });
    }

    /** Codifica la imagen fuera del hilo de UI y pide al servidor leer el QR. */
    public void leerQr(String token, java.util.concurrent.Callable<byte[]> obtenerImagen,
                       java.util.function.BiConsumer<String, byte[]> respuesta, Consumer<String> error) {
        RED.execute(() -> {
            try {
                byte[] imagen = obtenerImagen.call();
                String base64 = android.util.Base64.encodeToString(imagen, android.util.Base64.NO_WRAP);
                String tokenQr = servicio.leerQr(token, base64);
                UI.post(() -> respuesta.accept(tokenQr, imagen));
            } catch (Exception e) {
                UI.post(() -> error.accept(e.getMessage() != null ? e.getMessage() : "No se pudo leer el código QR."));
            }
        });
    }

    public void resolverSolicitudPago(String token, String tokenSolicitud,
                                      Consumer<java.util.Map<String, String>> respuesta, Consumer<String> error) {
        RED.execute(() -> {
            try {
                var solicitud = servicio.resolverSolicitudPago(token, tokenSolicitud);
                UI.post(() -> respuesta.accept(solicitud));
            } catch (IOException | RuntimeException e) {
                UI.post(() -> error.accept(e.getMessage() != null ? e.getMessage() : "No se pudo consultar el cobro."));
            }
        });
    }

    public void pagarConQr(String token, String cuentaOrigen, String tokenQr, String importeTxt,
                           Consumer<PagoQr> respuesta, Consumer<String> error) {
        try {
            BigDecimal importe = new BigDecimal(importeTxt.strip());
            if (importe.signum() <= 0) throw new IllegalArgumentException("El importe debe ser positivo.");
            RED.execute(() -> {
                try {
                    PagoQr pago = servicio.pagarConQr(token, cuentaOrigen, tokenQr, importe, UUID.randomUUID().toString());
                    UI.post(() -> respuesta.accept(pago));
                } catch (IOException | RuntimeException e) {
                    UI.post(() -> error.accept(e.getMessage() != null ? e.getMessage() : "Error al procesar el pago QR."));
                }
            });
        } catch (NumberFormatException e) {
            error.accept("Ingrese un importe válido.");
        } catch (IllegalArgumentException e) {
            error.accept(e.getMessage());
        }
    }

    public void anularPagoQr(String token, String referencia, Consumer<Boolean> respuesta, Consumer<String> error) {
        RED.execute(() -> {
            try {
                boolean ok = servicio.anularPagoQr(token, referencia);
                UI.post(() -> respuesta.accept(ok));
            } catch (IOException | RuntimeException e) {
                UI.post(() -> error.accept("No se pudo anular el pago QR."));
            }
        });
    }

    private static boolean tokenExpirado(Throwable error) {
        for (Throwable actual = error; actual != null; actual = actual.getCause())
            if (actual.getMessage() != null && actual.getMessage().contains("Token ausente, inválido o caducado")) return true;
        return false;
    }
}
