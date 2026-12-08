package ec.edu.monster.vista;

import ec.edu.monster.controlador.ControladorConsola;
import ec.edu.monster.modelo.Cuenta;
import ec.edu.monster.modelo.Movimiento;
import java.io.Console;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Scanner;

public final class ConsolaVista {
    private final ControladorConsola controlador;

    public ConsolaVista(ControladorConsola controlador) { this.controlador = controlador; }

    public void iniciar() {
        try (Scanner entrada = new Scanner(System.in)) {
            Console consola = System.console();
            if (!autenticar(entrada, consola)) return;
            buclePrincipal(entrada, consola);
        }
    }

    private boolean autenticar(Scanner entrada, Console consola) {
        String usuario = leer(entrada, consola, "Usuario: ").strip();
        char[] clave = consola == null ? leer(entrada, null, "Contraseña: ").toCharArray() : consola.readPassword("Contraseña: ");
        if (clave == null) return false;
        try {
            if (controlador.iniciarSesion(usuario, new String(clave))) return true;
            System.out.println("Credenciales incorrectas o cuenta sin asociación habilitada.");
            return false;
        } catch (IOException | InterruptedException e) {
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            System.out.println("No se pudo comunicar con EurekaBank: " + e.getMessage());
            return false;
        } finally { Arrays.fill(clave, '\0'); }
    }

    private void buclePrincipal(Scanner entrada, Console consola) {
        while (controlador.estaAutenticado()) {
            List<Cuenta> cuentas = controlador.cuentas();
            if (cuentas.isEmpty()) {
                System.out.println("\nNo hay cuentas activas asignadas a este usuario.");
                return;
            }

            System.out.println("\n==================================================");
            System.out.println("  EUREKABANK  |  Bienvenido/a, " + controlador.usuarioActual());
            System.out.println("  SELECCIÓN DE CUENTA PARA OPERAR");
            System.out.println("==================================================");
            for (int i = 0; i < cuentas.size(); i++) {
                Cuenta c = cuentas.get(i);
                System.out.printf("  [%d] %s%n", i + 1, c.toString());
            }
            System.out.println("──────────────────────────────────────────────────");
            System.out.println("  [1-" + cuentas.size() + "] Seleccionar cuenta activa");
            System.out.println("  [C]   Cerrar sesión");
            System.out.println("  [0]   Salir");

            String entradaOpcion = leer(entrada, consola, "Opción: ").strip();
            if ("0".equals(entradaOpcion)) {
                cerrarSesionSegura();
                return;
            }
            if ("c".equalsIgnoreCase(entradaOpcion)) {
                cerrarSesionSegura();
                System.out.println("Sesión cerrada.");
                return;
            }

            try {
                int indice = Integer.parseInt(entradaOpcion);
                if (indice >= 1 && indice <= cuentas.size()) {
                    menuCuentaActiva(entrada, consola, cuentas.get(indice - 1).numero());
                } else {
                    System.out.println("Seleccione un número de cuenta válido.");
                }
            } catch (NumberFormatException e) {
                System.out.println("Opción no válida.");
            }
        }
    }

    private void menuCuentaActiva(Scanner entrada, Console consola, String numeroCuenta) {
        while (controlador.estaAutenticado()) {
            Cuenta cuentaActiva = buscarCuenta(numeroCuenta);
            if (cuentaActiva == null) {
                System.out.println("La cuenta seleccionada ya no se encuentra disponible.");
                return;
            }

            System.out.println("\n==================================================");
            System.out.printf("  CUENTA ACTIVA: %s  (%s - Saldo: %s %s)%n",
                    cuentaActiva.numero(), cuentaActiva.nombreMoneda(), cuentaActiva.simbolo(), cuentaActiva.saldoFormateado());
            System.out.println("==================================================");
            System.out.println("1. Consultar movimientos");
            System.out.println("2. Registrar depósito");
            System.out.println("3. Registrar retiro");
            System.out.println("4. Transferir");
            System.out.println("5. Cambiar cuenta");
            System.out.println("6. Conversión monetaria (Frankfurter API)");
            System.out.println("7. Pagos con código QR");
            System.out.println("8. Localizador de agencias");
            System.out.println("9. Cerrar sesión");
            System.out.println("0. Salir");

            String opcion = leer(entrada, consola, "Opción: ").strip();
            if ("0".equals(opcion)) {
                cerrarSesionSegura();
                System.exit(0);
                return;
            }

            switch (opcion) {
                case "1" -> consultar(cuentaActiva);
                case "2" -> depositar(entrada, consola, cuentaActiva);
                case "3" -> retirar(entrada, consola, cuentaActiva);
                case "4" -> transferir(entrada, consola, cuentaActiva);
                case "5" -> { return; } // Volver al listado de cuentas
                case "6" -> convertirMoneda(entrada, consola);
                case "7" -> menuPagosQr(entrada, consola, cuentaActiva);
                case "8" -> listarAgencias();
                case "9" -> {
                    cerrarSesionSegura();
                    System.out.println("Sesión cerrada.");
                    System.exit(0);
                    return;
                }
                default -> System.out.println("Seleccione una opción válida.");
            }
        }
    }

    private void convertirMoneda(Scanner entrada, Console consola) {
        String origen = leer(entrada, consola, "Moneda origen (ej. USD): ");
        String destino = leer(entrada, consola, "Moneda destino (ej. EUR): ");
        String montoTxt = leer(entrada, consola, "Monto: ");
        if (origen == null || destino == null || montoTxt == null) return;
        try {
            var res = controlador.convertirMoneda(origen.strip(), destino.strip(), new BigDecimal(montoTxt.strip()));
            System.out.printf("  Tasa (%s): 1 %s = %s %s%n", res.fecha(), res.origen(), res.tasa(), res.destino());
            System.out.printf("  Resultado: %s %s = %s %s%n",
                    res.montoOriginal(), res.origen(), res.montoConvertido(), res.destino());
        } catch (Exception e) {
            System.out.println("Error en conversión: " + e.getMessage());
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
            String op = leer(entrada, consola, "Opción QR: ");
            if (op == null || "0".equals(op.strip())) return;
            switch (op.strip()) {
                case "1" -> {
                    String tokenQr = leer(entrada, consola, "Token QR: ");
                    String importeTxt = leer(entrada, consola, "Importe: ");
                    if (tokenQr == null || importeTxt == null) return;
                    var pago = controlador.pagarConQr(cuentaOrigen.numero(), tokenQr.strip(), new BigDecimal(importeTxt.strip()));
                    System.out.printf("  Pago QR confirmado [%s] a %s por %s %s%n",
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
                    String ref = leer(entrada, consola, "Referencia a anular: ");
                    if (ref != null && controlador.anularPagoQr(ref.strip())) {
                        System.out.println("  Pago QR anulado.");
                        refrescarCuentasSeguro();
                    } else {
                        System.out.println("  No se pudo anular el pago QR.");
                    }
                }
                default -> System.out.println("Opción no válida.");
            }
        } catch (Exception e) {
            System.out.println("Error en módulo QR: " + e.getMessage());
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
            System.out.println("Error al consultar agencias: " + e.getMessage());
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

    private void cerrarSesionSegura() {
        try {
            controlador.cerrarSesion();
        } catch (IOException | InterruptedException e) {
            fallo(e);
        }
    }

    private void consultar(Cuenta cuenta) {
        try {
            List<Movimiento> movimientos = controlador.consultarMovimientos(cuenta.numero());
            if (movimientos.isEmpty()) {
                System.out.println("No hay movimientos para esa cuenta.");
                return;
            }
            System.out.printf("%-8s %-8s %-12s %-24s %-10s %12s%n", "NÚMERO", "CUENTA", "FECHA", "TIPO", "ACCIÓN", "IMPORTE");
            for (Movimiento m : movimientos) {
                System.out.printf("%-8d %-8s %-12s %-24s %-10s %12s%n", m.numero(), m.cuenta(), m.fecha(), m.tipo(), m.accion(), m.importe());
            }
        } catch (IOException | InterruptedException e) { fallo(e); }
    }

    private void depositar(Scanner entrada, Console consola, Cuenta cuenta) {
        BigDecimal importe;
        try {
            importe = new BigDecimal(leer(entrada, consola, "Importe a depositar: ").strip().replace(',', '.'));
        } catch (NumberFormatException e) {
            System.out.println("Ingrese un importe decimal válido.");
            return;
        }
        if (importe.signum() <= 0 || importe.scale() > 2) {
            System.out.println("El importe debe ser positivo y tener hasta dos decimales.");
            return;
        }
        try {
            boolean exito = controlador.depositar(cuenta.numero(), importe);
            if (exito) {
                System.out.println("Depósito registrado con éxito.");
                refrescarCuentasSeguro();
            } else {
                System.out.println("No se pudo registrar el depósito.");
            }
        } catch (IOException | InterruptedException e) { fallo(e); }
    }

    private void retirar(Scanner entrada, Console consola, Cuenta cuenta) {
        BigDecimal importe;
        try {
            importe = new BigDecimal(leer(entrada, consola, "Importe a retirar: ").strip().replace(',', '.'));
        } catch (NumberFormatException e) {
            System.out.println("Ingrese un importe decimal válido.");
            return;
        }
        if (importe.signum() <= 0 || importe.scale() > 2) {
            System.out.println("El importe debe ser positivo y tener hasta dos decimales.");
            return;
        }
        try {
            boolean exito = controlador.retirar(cuenta.numero(), importe);
            if (exito) {
                System.out.println("Retiro registrado con éxito.");
                refrescarCuentasSeguro();
            } else {
                System.out.println("No se pudo registrar el retiro. Verifique saldo suficiente.");
            }
        } catch (IOException | InterruptedException e) { fallo(e); }
    }

    private void transferir(Scanner entrada, Console consola, Cuenta cuentaOrigen) {
        List<Cuenta> disponibles = controlador.cuentas().stream()
                .filter(c -> !c.numero().equals(cuentaOrigen.numero()) && c.moneda().equals(cuentaOrigen.moneda()))
                .toList();
        if (disponibles.isEmpty()) {
            System.out.println("No hay otra cuenta activa en la misma moneda (" + cuentaOrigen.nombreMoneda() + ").");
            return;
        }

        System.out.println("\nCuentas de destino disponibles (Misma moneda: " + cuentaOrigen.nombreMoneda() + "):");
        for (int i = 0; i < disponibles.size(); i++) {
            System.out.println("  [" + (i + 1) + "] " + disponibles.get(i).toString());
        }

        String opDestino = leer(entrada, consola, "Seleccione cuenta de destino [1-" + disponibles.size() + "] (o Enter para cancelar): ").strip();
        if (opDestino.isBlank()) return;

        Cuenta cuentaDestino;
        try {
            int sel = Integer.parseInt(opDestino);
            if (sel < 1 || sel > disponibles.size()) {
                System.out.println("Selección fuera de rango.");
                return;
            }
            cuentaDestino = disponibles.get(sel - 1);
        } catch (NumberFormatException e) {
            System.out.println("Selección inválida.");
            return;
        }

        BigDecimal importe;
        try {
            importe = new BigDecimal(leer(entrada, consola, "Importe a transferir: ").strip().replace(',', '.'));
        } catch (NumberFormatException e) {
            System.out.println("Ingrese un importe decimal válido.");
            return;
        }
        if (importe.signum() <= 0 || importe.scale() > 2) {
            System.out.println("El importe debe ser positivo con hasta dos decimales.");
            return;
        }

        String clave = java.util.UUID.randomUUID().toString();
        try {
            boolean exito = controlador.transferir(cuentaOrigen.numero(), cuentaDestino.numero(), importe, clave);
            if (exito) {
                System.out.println("Transferencia registrada: débito y crédito confirmados.");
                refrescarCuentasSeguro();
            } else {
                System.out.println("Transferencia rechazada. Revise saldo e importe.");
            }
        } catch (IOException | InterruptedException e) { fallo(e); }
    }

    private String leer(Scanner entrada, Console consola, String prompt) {
        if (consola != null) { String valor = consola.readLine(prompt); return valor == null ? "" : valor; }
        System.out.print(prompt);
        return entrada.hasNextLine() ? entrada.nextLine() : "";
    }

    private void fallo(Exception e) {
        if (e instanceof InterruptedException) Thread.currentThread().interrupt();
        System.out.println("No se pudo completar la solicitud: " + e.getMessage());
    }
}
