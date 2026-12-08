using System.Globalization;
using EurekaBank.Cliente.Controladores;
using EurekaBank.Cliente.Modelos;

namespace EurekaBank.ClienteConsola.Vistas;

public sealed class MenuPrincipal(EurekaBankController controlador)
{
    public async Task EjecutarAsync()
    {
        Console.WriteLine("EurekaBank | Cliente de consola");
        while (true)
        {
            if (!controlador.SesionActiva && !await IniciarSesionAsync())
            {
                return;
            }

            if (controlador.Cuentas.Count == 0)
            {
                Console.WriteLine("No tiene cuentas activas asignadas.");
                await controlador.CerrarSesionAsync();
                continue;
            }

            Console.WriteLine("\n==================================================");
            Console.WriteLine($"  EUREKABANK  |  Sesión: {controlador.UsuarioActivo}");
            Console.WriteLine("  SELECCIÓN DE CUENTA PARA OPERAR");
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
                return;
            }
            if (entrada.Equals("c", StringComparison.OrdinalIgnoreCase))
            {
                await controlador.CerrarSesionAsync();
                Console.WriteLine("Sesión cerrada.");
                continue;
            }

            if (!int.TryParse(entrada, out var indice) || indice < 1 || indice > controlador.Cuentas.Count)
            {
                Console.WriteLine("Seleccione una opción válida.");
                continue;
            }

            var numeroCuentaActiva = controlador.Cuentas[indice - 1].Numero;
            await MenuCuentaActivaAsync(numeroCuentaActiva);
        }
    }

    private async Task MenuCuentaActivaAsync(string numeroCuenta)
    {
        while (controlador.SesionActiva)
        {
            var cuentaActiva = controlador.Cuentas.FirstOrDefault(c => c.Numero == numeroCuenta);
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
                Environment.Exit(0);
                return;
            }

            if (opcion == "5")
            {
                // Volver a selección de cuenta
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
                    await ConsultarMovimientosAsync(cuentaActiva);
                    break;
                case "2":
                    await RegistrarDepositoAsync(cuentaActiva);
                    break;
                case "3":
                    await RegistrarRetiroAsync(cuentaActiva);
                    break;
                case "4":
                    await TransferirAsync(cuentaActiva);
                    break;
                case "6":
                    await ConvertirMonedaAsync();
                    break;
                case "7":
                    await MenuPagosQrAsync(cuentaActiva);
                    break;
                case "8":
                    await ListarAgenciasAsync();
                    break;
                default:
                    Console.WriteLine("Seleccione una opción válida.");
                    break;
            }
        }
    }

    private async Task<bool> IniciarSesionAsync()
    {
        while (true)
        {
            Console.Write("Usuario (0 para salir): ");
            var usuario = Console.ReadLine()?.Trim() ?? string.Empty;
            if (usuario == "0") return false;

            Console.Write("Contraseña: ");
            var contrasena = LeerContrasena();
            try
            {
                if (await controlador.IniciarSesionAsync(usuario, contrasena))
                {
                    Console.WriteLine("Sesión iniciada con éxito.");
                    return true;
                }
                Console.WriteLine("Credenciales incorrectas o cuenta sin asociación habilitada.");
            }
            catch (HttpRequestException)
            {
                Console.WriteLine("No se pudo contactar la API. Revise EUREKABANK_REST_DOTNET_URL.");
            }
        }
    }

    private async Task ConsultarMovimientosAsync(CuentaDto cuenta)
    {
        try
        {
            var movimientos = await controlador.ConsultarMovimientosAsync(cuenta.Numero);
            if (movimientos.Count == 0)
            {
                Console.WriteLine("No hay movimientos registrados para esa cuenta.");
                return;
            }

            Console.WriteLine("\n  NÚMERO  FECHA                 TIPO                 ACCIÓN     IMPORTE");
            foreach (var m in movimientos)
            {
                Console.WriteLine(
                    $"  {m.Numero,6}  {m.Fecha:yyyy-MM-dd HH:mm}   {m.Tipo,-20} {m.Accion,-8}  {m.Importe,10:N2}");
            }
        }
        catch (HttpRequestException)
        {
            Console.WriteLine("No se pudo consultar la API. Revise la conexión.");
        }
        catch (UnauthorizedAccessException error) { Console.WriteLine(error.Message); }
    }

    private async Task RegistrarDepositoAsync(CuentaDto cuenta)
    {
        Console.Write("Importe a depositar: ");
        var texto = Console.ReadLine();
        if (!decimal.TryParse(texto, NumberStyles.Number, CultureInfo.CurrentCulture, out var importe)
            || importe <= 0m || decimal.Round(importe, 2) != importe)
        {
            Console.WriteLine("Ingrese un importe positivo con hasta dos decimales.");
            return;
        }

        try
        {
            var exito = await controlador.RegistrarDepositoAsync(cuenta.Numero, importe);
            if (exito)
            {
                Console.WriteLine("Depósito registrado con éxito.");
                await RecargarCuentasSeguroAsync();
            }
            else
            {
                Console.WriteLine("Depósito rechazado. Revise cuenta e importe.");
            }
        }
        catch (HttpRequestException)
        {
            Console.WriteLine("No se pudo registrar el depósito. Revise la conexión.");
        }
        catch (UnauthorizedAccessException error) { Console.WriteLine(error.Message); }
    }

    private async Task RegistrarRetiroAsync(CuentaDto cuenta)
    {
        Console.Write("Importe a retirar: ");
        var texto = Console.ReadLine();
        if (!decimal.TryParse(texto, NumberStyles.Number, CultureInfo.CurrentCulture, out var importe)
            || importe <= 0m || decimal.Round(importe, 2) != importe)
        {
            Console.WriteLine("Importe inválido. Use formato decimal positivo con hasta 2 decimales.");
            return;
        }

        try
        {
            var registrado = await controlador.RegistrarRetiroAsync(cuenta.Numero, importe);
            if (registrado)
            {
                Console.WriteLine("Retiro registrado exitosamente.");
                await RecargarCuentasSeguroAsync();
            }
            else
            {
                Console.WriteLine("No se pudo registrar el retiro. Verifique saldo suficiente.");
            }
        }
        catch (HttpRequestException)
        {
            Console.WriteLine("No se pudo contactar la API. Revise la conexión.");
        }
        catch (UnauthorizedAccessException error) { Console.WriteLine(error.Message); }
    }

    private async Task TransferirAsync(CuentaDto cuentaOrigen)
    {
        var destinosElegibles = controlador.Cuentas
            .Where(c => c.Numero != cuentaOrigen.Numero && c.Moneda == cuentaOrigen.Moneda)
            .ToList();

        if (destinosElegibles.Count == 0)
        {
            Console.WriteLine($"No existen otras cuentas en la misma moneda ({cuentaOrigen.NombreMoneda}) para transferir.");
            return;
        }

        Console.WriteLine($"\nCuentas de destino disponibles (Misma moneda: {cuentaOrigen.NombreMoneda}):");
        for (var i = 0; i < destinosElegibles.Count; i++)
        {
            Console.WriteLine($"  [{i + 1}] {destinosElegibles[i].Etiqueta}");
        }

        Console.Write($"Seleccione cuenta de destino [1-{destinosElegibles.Count}] (o Enter para cancelar): ");
        var selDestinoTexto = Console.ReadLine()?.Trim();
        if (string.IsNullOrEmpty(selDestinoTexto)) return;

        if (!int.TryParse(selDestinoTexto, out var selDestino) || selDestino < 1 || selDestino > destinosElegibles.Count)
        {
            Console.WriteLine("Selección de destino inválida.");
            return;
        }

        var destinoSeleccionado = destinosElegibles[selDestino - 1].Numero;

        Console.Write("Importe a transferir: ");
        if (!decimal.TryParse(Console.ReadLine(), NumberStyles.Number, CultureInfo.CurrentCulture, out var importe)
            || importe <= 0m || decimal.Round(importe, 2) != importe)
        {
            Console.WriteLine("Ingrese un importe positivo con hasta dos decimales.");
            return;
        }

        try
        {
            var resultado = await controlador.TransferirAsync(cuentaOrigen.Numero, destinoSeleccionado, importe, Guid.NewGuid());
            if (resultado)
            {
                Console.WriteLine("Transferencia registrada: débito y crédito confirmados.");
                await RecargarCuentasSeguroAsync();
            }
            else
            {
                Console.WriteLine("Transferencia rechazada. Revise cuentas, moneda, saldo e importe.");
            }
        }
        catch (HttpRequestException)
        {
            Console.WriteLine("No se confirmó el resultado. Reintente con la misma clave de operación.");
        }
        catch (UnauthorizedAccessException error) { Console.WriteLine(error.Message); }
    }

    private async Task ConvertirMonedaAsync()
    {
        try
        {
            Console.Write("Moneda origen (ej. USD): ");
            var orig = Console.ReadLine()?.Trim() ?? "USD";
            Console.Write("Moneda destino (ej. EUR): ");
            var dest = Console.ReadLine()?.Trim() ?? "EUR";
            Console.Write("Monto: ");
            if (!decimal.TryParse(Console.ReadLine(), NumberStyles.Number, CultureInfo.InvariantCulture, out var monto))
            {
                Console.WriteLine("Monto inválido.");
                return;
            }
            var tc = await controlador.ConvertirMonedaAsync(orig, dest, monto);
            Console.WriteLine($"  Tasa ({tc.Fecha}): 1 {tc.Origen} = {tc.Tasa} {tc.Destino}");
            Console.WriteLine($"  Resultado: {tc.MontoOriginal:N2} {tc.Origen} = {tc.MontoConvertido:N2} {tc.Destino}");
        }
        catch (Exception ex) { Console.WriteLine($"Error en conversión: {ex.Message}"); }
    }

    private async Task MenuPagosQrAsync(CuentaDto cuenta)
    {
        try
        {
            var comercios = await controlador.ListarEstablecimientosAsync();
            Console.WriteLine("\n  --- Establecimientos afiliados QR ---");
            foreach (var c in comercios)
                Console.WriteLine($"  [{c.IdEstablecimiento}] {c.Nombre} | Token QR: {c.TokenQr}");
            Console.WriteLine("  1) Pagar con QR   2) Historial QR   3) Anular pago QR   0) Volver");
            Console.Write("Opción QR: ");
            var op = Console.ReadLine()?.Trim();
            if (op == "1")
            {
                Console.Write("Token QR: ");
                var tok = Console.ReadLine()?.Trim() ?? "";
                Console.Write("Importe: ");
                if (!decimal.TryParse(Console.ReadLine(), NumberStyles.Number, CultureInfo.InvariantCulture, out var imp))
                {
                    Console.WriteLine("Importe inválido.");
                    return;
                }
                var pago = await controlador.PagarConQrAsync(cuenta.Numero, tok, imp);
                Console.WriteLine($"  Pago QR confirmado [{pago.Referencia}] a {pago.Establecimiento} por {pago.Importe:N2} {pago.Moneda}");
                await RecargarCuentasSeguroAsync();
            }
            else if (op == "2")
            {
                var pagos = await controlador.ListarPagosQrAsync();
                foreach (var p in pagos)
                    Console.WriteLine($"  {p.Referencia} | {p.Establecimiento} | {p.Importe:N2} {p.Moneda} | {p.Estado} | {p.Fecha}");
                if (pagos.Count == 0) Console.WriteLine("  Sin pagos QR registrados.");
            }
            else if (op == "3")
            {
                Console.Write("Referencia a anular: ");
                var refQr = Console.ReadLine()?.Trim() ?? "";
                if (await controlador.AnularPagoQrAsync(refQr))
                {
                    Console.WriteLine("  Pago QR anulado.");
                    await RecargarCuentasSeguroAsync();
                }
                else Console.WriteLine("  No se pudo anular el pago QR.");
            }
        }
        catch (Exception ex) { Console.WriteLine($"Error en módulo QR: {ex.Message}"); }
    }

    private async Task ListarAgenciasAsync()
    {
        try
        {
            var agencias = await controlador.ListarAgenciasAsync();
            Console.WriteLine("\n  --- Agencias EurekaBank Activas ---");
            foreach (var a in agencias)
                Console.WriteLine($"  [{a.Codigo}] {a.Nombre} ({a.Ciudad}) - {a.Direccion} | Horario: {a.Horario} | Coords: {a.Latitud}, {a.Longitud}");
        }
        catch (Exception ex) { Console.WriteLine($"Error al consultar agencias: {ex.Message}"); }
    }

    private async Task RecargarCuentasSeguroAsync()
    {
        try
        {
            await controlador.RecargarCuentasAsync();
        }
        catch { /* Ignore */ }
    }

    private static string LeerContrasena()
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
        return new string(caracteres.ToArray());
    }
}
