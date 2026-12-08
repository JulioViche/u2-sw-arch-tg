package ec.edu.monster.vista;

import ec.edu.monster.controlador.EurekaController;
import ec.edu.monster.controlador.Login;
import ec.edu.monster.modelo.Cuenta;
import ec.edu.monster.modelo.Movimiento;
import jakarta.xml.ws.WebServiceException;
import java.io.Console;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.Scanner;

public final class MenuPrincipal {
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final String REINICIO = "\u001B[0m";
    private final Login login;
    private final EurekaController controlador;
    private boolean colores;

    public MenuPrincipal(Login login, EurekaController controlador) {
        this.login = login;
        this.controlador = controlador;
    }

    public void iniciar() {
        try (Scanner entrada = new Scanner(System.in)) {
            Console consola = System.console();
            colores = consola != null;
            if (!autenticar(entrada, consola)) {
                return;
            }
            buclePrincipal(entrada, consola);
        } catch (WebServiceException e) {
            System.err.println("No se pudo comunicar con EurekaBank: " + e.getMessage());
        }
    }

    private boolean autenticar(Scanner entrada, Console consola) {
        String usuario = leerLinea(entrada, consola, "Usuario: ");
        if (usuario == null || usuario.isBlank()) {
            System.out.println("Usuario vacío.");
            return false;
        }

        char[] contrasena;
        if (consola == null) {
            String linea = leerLinea(entrada, null, "Contraseña: ");
            if (linea == null) {
                return false;
            }
            contrasena = linea.toCharArray();
        } else {
            contrasena = consola.readPassword("Contraseña: ");
            if (contrasena == null) {
                return false;
            }
        }

        try {
            String token = login.iniciarSesion(usuario.strip(), new String(contrasena));
            if (token != null && !token.isBlank()) {
                controlador.iniciarSesion(token);
                System.out.println(estilo("  Sesión iniciada con éxito.", "32"));
                return true;
            }
            System.out.println(estilo("  Usuario o contraseña incorrectos.", "31"));
            return false;
        } catch (java.io.IOException e) {
            System.out.println("No se pudo comunicar con EurekaBank: " + e.getMessage());
            return false;
        } finally {
            Arrays.fill(contrasena, '\0');
        }
    }

    private void buclePrincipal(Scanner entrada, Console consola) {
        while (true) {
            List<Cuenta> cuentas = controlador.cuentas();
            if (cuentas.isEmpty()) {
                System.out.println(estilo("\n  No hay cuentas activas asignadas a este usuario.", "33"));
                return;
            }

            System.out.println("\n" + estilo("  ==================================================", "1;96"));
            System.out.println(estilo("    EUREKABANK  /  SELECCIÓN DE CUENTA PARA OPERAR", "1;96"));
            System.out.println(estilo("  ==================================================", "1;96"));
            for (int i = 0; i < cuentas.size(); i++) {
                Cuenta c = cuentas.get(i);
                System.out.printf("  [%d] Cuenta: %s | Moneda: %-8s | Saldo: %12.2f%n",
                        i + 1, c.numero(), c.moneda(), c.saldo());
            }
            System.out.println(estilo("  ──────────────────────────────────────────────────", "36"));
            System.out.println("  [1-" + cuentas.size() + "] Seleccionar cuenta activa");
            System.out.println("  [C]   Cerrar sesión");
            System.out.println("  [0]   Salir");

            String entradaOpcion = leerLinea(entrada, consola, "Opción: ");
            if (entradaOpcion == null || "0".equals(entradaOpcion.strip())) {
                cerrarSesionLocal();
                return;
            }
            String op = entradaOpcion.strip();
            if ("c".equalsIgnoreCase(op)) {
                cerrarSesionLocal();
                System.out.println(estilo("  Sesión cerrada.", "32"));
                return;
            }

            try {
                int indice = Integer.parseInt(op);
                if (indice >= 1 && indice <= cuentas.size()) {
                    menuCuentaActiva(entrada, consola, cuentas.get(indice - 1).numero());
                } else {
                    System.out.println(estilo("  Seleccione un número de cuenta válido.", "31"));
                }
            } catch (NumberFormatException e) {
                System.out.println(estilo("  Opción no válida.", "31"));
            }
        }
    }

    private void menuCuentaActiva(Scanner entrada, Console consola, String numeroCuenta) {
        while (true) {
            Cuenta cuentaActiva = buscarCuenta(numeroCuenta);
            if (cuentaActiva == null) {
                System.out.println(estilo("  La cuenta activa ya no se encuentra disponible.", "31"));
                return;
            }

            System.out.println("\n" + estilo("  ==================================================", "1;32"));
            System.out.printf(estilo("    CUENTA ACTIVA: %s  (%s - Saldo: %.2f)%n", "1;32"),
                    cuentaActiva.numero(), cuentaActiva.moneda(), cuentaActiva.saldo());
            System.out.println(estilo("  ==================================================", "1;32"));
            System.out.println("  " + estilo("1", "96") + "  Consultar movimientos");
            System.out.println("  " + estilo("2", "96") + "  Registrar depósito");
            System.out.println("  " + estilo("3", "96") + "  Registrar retiro");
            System.out.println("  " + estilo("4", "96") + "  Transferir entre cuentas");
            System.out.println("  " + estilo("5", "96") + "  Cambiar cuenta");
            System.out.println("  " + estilo("6", "96") + "  Conversión monetaria (Frankfurter API)");
            System.out.println("  " + estilo("7", "96") + "  Pagos con código QR");
            System.out.println("  " + estilo("8", "96") + "  Localizador de agencias");
            System.out.println("  " + estilo("9", "96") + "  Cerrar sesión");
            System.out.println("  " + estilo("0", "96") + "  Salir");

            String opcion = leerLinea(entrada, consola, "Opción: ");
            if (opcion == null || "0".equals(opcion.strip())) {
                cerrarSesionLocal();
                System.exit(0);
                return;
            }

            switch (opcion.strip()) {
                case "1" -> consultarMovimientos(cuentaActiva);
                case "2" -> registrarDeposito(entrada, consola, cuentaActiva);
                case "3" -> registrarRetiro(entrada, consola, cuentaActiva);
                case "4" -> transferir(entrada, consola, cuentaActiva);
                case "5" -> { return; } // Volver al listado de cuentas
                case "6" -> convertirMoneda(entrada, consola);
                case "7" -> menuPagosQr(entrada, consola, cuentaActiva);
                case "8" -> listarAgencias();
                case "9" -> {
                    cerrarSesionLocal();
                    System.out.println(estilo("  Sesión cerrada.", "32"));
                    System.exit(0);
                    return;
                }
                default -> System.out.println("Opción no válida.");
            }
        }
    }

    private Cuenta buscarCuenta(String numero) {
        return controlador.cuentas().stream()
                .filter(c -> c.numero().equals(numero))
                .findFirst()
                .orElse(null);
    }

    private void refrescarCuentasSeguro() {
        try {
            controlador.refrescarCuentas();
        } catch (Exception ignored) {}
    }

    private void cerrarSesionLocal() {
        try {
            controlador.cerrarSesion();
        } catch (java.io.IOException e) {
            System.out.println("Sesión cerrada localmente.");
        }
    }

    private void consultarMovimientos(Cuenta cuenta) {
        List<Movimiento> movimientos;
        try {
            movimientos = controlador.consultarMovimientos(cuenta.numero());
        } catch (java.io.IOException e) {
            System.out.println("No se pudieron consultar los movimientos. Revise la sesión y el servidor.");
            return;
        }
        if (movimientos.isEmpty()) {
            System.out.println("No hay movimientos registrados para esta cuenta.");
            return;
        }

        System.out.println("\n" + estilo("Movimientos de la cuenta " + cuenta.numero(), "1;96"));
        System.out.printf("%-12s %-8s %-18s %-12s %-12s %12s%n",
                "CUENTA", "N°", "FECHA", "TIPO", "ACCIÓN", "IMPORTE");
        for (Movimiento movimiento : movimientos) {
            String fecha = movimiento.fecha() == null ? "-" : movimiento.fecha().format(FORMATO_FECHA);
            String importe = movimiento.importe() == null ? "-" : movimiento.importe().toPlainString();
            System.out.printf("%-12s %-8d %-18s %-12s %-12s %12s%n",
                    movimiento.cuenta(), movimiento.numero(), fecha, movimiento.tipo(), movimiento.accion(), importe);
        }
    }

    private void registrarDeposito(Scanner entrada, Console consola, Cuenta cuenta) {
        String textoImporte = leerLinea(entrada, consola, "Importe a depositar: ");
        if (textoImporte == null) return;

        BigDecimal importe;
        try {
            importe = new BigDecimal(textoImporte.strip().replace(',', '.'));
        } catch (NumberFormatException e) {
            System.out.println("Importe inválido.");
            return;
        }
        if (importe.signum() <= 0 || importe.scale() > 2) {
            System.out.println("El importe debe ser positivo y tener hasta 2 decimales.");
            return;
        }

        try {
            boolean exito = controlador.registrarDeposito(cuenta.numero(), importe);
            if (exito) {
                System.out.println(estilo("  Depósito registrado exitosamente.", "32"));
                refrescarCuentasSeguro();
            } else {
                System.out.println(estilo("  No se pudo registrar el depósito.", "31"));
            }
        } catch (java.io.IOException e) {
            System.out.println("Sesión caducada o servicio no disponible. Inicie sesión nuevamente.");
        }
    }

    private void registrarRetiro(Scanner entrada, Console consola, Cuenta cuenta) {
        String textoImporte = leerLinea(entrada, consola, "Importe a retirar: ");
        if (textoImporte == null) return;

        BigDecimal importe;
        try {
            importe = new BigDecimal(textoImporte.strip().replace(',', '.'));
        } catch (NumberFormatException e) {
            System.out.println("Importe inválido.");
            return;
        }
        if (importe.signum() <= 0 || importe.scale() > 2) {
            System.out.println("El importe debe ser positivo y tener hasta 2 decimales.");
            return;
        }

        try {
            boolean exito = controlador.registrarRetiro(cuenta.numero(), importe);
            if (exito) {
                System.out.println(estilo("  Retiro registrado exitosamente.", "32"));
                refrescarCuentasSeguro();
            } else {
                System.out.println(estilo("  No se pudo registrar el retiro. Verifique saldo suficiente.", "31"));
            }
        } catch (java.io.IOException e) {
            System.out.println("Sesión caducada o servicio no disponible. Inicie sesión nuevamente.");
        }
    }

    private void transferir(Scanner entrada, Console consola, Cuenta cuentaOrigen) {
        // Filtrar cuentas destino elegibles: distinta de cuentaOrigen y con la misma moneda
        List<Cuenta> destinos = controlador.cuentas().stream()
                .filter(c -> !c.numero().equals(cuentaOrigen.numero()) && c.moneda().equals(cuentaOrigen.moneda()))
                .toList();

        if (destinos.isEmpty()) {
            System.out.println(estilo("  No existen otras cuentas en la misma moneda (" + cuentaOrigen.moneda() + ") para transferir.", "33"));
            return;
        }

        System.out.println("\n" + estilo("  Cuentas de destino disponibles (Misma moneda: " + cuentaOrigen.moneda() + "):", "1;96"));
        for (int i = 0; i < destinos.size(); i++) {
            Cuenta d = destinos.get(i);
            System.out.printf("  [%d] Cuenta: %s | Saldo: %.2f%n", i + 1, d.numero(), d.saldo());
        }

        String opDestino = leerLinea(entrada, consola, "Seleccione cuenta de destino [1-" + destinos.size() + "] (o Enter para cancelar): ");
        if (opDestino == null || opDestino.isBlank()) return;

        Cuenta cuentaDestino;
        try {
            int indice = Integer.parseInt(opDestino.strip());
            if (indice < 1 || indice > destinos.size()) {
                System.out.println("Selección de destino fuera de rango.");
                return;
            }
            cuentaDestino = destinos.get(indice - 1);
        } catch (NumberFormatException e) {
            System.out.println("Selección inválida.");
            return;
        }

        String textoImporte = leerLinea(entrada, consola, "Importe a transferir: ");
        if (textoImporte == null) return;

        BigDecimal importe;
        try {
            importe = new BigDecimal(textoImporte.strip().replace(',', '.'));
        } catch (NumberFormatException e) {
            System.out.println("Importe inválido.");
            return;
        }

        if (importe.signum() <= 0 || importe.scale() > 2) {
            System.out.println("El importe debe ser positivo y tener hasta 2 decimales.");
            return;
        }

        try {
            boolean exito = controlador.transferir(cuentaOrigen.numero(), cuentaDestino.numero(), importe);
            if (exito) {
                System.out.println(estilo("  Transferencia registrada: débito y crédito confirmados.", "32"));
                refrescarCuentasSeguro();
            } else {
                System.out.println(estilo("  Transferencia rechazada. Revise saldo e importe.", "31"));
            }
        } catch (java.io.IOException e) {
            System.out.println("No se confirmó el resultado. Reenvíe la misma solicitud.");
        }
    }

    private void convertirMoneda(Scanner entrada, Console consola) {
        String origen = leerLinea(entrada, consola, "Moneda origen (ej. USD): ");
        String destino = leerLinea(entrada, consola, "Moneda destino (ej. EUR): ");
        String montoTxt = leerLinea(entrada, consola, "Monto: ");
        if (origen == null || destino == null || montoTxt == null) return;
        try {
            var res = controlador.convertirMoneda(origen.strip(), destino.strip(), new BigDecimal(montoTxt.strip()));
            System.out.printf("  Tasa (%s): 1 %s = %s %s%n", res.fecha(), res.origen(), res.tasa(), res.destino());
            System.out.printf(estilo("  Resultado: %s %s = %s %s%n", "32"),
                    res.montoOriginal(), res.origen(), res.montoConvertido(), res.destino());
        } catch (Exception e) {
            System.out.println(estilo("  Error en conversión: " + e.getMessage(), "31"));
        }
    }

    private void menuPagosQr(Scanner entrada, Console consola, Cuenta cuentaOrigen) {
        try {
            var comercios = controlador.listarEstablecimientos();
            System.out.println("\n  --- Establecimientos afiliados QR ---");
            for (var c : comercios) {
                System.out.printf("  [%d] %s | Token QR: %s%n", c.idEstablecimiento(), c.nombre(), c.tokenQr());
            }
            System.out.println("  1) Pagar con QR   2) Ver historial QR   3) Anular pago QR   0) Volver");
            String op = leerLinea(entrada, consola, "Opción QR: ");
            if (op == null || "0".equals(op.strip())) return;
            switch (op.strip()) {
                case "1" -> {
                    String tokenQr = leerLinea(entrada, consola, "Token QR: ");
                    String importeTxt = leerLinea(entrada, consola, "Importe: ");
                    if (tokenQr == null || importeTxt == null) return;
                    var pago = controlador.pagarConQr(cuentaOrigen.numero(), tokenQr.strip(), new BigDecimal(importeTxt.strip()));
                    System.out.printf(estilo("  Pago QR confirmado [%s] a %s por %s %s%n", "32"),
                            pago.referencia(), pago.establecimiento(), pago.importe(), pago.moneda());
                    refrescarCuentasSeguro();
                }
                case "2" -> {
                    var pagos = controlador.listarPagosQr();
                    for (var p : pagos) {
                        System.out.printf("  %s | %s | %s %s | %s | %s%n",
                                p.referencia(), p.establecimiento(), p.importe(), p.moneda(), p.estado(), p.fecha());
                    }
                    if (pagos.isEmpty()) System.out.println("  Sin pagos QR registrados.");
                }
                case "3" -> {
                    String ref = leerLinea(entrada, consola, "Referencia a anular: ");
                    if (ref != null && controlador.anularPagoQr(ref.strip())) {
                        System.out.println(estilo("  Pago QR anulado.", "32"));
                        refrescarCuentasSeguro();
                    } else {
                        System.out.println(estilo("  No se pudo anular el pago QR.", "31"));
                    }
                }
                default -> System.out.println("Opción no válida.");
            }
        } catch (Exception e) {
            System.out.println(estilo("  Error en módulo QR: " + e.getMessage(), "31"));
        }
    }

    private void listarAgencias() {
        try {
            var agencias = controlador.listarAgencias();
            System.out.println("\n  --- Agencias EurekaBank Activas ---");
            for (var a : agencias) {
                System.out.printf("  [%s] %s (%s) - %s | Horario: %s | Coords: %s, %s%n",
                        a.codigo(), a.nombre(), a.ciudad(), a.direccion(), a.horario(), a.latitud(), a.longitud());
            }
        } catch (Exception e) {
            System.out.println(estilo("  Error al consultar agencias: " + e.getMessage(), "31"));
        }
    }

    private String leerLinea(Scanner entrada, Console consola, String mensaje) {
        if (consola != null) {
            return consola.readLine(estilo(mensaje, "96"));
        }
        System.out.print(mensaje);
        return entrada.hasNextLine() ? entrada.nextLine() : null;
    }

    private String estilo(String texto, String codigo) {
        return colores ? "\u001B[" + codigo + "m" + texto + REINICIO : texto;
    }
}
