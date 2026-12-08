using System.Globalization;
using ec.edu.monster.Controladores;
using ec.edu.monster.Modelos;
using ec.edu.monster.Servicios;

using var servicio = new EurekaSoapClient();
var controlador = new EurekaBankController(servicio);
Console.WriteLine("EurekaBank | Cliente de consola");

while (true)
{
    if (!controlador.SesionActiva)
    {
        Console.Write("Usuario (vacío para salir): ");
        var usuario = Console.ReadLine();
        if (string.IsNullOrWhiteSpace(usuario)) break;
        Console.Write("Contraseña: ");
        var contrasena = LeerContrasena();
        try
        {
            if (!await controlador.IniciarSesionAsync(usuario, contrasena))
            {
                Console.WriteLine("Credenciales inválidas.");
                continue;
            }
            Console.WriteLine("Sesión iniciada con éxito.");
        }
        catch (Exception error)
        {
            Console.WriteLine($"No se pudo iniciar sesión: {error.Message}");
            continue;
        }
    }

    if (controlador.Cuentas.Count == 0)
    {
        Console.WriteLine("No hay cuentas activas asignadas.");
        await controlador.CerrarSesionAsync();
        continue;
    }

    Console.WriteLine("\n==================================================");
    Console.WriteLine("  EUREKABANK  /  SELECCIÓN DE CUENTA PARA OPERAR");
    Console.WriteLine("==================================================");
    for (var i = 0; i < controlador.Cuentas.Count; i++)
    {
        var c = controlador.Cuentas[i];
        Console.WriteLine($"  [{i + 1}] {c.Etiqueta}");
    }
    Console.WriteLine("──────────────────────────────────────────────────");
    Console.WriteLine($"  [1-{controlador.Cuentas.Count}] Seleccionar cuenta activa");
    Console.WriteLine("  [C]   Cerrar sesión");
    Console.WriteLine("  [0]   Salir");
    Console.Write("Opción: ");

    var entrada = Console.ReadLine()?.Trim();
    if (string.IsNullOrEmpty(entrada) || entrada == "0")
    {
        await controlador.CerrarSesionAsync();
        break;
    }
    if (entrada.Equals("c", StringComparison.OrdinalIgnoreCase))
    {
        await controlador.CerrarSesionAsync();
        Console.WriteLine("Sesión cerrada.");
        continue;
    }

    if (!int.TryParse(entrada, out var indice) || indice < 1 || indice > controlador.Cuentas.Count)
    {
        Console.WriteLine("Opción no válida.");
        continue;
    }

    var numeroCuentaActiva = controlador.Cuentas[indice - 1].Numero;

    // Sub-menú para la cuenta activa seleccionada
    while (controlador.SesionActiva)
    {
        var cuentaActiva = controlador.Cuentas.FirstOrDefault(c => c.Numero == numeroCuentaActiva);
        if (cuentaActiva is null)
        {
            Console.WriteLine("La cuenta seleccionada ya no se encuentra disponible.");
            break;
        }

        Console.WriteLine("\n==================================================");
        Console.WriteLine($"  CUENTA ACTIVA: {cuentaActiva.Numero} ({cuentaActiva.NombreMoneda} - Saldo: {cuentaActiva.Simbolo} {cuentaActiva.SaldoFormateado})");
        Console.WriteLine("==================================================");
        Console.WriteLine("  1. Consultar movimientos");
        Console.WriteLine("  2. Registrar depósito");
        Console.WriteLine("  3. Registrar retiro");
        Console.WriteLine("  4. Transferir entre cuentas");
        Console.WriteLine("  5. Cambiar cuenta");
        Console.WriteLine("  6. Conversión monetaria (Frankfurter API)");
        Console.WriteLine("  7. Pagos con código QR");
        Console.WriteLine("  8. Localizador de agencias");
        Console.WriteLine("  9. Cerrar sesión");
        Console.WriteLine("  0. Salir");
        Console.Write("Opción: ");

        var opcion = Console.ReadLine()?.Trim();
        if (opcion == "0")
        {
            await controlador.CerrarSesionAsync();
            return;
        }

        if (opcion == "5")
        {
            // Volver al listado de selección de cuentas
            break;
        }

        if (opcion == "9")
        {
            await controlador.CerrarSesionAsync();
            Console.WriteLine("Sesión cerrada.");
            break;
        }

        switch (opcion)
        {
            case "1":
                try
                {
                    await controlador.ConsultarMovimientosAsync(cuentaActiva.Numero);
                    MostrarMovimientos(controlador);
                }
                catch (Exception error) { Console.WriteLine($"Error al consultar movimientos: {error.Message}"); }
                break;

            case "2":
                Console.Write("Importe a depositar: ");
                if (!decimal.TryParse(Console.ReadLine(), NumberStyles.Number, CultureInfo.CurrentCulture, out var importe)
                    || decimal.Round(importe, 2) != importe || importe <= 0)
                {
                    Console.WriteLine("Ingrese un importe positivo con hasta dos decimales.");
                    break;
                }
                try
                {
                    var registrado = await controlador.RegistrarDepositoAsync(cuentaActiva.Numero, importe);
                    if (registrado)
                    {
                        Console.WriteLine("Depósito registrado con éxito.");
                        await RecargarCuentasSeguroAsync(controlador);
                    }
                    else
                    {
                        Console.WriteLine("No se pudo registrar el depósito.");
                    }
                }
                catch (Exception error) { Console.WriteLine($"Error al registrar el depósito: {error.Message}"); }
                break;

            case "3":
                Console.Write("Importe a retirar: ");
                if (!decimal.TryParse(Console.ReadLine(), NumberStyles.Number, CultureInfo.CurrentCulture, out var importeRetiro)
                    || decimal.Round(importeRetiro, 2) != importeRetiro || importeRetiro <= 0)
                {
                    Console.WriteLine("Ingrese un importe positivo con hasta dos decimales.");
                    break;
                }
                try
                {
                    var registrado = await controlador.RegistrarRetiroAsync(cuentaActiva.Numero, importeRetiro);
                    if (registrado)
                    {
                        Console.WriteLine("Retiro registrado exitosamente.");
                        await RecargarCuentasSeguroAsync(controlador);
                    }
                    else
                    {
                        Console.WriteLine("No se pudo registrar el retiro. Verifique saldo suficiente.");
                    }
                }
                catch (Exception error) { Console.WriteLine($"Error al registrar el retiro: {error.Message}"); }
                break;

            case "4":
                var destinosElegibles = controlador.Cuentas
                    .Where(c => c.Numero != cuentaActiva.Numero && c.Moneda == cuentaActiva.Moneda)
                    .ToList();

                if (destinosElegibles.Count == 0)
                {
                    Console.WriteLine($"No existen otras cuentas en la misma moneda ({cuentaActiva.NombreMoneda}) para transferir.");
                    break;
                }

                Console.WriteLine($"\nCuentas de destino disponibles (Misma moneda: {cuentaActiva.NombreMoneda}):");
                for (var i = 0; i < destinosElegibles.Count; i++)
                {
                    Console.WriteLine($"  [{i + 1}] {destinosElegibles[i].Etiqueta}");
                }

                Console.Write($"Seleccione cuenta destino [1-{destinosElegibles.Count}] (o Enter para cancelar): ");
                var selDestinoTexto = Console.ReadLine()?.Trim();
                if (string.IsNullOrEmpty(selDestinoTexto)) break;

                if (!int.TryParse(selDestinoTexto, out var selDestino) || selDestino < 1 || selDestino > destinosElegibles.Count)
                {
                    Console.WriteLine("Selección de destino inválida.");
                    break;
                }

                var destinoSeleccionado = destinosElegibles[selDestino - 1].Numero;

                Console.Write("Importe a transferir: ");
                if (!decimal.TryParse(Console.ReadLine(), NumberStyles.Number, CultureInfo.CurrentCulture, out var importeTransferencia)
                    || importeTransferencia <= 0 || decimal.Round(importeTransferencia, 2) != importeTransferencia)
                {
                    Console.WriteLine("Ingrese un importe positivo con hasta dos decimales.");
                    break;
                }

                try
                {
                    var transferido = await controlador.TransferirAsync(cuentaActiva.Numero, destinoSeleccionado, importeTransferencia);
                    if (transferido)
                    {
                        Console.WriteLine("Transferencia registrada: débito y crédito confirmados.");
                        await RecargarCuentasSeguroAsync(controlador);
                    }
                    else
                    {
                        Console.WriteLine("Transferencia rechazada. Revise saldo e importe.");
                    }
                }
                catch (Exception error) { Console.WriteLine($"Error en transferencia: {error.Message}"); }
                break;

            case "6":
                try
                {
                    Console.Write("Moneda origen (ej. USD): ");
                    var orig = Console.ReadLine()?.Trim() ?? "USD";
                    Console.Write("Moneda destino (ej. EUR): ");
                    var dest = Console.ReadLine()?.Trim() ?? "EUR";
                    Console.Write("Monto: ");
                    if (!decimal.TryParse(Console.ReadLine(), System.Globalization.NumberStyles.Number, System.Globalization.CultureInfo.InvariantCulture, out var monto))
                    {
                        Console.WriteLine("Monto inválido.");
                        break;
                    }
                    var tc = await controlador.ConvertirMonedaAsync(orig, dest, monto);
                    Console.WriteLine($"  Tasa ({tc.Fecha}): 1 {tc.Origen} = {tc.Tasa} {tc.Destino}");
                    Console.WriteLine($"  Resultado: {tc.MontoOriginal:N2} {tc.Origen} = {tc.MontoConvertido:N2} {tc.Destino}");
                }
                catch (Exception error) { Console.WriteLine($"Error en conversión: {error.Message}"); }
                break;

            case "7":
                try
                {
                    var comercios = await controlador.ListarEstablecimientosAsync();
                    Console.WriteLine("\n  --- Establecimientos afiliados QR ---");
                    foreach (var c in comercios)
                        Console.WriteLine($"  [{c.IdEstablecimiento}] {c.Nombre} | Token QR: {c.TokenQr}");
                    Console.WriteLine("  1) Pagar con QR   2) Historial QR   3) Anular pago QR   0) Volver");
                    Console.Write("Opción QR: ");
                    var opQr = Console.ReadLine()?.Trim();
                    if (opQr == "1")
                    {
                        Console.Write("Token QR: ");
                        var tok = Console.ReadLine()?.Trim() ?? "";
                        Console.Write("Importe: ");
                        if (!decimal.TryParse(Console.ReadLine(), System.Globalization.NumberStyles.Number, System.Globalization.CultureInfo.InvariantCulture, out var impQr))
                        {
                            Console.WriteLine("Importe inválido.");
                            break;
                        }
                        var pago = await controlador.PagarConQrAsync(cuentaActiva.Numero, tok, impQr);
                        Console.WriteLine($"  Pago QR confirmado [{pago.Referencia}] a {pago.Establecimiento} por {pago.Importe:N2} {pago.Moneda}");
                        await RecargarCuentasSeguroAsync(controlador);
                    }
                    else if (opQr == "2")
                    {
                        var pagos = await controlador.ListarPagosQrAsync();
                        foreach (var p in pagos)
                            Console.WriteLine($"  {p.Referencia} | {p.Establecimiento} | {p.Importe:N2} {p.Moneda} | {p.Estado} | {p.Fecha}");
                        if (pagos.Count == 0) Console.WriteLine("  Sin pagos QR registrados.");
                    }
                    else if (opQr == "3")
                    {
                        Console.Write("Referencia a anular: ");
                        var refQr = Console.ReadLine()?.Trim() ?? "";
                        if (await controlador.AnularPagoQrAsync(refQr))
                        {
                            Console.WriteLine("  Pago QR anulado.");
                            await RecargarCuentasSeguroAsync(controlador);
                        }
                        else Console.WriteLine("  No se pudo anular el pago QR.");
                    }
                }
                catch (Exception error) { Console.WriteLine($"Error en módulo QR: {error.Message}"); }
                break;

            case "8":
                try
                {
                    var agencias = await controlador.ListarAgenciasAsync();
                    Console.WriteLine("\n  --- Agencias EurekaBank Activas ---");
                    foreach (var a in agencias)
                        Console.WriteLine($"  [{a.Codigo}] {a.Nombre} ({a.Ciudad}) - {a.Direccion} | Horario: {a.Horario} | Coords: {a.Latitud}, {a.Longitud}");
                }
                catch (Exception error) { Console.WriteLine($"Error al consultar agencias: {error.Message}"); }
                break;

            default:
                Console.WriteLine("Opción inválida.");
                break;
        }
    }
}

static async Task RecargarCuentasSeguroAsync(EurekaBankController controlador)
{
    try
    {
        await controlador.RecargarCuentasAsync();
    }
    catch { /* Ignore */ }
}

static void MostrarMovimientos(EurekaBankController controlador)
{
    Console.WriteLine("Cuenta       Fecha       Tipo                 Acción   Importe");
    foreach (var movimiento in controlador.Movimientos)
        Console.WriteLine($"{movimiento.Cuenta,-12} {movimiento.Fecha:yyyy-MM-dd} {movimiento.Tipo,-20} {movimiento.Accion,-8} {movimiento.Importe,10:N2}");
    Console.WriteLine($"Saldo calculado: {controlador.Saldo:N2}");
}

static string LeerContrasena()
{
    if (Console.IsInputRedirected) return Console.ReadLine() ?? string.Empty;
    var caracteres = new List<char>();
    while (true)
    {
        var tecla = Console.ReadKey(intercept: true);
        if (tecla.Key == ConsoleKey.Enter) break;
        if (tecla.Key == ConsoleKey.Backspace && caracteres.Count > 0) caracteres.RemoveAt(caracteres.Count - 1);
        else if (!char.IsControl(tecla.KeyChar)) caracteres.Add(tecla.KeyChar);
    }
    Console.WriteLine();
    var contrasena = new string(caracteres.ToArray());
    caracteres.Clear();
    return contrasena;
}
