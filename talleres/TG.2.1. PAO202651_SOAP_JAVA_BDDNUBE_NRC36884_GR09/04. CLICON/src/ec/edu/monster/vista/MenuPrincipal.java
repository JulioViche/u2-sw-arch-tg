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
            System.out.println(estilo("  ╭────────────────────────────────────────────────╮", "1;95"));
            System.out.println(estilo("  │  EUREKABANK  ·  Banca digital                  │", "1;95"));
            System.out.println(estilo("  ╰────────────────────────────────────────────────╯", "1;95"));
            if (!autenticar(entrada, consola)) {
                return;
            }
            buclePrincipal(entrada, consola);
        } catch (WebServiceException e) {
            System.err.println("No se pudo comunicar con EurekaBank: " + e.getMessage());
        }
    }

    private boolean autenticar(Scanner entrada, Console consola) {
        while (true) {
            String usuario = leerLinea(entrada, consola, "Usuario: ");
            if (usuario == null) {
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
                if (usuario.isBlank() || contrasena.length == 0) {
                    System.out.println(estilo("  Ingrese usuario y contraseña.", "33"));
                    continue;
                }
                String token = login.iniciarSesion(usuario.strip(), new String(contrasena));
                if (token != null && !token.isBlank()) {
                    controlador.iniciarSesion(token);
                    System.out.println(estilo("  Sesión iniciada con éxito.", "32"));
                    return true;
                }
                System.out.println(estilo("  Usuario o contraseña incorrectos.", "31"));
            } catch (java.io.IOException e) {
                System.out.println(estilo("  No se pudo conectar con el servidor. Verifique que esté en ejecución.", "31"));
            } finally {
                Arrays.fill(contrasena, '\0');
            }
        }
    }

    private void buclePrincipal(Scanner entrada, Console consola) {
        while (true) {
            List<Cuenta> cuentas = controlador.cuentas();
            if (cuentas.isEmpty()) {
                System.out.println(estilo("\n  No hay cuentas activas asignadas a este usuario.", "33"));
                return;
            }

            System.out.println("\n" + estilo("  ==================================================", "1;95"));
            System.out.println(estilo("    EUREKABANK  /  SELECCIÓN DE CUENTA PARA OPERAR", "1;95"));
            System.out.println(estilo("  ==================================================", "1;95"));
            for (int i = 0; i < cuentas.size(); i++) {
                Cuenta c = cuentas.get(i);
                System.out.printf("  [%d] Cuenta: %s | Moneda: %-8s | Saldo: %12.2f%n",
                        i + 1, c.numero(), c.moneda(), c.saldo());
            }
            System.out.println(estilo("  ──────────────────────────────────────────────────", "35"));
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

            System.out.println("\n" + estilo("  ==================================================", "1;95"));
            System.out.printf(estilo("    CUENTA ACTIVA: %s  (%s - Saldo: %.2f)%n", "1;95"),
                    cuentaActiva.numero(), cuentaActiva.moneda(), cuentaActiva.saldo());
            System.out.println(estilo("  ==================================================", "1;95"));
            System.out.println("  " + estilo("1", "95") + "  Consultar movimientos");
            System.out.println("  " + estilo("2", "95") + "  Registrar depósito");
            System.out.println("  " + estilo("3", "95") + "  Registrar retiro");
            System.out.println("  " + estilo("4", "95") + "  Transferir entre cuentas");
            System.out.println("  " + estilo("5", "95") + "  Cambiar cuenta");
            System.out.println("  " + estilo("6", "95") + "  Cerrar sesión");
            System.out.println("  " + estilo("0", "95") + "  Salir");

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
                case "6" -> {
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

        System.out.println("\n" + estilo("Movimientos de la cuenta " + cuenta.numero(), "1;95"));
        System.out.printf("%-12s %-8s %-18s %-14s %-12s %12s  %-10s%n",
                "CUENTA", "N°", "FECHA", "TIPO", "ACCIÓN", "IMPORTE", "RELACIONADA");
        for (Movimiento movimiento : movimientos) {
            String fecha = movimiento.fecha() == null ? "-" : movimiento.fecha().format(FORMATO_FECHA);
            String importe = movimiento.importe() == null ? "-" : movimiento.importe().toPlainString();
            String relacionada = movimiento.cuentaReferencia() == null || movimiento.cuentaReferencia().isBlank() ? "-" : movimiento.cuentaReferencia();
            System.out.printf("%-12s %-8d %-18s %-14s %-12s %12s  %-10s%n",
                    movimiento.cuenta(), movimiento.numero(), fecha, movimiento.tipo(), movimiento.accion(), importe, relacionada);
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
        // El destino se escribe a mano (puede ser de otro cliente); las cuentas propias de la misma moneda solo se muestran como ayuda.
        List<Cuenta> propias = controlador.cuentas().stream()
                .filter(c -> !c.numero().equals(cuentaOrigen.numero()) && c.moneda().equals(cuentaOrigen.moneda()))
                .toList();
        if (!propias.isEmpty()) {
            System.out.println("\n" + estilo("  Tus otras cuentas en la misma moneda (" + cuentaOrigen.moneda() + "):", "1;95"));
            for (Cuenta d : propias) System.out.printf("  - %s | Saldo: %.2f%n", d.numero(), d.saldo());
        }

        String destino = leerLinea(entrada, consola, "Número de la cuenta de destino, 8 dígitos (Enter para cancelar): ");
        if (destino == null || destino.isBlank()) return;
        destino = destino.strip();
        if (!destino.matches("[0-9]{8}") || destino.equals(cuentaOrigen.numero())) {
            System.out.println("La cuenta de destino debe tener 8 dígitos y ser distinta de la de origen.");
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
            boolean exito = controlador.transferir(cuentaOrigen.numero(), destino, importe);
            if (exito) {
                System.out.println(estilo("  Transferencia registrada: débito y crédito confirmados.", "32"));
                refrescarCuentasSeguro();
            } else {
                System.out.println(estilo("  Transferencia rechazada. Verifique que la cuenta de destino exista, esté activa, sea de la misma moneda y que tenga saldo suficiente.", "31"));
            }
        } catch (java.io.IOException e) {
            System.out.println("No se confirmó el resultado. Reenvíe la misma solicitud.");
        }
    }

    private String leerLinea(Scanner entrada, Console consola, String mensaje) {
        if (consola != null) {
            return consola.readLine(estilo(mensaje, "95"));
        }
        System.out.print(mensaje);
        return entrada.hasNextLine() ? entrada.nextLine() : null;
    }

    private String estilo(String texto, String codigo) {
        return colores ? "\u001B[" + codigo + "m" + texto + REINICIO : texto;
    }
}
