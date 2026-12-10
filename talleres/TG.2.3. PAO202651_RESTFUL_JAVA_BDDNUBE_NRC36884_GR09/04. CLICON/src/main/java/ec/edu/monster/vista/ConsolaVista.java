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
    // Paleta EurekaBank (morado), igual que los demás clientes de consola.
    private static final String M = "\u001b[1;95m", MC = "\u001b[95m", R = "\u001b[0m";
    private final ControladorConsola controlador;

    public ConsolaVista(ControladorConsola controlador) { this.controlador = controlador; }

    /** La consola clásica de Windows muestra los códigos de color como texto; un "cmd /c" vacío activa el modo VT. */
    private static void activarColores() {
        if (System.console() == null || !System.getProperty("os.name", "").startsWith("Windows")) return;
        try {
            new ProcessBuilder("cmd", "/c", "").inheritIO().start().waitFor();
        } catch (java.io.IOException e) {
            // Sin cmd los colores pueden verse como texto, pero la consola sigue funcionando.
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    public void iniciar() {
        activarColores();
        try (Scanner entrada = new Scanner(System.in)) {
            Console consola = System.console();
            System.out.println(M + "  ╭────────────────────────────────────────────────╮" + R);
            System.out.println(M + "  │  EUREKABANK  ·  Banca digital                  │" + R);
            System.out.println(M + "  ╰────────────────────────────────────────────────╯" + R);
            if (!autenticar(entrada, consola)) return;
            buclePrincipal(entrada, consola);
        }
    }

    private boolean autenticar(Scanner entrada, Console consola) {
        while (consola != null || entrada.hasNextLine()) {
            String usuario = leer(entrada, consola, "Usuario: ").strip();
            char[] clave = consola == null ? leer(entrada, null, "Contraseña: ").toCharArray() : consola.readPassword("Contraseña: ");
            if (clave == null) return false;
            try {
                if (usuario.isEmpty() || clave.length == 0) {
                    System.out.println("Ingrese usuario y contraseña.");
                    continue;
                }
                if (controlador.iniciarSesion(usuario, new String(clave))) return true;
                System.out.println("Usuario o contraseña incorrectos.");
            } catch (IOException | InterruptedException e) {
                if (e instanceof InterruptedException) { Thread.currentThread().interrupt(); return false; }
                System.out.println("No se pudo conectar con el servidor. Verifique que esté en ejecución.");
            } finally { Arrays.fill(clave, '\0'); }
        }
        return false;
    }

    private void buclePrincipal(Scanner entrada, Console consola) {
        while (controlador.estaAutenticado()) {
            List<Cuenta> cuentas = controlador.cuentas();
            if (cuentas.isEmpty()) {
                System.out.println("\nNo hay cuentas activas asignadas a este usuario.");
                return;
            }

            System.out.println("\n" + M + "==================================================" + R);
            System.out.println(M + "  EUREKABANK  |  Bienvenido/a, " + controlador.usuarioActual() + R);
            System.out.println(M + "  SELECCIÓN DE CUENTA PARA OPERAR" + R);
            System.out.println(M + "==================================================" + R);
            for (int i = 0; i < cuentas.size(); i++) {
                Cuenta c = cuentas.get(i);
                System.out.printf("  " + MC + "[%d]" + R + " %s%n", i + 1, c.toString());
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

            System.out.println("\n" + M + "==================================================" + R);
            System.out.printf(M + "  CUENTA ACTIVA:" + R + " %s  (%s - Saldo: %s %s)%n",
                    cuentaActiva.numero(), cuentaActiva.nombreMoneda(), cuentaActiva.simbolo(), cuentaActiva.saldoFormateado());
            System.out.println(M + "==================================================" + R);
            System.out.println("  " + MC + "1." + R + " Consultar movimientos");
            System.out.println("  " + MC + "2." + R + " Registrar depósito");
            System.out.println("  " + MC + "3." + R + " Registrar retiro");
            System.out.println("  " + MC + "4." + R + " Transferir");
            System.out.println("  " + MC + "5." + R + " Cambiar cuenta");
            System.out.println("  " + MC + "6." + R + " Cerrar sesión");
            System.out.println("  " + MC + "0." + R + " Salir");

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
                case "6" -> {
                    cerrarSesionSegura();
                    System.out.println("Sesión cerrada.");
                    System.exit(0);
                    return;
                }
                default -> System.out.println("Seleccione una opción válida.");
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
            System.out.printf("%-8s %-8s %-12s %-24s %-10s %12s  %-11s%n", "NÚMERO", "CUENTA", "FECHA", "TIPO", "ACCIÓN", "IMPORTE", "RELACIONADA");
            for (Movimiento m : movimientos) {
                System.out.printf("%-8d %-8s %-12s %-24s %-10s %12s  %-11s%n", m.numero(), m.cuenta(), m.fecha(), m.tipo(), m.accion(), m.importe(),
                        m.cuentaReferencia() == null || m.cuentaReferencia().isBlank() ? "-" : m.cuentaReferencia());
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
        // El destino se escribe a mano (puede ser de otro cliente); las cuentas propias de la misma moneda solo se muestran como ayuda.
        List<Cuenta> propias = controlador.cuentas().stream()
                .filter(c -> !c.numero().equals(cuentaOrigen.numero()) && c.moneda().equals(cuentaOrigen.moneda()))
                .toList();
        if (!propias.isEmpty()) {
            System.out.println("\nTus otras cuentas en la misma moneda (" + cuentaOrigen.nombreMoneda() + "):");
            for (Cuenta c : propias) System.out.println("  - " + c);
        }

        String destino = leer(entrada, consola, "Número de la cuenta de destino, 8 dígitos (Enter para cancelar): ").strip();
        if (destino.isBlank()) return;
        if (!destino.matches("[0-9]{8}") || destino.equals(cuentaOrigen.numero())) {
            System.out.println("La cuenta de destino debe tener 8 dígitos y ser distinta de la de origen.");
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
            boolean exito = controlador.transferir(cuentaOrigen.numero(), destino, importe, clave);
            if (exito) {
                System.out.println("Transferencia registrada: débito y crédito confirmados.");
                refrescarCuentasSeguro();
            } else {
                System.out.println("Transferencia rechazada. Verifique que la cuenta de destino exista, esté activa, sea de la misma moneda y que tenga saldo suficiente.");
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
