using System.Globalization;
using System.Text.RegularExpressions;
using EurekaBank.Cliente.Controladores;
using EurekaBank.Cliente.Modelos;

namespace EurekaBank.ClienteConsola.Vistas;

public sealed class MenuPrincipal(EurekaBankController controlador)
{
    private const string Reset = "\u001b[0m";
    private const string Morado = "\u001b[38;5;99m";
    private const string MoradoClaro = "\u001b[38;5;141m";
    private const string Tenue = "\u001b[38;5;245m";
    private const string Blanco = "\u001b[97m";
    private const string Verde = "\u001b[38;5;71m";
    private const string Rojo = "\u001b[38;5;167m";
    private const string Amarillo = "\u001b[38;5;179m";
    private const int AnchoCaja = 50;
    private static readonly Regex CodigosAnsi = new("\u001b\\[[0-9;]*m", RegexOptions.Compiled);

    private static string Borde(string extremoIzquierdo, string extremoDerecho, char relleno) =>
        $"  {Morado}{extremoIzquierdo}{new string(relleno, AnchoCaja)}{extremoDerecho}{Reset}";

    private static string Fila(string contenido)
    {
        var visible = CodigosAnsi.Replace(contenido, string.Empty);
        var relleno = Math.Max(0, AnchoCaja - visible.Length);
        return $"  {Morado}│{Reset}{contenido}{new string(' ', relleno)}{Morado}│{Reset}";
    }

    public async Task EjecutarAsync()
    {
        Banner();
        while (true)
        {
            if (!controlador.SesionActiva && !await IniciarSesionAsync())
            {
                return;
            }

            if (controlador.Cuentas.Count == 0)
            {
                Console.WriteLine($"{Amarillo}No tiene cuentas activas asignadas.{Reset}");
                await controlador.CerrarSesionAsync();
                continue;
            }

            Console.WriteLine();
            Console.WriteLine(Borde("╭", "╮", '─'));
            Console.WriteLine(Fila($" {Blanco}EUREKABANK{Reset} {Tenue}·{Reset} {MoradoClaro}Selección de cuenta{Reset}"));
            Console.WriteLine(Fila($" {Tenue}Sesión:{Reset} {Blanco}{controlador.UsuarioActivo}{Reset}"));
            Console.WriteLine(Borde("╰", "╯", '─'));
            for (var i = 0; i < controlador.Cuentas.Count; i++)
            {
                var c = controlador.Cuentas[i];
                Console.WriteLine($"  {MoradoClaro}[{i + 1}]{Reset} {c.Etiqueta}");
            }
            Console.WriteLine($"{Tenue}  ──────────────────────────────────────────────────{Reset}");
            Console.WriteLine($"  {MoradoClaro}[C]{Reset}   Cerrar sesión");
            Console.WriteLine($"  {MoradoClaro}[0]{Reset}   Salir");
            Console.Write($"{Morado}Opción:{Reset} ");

            var entrada = Console.ReadLine()?.Trim();
            if (string.IsNullOrEmpty(entrada) || entrada == "0")
            {
                await controlador.CerrarSesionAsync();
                return;
            }
            if (entrada.Equals("c", StringComparison.OrdinalIgnoreCase))
            {
                await controlador.CerrarSesionAsync();
                Console.WriteLine($"{Tenue}Sesión cerrada.{Reset}");
                continue;
            }

            if (!int.TryParse(entrada, out var indice) || indice < 1 || indice > controlador.Cuentas.Count)
            {
                Console.WriteLine($"{Amarillo}Seleccione una opción válida.{Reset}");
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
                Console.WriteLine($"{Amarillo}La cuenta seleccionada ya no se encuentra disponible.{Reset}");
                break;
            }

            Console.WriteLine();
            Console.WriteLine(Borde("╭", "╮", '─'));
            Console.WriteLine(Fila($" {Blanco}CUENTA ACTIVA{Reset}"));
            Console.WriteLine(Fila($" {Blanco}{cuentaActiva.Numero}{Reset} {Tenue}·{Reset} {cuentaActiva.NombreMoneda}"));
            Console.WriteLine(Fila($" {Tenue}Saldo disponible:{Reset} {Verde}{cuentaActiva.Simbolo} {cuentaActiva.SaldoFormateado}{Reset}"));
            Console.WriteLine(Borde("╰", "╯", '─'));
            Console.WriteLine($"  {MoradoClaro}1.{Reset} Consultar movimientos");
            Console.WriteLine($"  {MoradoClaro}2.{Reset} Registrar depósito");
            Console.WriteLine($"  {MoradoClaro}3.{Reset} Registrar retiro");
            Console.WriteLine($"  {MoradoClaro}4.{Reset} Transferir entre cuentas");
            Console.WriteLine($"  {MoradoClaro}5.{Reset} Cambiar cuenta");
            Console.WriteLine($"  {MoradoClaro}6.{Reset} Conversión monetaria (Frankfurter API)");
            Console.WriteLine($"  {MoradoClaro}7.{Reset} Pagos con código QR");
            Console.WriteLine($"  {MoradoClaro}8.{Reset} Localizador de agencias");
            Console.WriteLine($"  {MoradoClaro}9.{Reset} Cerrar sesión");
            Console.WriteLine($"  {MoradoClaro}0.{Reset} Salir");
            Console.Write($"{Morado}Opción:{Reset} ");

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
                Console.WriteLine($"{Tenue}Sesión cerrada.{Reset}");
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
                    Console.WriteLine($"{Amarillo}Seleccione una opción válida.{Reset}");
                    break;
            }
        }
    }

    private async Task<bool> IniciarSesionAsync()
    {
        while (true)
        {
            Console.WriteLine();
            Console.WriteLine(Borde("╭", "╮", '─'));
            Console.WriteLine(Fila($" {Blanco}INICIAR SESIÓN{Reset} {Tenue}· Banca digital EurekaBank{Reset}"));
            Console.WriteLine(Borde("╰", "╯", '─'));
            Console.Write($"{Morado}Usuario{Reset} (0 para salir): ");
            var usuario = Console.ReadLine()?.Trim() ?? string.Empty;
            if (usuario == "0") return false;

            Console.Write($"{Morado}Contraseña:{Reset} ");
            var contrasena = LeerContrasena();
            try
            {
                if (await controlador.IniciarSesionAsync(usuario, contrasena))
                {
                    Console.WriteLine($"{Verde}Sesión iniciada con éxito.{Reset}");
                    return true;
                }
                Console.WriteLine($"{Rojo}Credenciales incorrectas o cuenta sin asociación habilitada.{Reset}");
            }
            catch (HttpRequestException)
            {
                Console.WriteLine($"{Rojo}No se pudo contactar la API. Revise EUREKABANK_REST_DOTNET_URL.{Reset}");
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
                Console.WriteLine($"{Tenue}No hay movimientos registrados para esa cuenta.{Reset}");
                return;
            }

            Console.WriteLine();
            Console.WriteLine($"{MoradoClaro}  Movimientos de la cuenta {cuenta.Numero}{Reset}");
            Console.WriteLine($"  {Tenue}NÚMERO  FECHA                 TIPO                 ACCIÓN     IMPORTE{Reset}");
            foreach (var m in movimientos)
            {
                Console.WriteLine(
                    $"  {m.Numero,6}  {m.Fecha:yyyy-MM-dd HH:mm}   {m.Tipo,-20} {m.Accion,-8}  {m.Importe,10:N2}");
            }
        }
        catch (HttpRequestException)
        {
            Console.WriteLine($"{Rojo}No se pudo consultar la API. Revise la conexión.{Reset}");
        }
        catch (UnauthorizedAccessException error) { Console.WriteLine($"{Rojo}{error.Message}{Reset}"); }
    }

    private async Task RegistrarDepositoAsync(CuentaDto cuenta)
    {
        Console.Write($"{Morado}Importe a depositar:{Reset} ");
        var texto = Console.ReadLine();
        if (!decimal.TryParse(texto, NumberStyles.Number, CultureInfo.CurrentCulture, out var importe)
            || importe <= 0m || decimal.Round(importe, 2) != importe)
        {
            Console.WriteLine($"{Amarillo}Ingrese un importe positivo con hasta dos decimales.{Reset}");
            return;
        }

        try
        {
            var exito = await controlador.RegistrarDepositoAsync(cuenta.Numero, importe);
            if (exito)
            {
                Console.WriteLine($"{Verde}Depósito registrado con éxito.{Reset}");
                await RecargarCuentasSeguroAsync();
            }
            else
            {
                Console.WriteLine($"{Amarillo}Depósito rechazado. Revise cuenta e importe.{Reset}");
            }
        }
        catch (HttpRequestException)
        {
            Console.WriteLine($"{Rojo}No se pudo registrar el depósito. Revise la conexión.{Reset}");
        }
        catch (UnauthorizedAccessException error) { Console.WriteLine($"{Rojo}{error.Message}{Reset}"); }
    }

    private async Task RegistrarRetiroAsync(CuentaDto cuenta)
    {
        Console.Write($"{Morado}Importe a retirar:{Reset} ");
        var texto = Console.ReadLine();
        if (!decimal.TryParse(texto, NumberStyles.Number, CultureInfo.CurrentCulture, out var importe)
            || importe <= 0m || decimal.Round(importe, 2) != importe)
        {
            Console.WriteLine($"{Amarillo}Importe inválido. Use formato decimal positivo con hasta 2 decimales.{Reset}");
            return;
        }

        try
        {
            var registrado = await controlador.RegistrarRetiroAsync(cuenta.Numero, importe);
            if (registrado)
            {
                Console.WriteLine($"{Verde}Retiro registrado exitosamente.{Reset}");
                await RecargarCuentasSeguroAsync();
            }
            else
            {
                Console.WriteLine($"{Amarillo}No se pudo registrar el retiro. Verifique saldo suficiente.{Reset}");
            }
        }
        catch (HttpRequestException)
        {
            Console.WriteLine($"{Rojo}No se pudo contactar la API. Revise la conexión.{Reset}");
        }
        catch (UnauthorizedAccessException error) { Console.WriteLine($"{Rojo}{error.Message}{Reset}"); }
    }

    private async Task TransferirAsync(CuentaDto cuentaOrigen)
    {
        var destinosElegibles = controlador.Cuentas
            .Where(c => c.Numero != cuentaOrigen.Numero && c.Moneda == cuentaOrigen.Moneda)
            .ToList();

        if (destinosElegibles.Count == 0)
        {
            Console.WriteLine($"{Amarillo}No existen otras cuentas en la misma moneda ({cuentaOrigen.NombreMoneda}) para transferir.{Reset}");
            return;
        }

        Console.WriteLine();
        Console.WriteLine($"{MoradoClaro}  Cuentas de destino disponibles (misma moneda: {cuentaOrigen.NombreMoneda}){Reset}");
        for (var i = 0; i < destinosElegibles.Count; i++)
        {
            Console.WriteLine($"  {MoradoClaro}[{i + 1}]{Reset} {destinosElegibles[i].Etiqueta}");
        }

        Console.Write($"{Morado}Seleccione cuenta de destino [1-{destinosElegibles.Count}]{Reset} (o Enter para cancelar): ");
        var selDestinoTexto = Console.ReadLine()?.Trim();
        if (string.IsNullOrEmpty(selDestinoTexto)) return;

        if (!int.TryParse(selDestinoTexto, out var selDestino) || selDestino < 1 || selDestino > destinosElegibles.Count)
        {
            Console.WriteLine($"{Amarillo}Selección de destino inválida.{Reset}");
            return;
        }

        var destinoSeleccionado = destinosElegibles[selDestino - 1].Numero;

        Console.Write($"{Morado}Importe a transferir:{Reset} ");
        if (!decimal.TryParse(Console.ReadLine(), NumberStyles.Number, CultureInfo.CurrentCulture, out var importe)
            || importe <= 0m || decimal.Round(importe, 2) != importe)
        {
            Console.WriteLine($"{Amarillo}Ingrese un importe positivo con hasta dos decimales.{Reset}");
            return;
        }

        try
        {
            var resultado = await controlador.TransferirAsync(cuentaOrigen.Numero, destinoSeleccionado, importe, Guid.NewGuid());
            if (resultado)
            {
                Console.WriteLine($"{Verde}Transferencia registrada: débito y crédito confirmados.{Reset}");
                await RecargarCuentasSeguroAsync();
            }
            else
            {
                Console.WriteLine($"{Amarillo}Transferencia rechazada. Revise cuentas, moneda, saldo e importe.{Reset}");
            }
        }
        catch (HttpRequestException)
        {
            Console.WriteLine($"{Rojo}No se confirmó el resultado. Reintente con la misma clave de operación.{Reset}");
        }
        catch (UnauthorizedAccessException error) { Console.WriteLine($"{Rojo}{error.Message}{Reset}"); }
    }

    private async Task ConvertirMonedaAsync()
    {
        try
        {
            Console.Write($"{Morado}Moneda origen{Reset} (ej. USD): ");
            var orig = Console.ReadLine()?.Trim() ?? "USD";
            Console.Write($"{Morado}Moneda destino{Reset} (ej. EUR): ");
            var dest = Console.ReadLine()?.Trim() ?? "EUR";
            Console.Write($"{Morado}Monto:{Reset} ");
            if (!decimal.TryParse(Console.ReadLine(), NumberStyles.Number, CultureInfo.InvariantCulture, out var monto))
            {
                Console.WriteLine($"{Amarillo}Monto inválido.{Reset}");
                return;
            }
            var tc = await controlador.ConvertirMonedaAsync(orig, dest, monto);
            Console.WriteLine($"  {Tenue}Tasa ({tc.Fecha}): 1 {tc.Origen} = {tc.Tasa} {tc.Destino}{Reset}");
            Console.WriteLine($"  {Verde}Resultado: {tc.MontoOriginal:N2} {tc.Origen} = {tc.MontoConvertido:N2} {tc.Destino}{Reset}");
        }
        catch (Exception ex) { Console.WriteLine($"{Rojo}Error en conversión: {ex.Message}{Reset}"); }
    }

    private async Task MenuPagosQrAsync(CuentaDto cuenta)
    {
        try
        {
            var comercios = await controlador.ListarEstablecimientosAsync();
            Console.WriteLine();
            Console.WriteLine($"{MoradoClaro}  Establecimientos afiliados QR{Reset}");
            foreach (var c in comercios)
                Console.WriteLine($"  {Tenue}[{c.IdEstablecimiento}]{Reset} {c.Nombre} {Tenue}| Token QR:{Reset} {c.TokenQr}");
            Console.WriteLine($"  {MoradoClaro}1){Reset} Pagar con QR   {MoradoClaro}2){Reset} Historial QR   {MoradoClaro}3){Reset} Anular pago QR   {MoradoClaro}0){Reset} Volver");
            Console.Write($"{Morado}Opción QR:{Reset} ");
            var op = Console.ReadLine()?.Trim();
            if (op == "1")
            {
                Console.Write($"{Morado}Token QR:{Reset} ");
                var tok = Console.ReadLine()?.Trim() ?? "";
                Console.Write($"{Morado}Importe:{Reset} ");
                if (!decimal.TryParse(Console.ReadLine(), NumberStyles.Number, CultureInfo.InvariantCulture, out var imp))
                {
                    Console.WriteLine($"{Amarillo}Importe inválido.{Reset}");
                    return;
                }
                var pago = await controlador.PagarConQrAsync(cuenta.Numero, tok, imp);
                Console.WriteLine($"  {Verde}Pago QR confirmado [{pago.Referencia}] a {pago.Establecimiento} por {pago.Importe:N2} {pago.Moneda}{Reset}");
                await RecargarCuentasSeguroAsync();
            }
            else if (op == "2")
            {
                var pagos = await controlador.ListarPagosQrAsync();
                foreach (var p in pagos)
                    Console.WriteLine($"  {p.Referencia} {Tenue}|{Reset} {p.Establecimiento} {Tenue}|{Reset} {p.Importe:N2} {p.Moneda} {Tenue}|{Reset} {p.Estado} {Tenue}|{Reset} {p.Fecha}");
                if (pagos.Count == 0) Console.WriteLine($"  {Tenue}Sin pagos QR registrados.{Reset}");
            }
            else if (op == "3")
            {
                Console.Write($"{Morado}Referencia a anular:{Reset} ");
                var refQr = Console.ReadLine()?.Trim() ?? "";
                if (await controlador.AnularPagoQrAsync(refQr))
                {
                    Console.WriteLine($"  {Verde}Pago QR anulado.{Reset}");
                    await RecargarCuentasSeguroAsync();
                }
                else Console.WriteLine($"  {Amarillo}No se pudo anular el pago QR.{Reset}");
            }
        }
        catch (Exception ex) { Console.WriteLine($"{Rojo}Error en módulo QR: {ex.Message}{Reset}"); }
    }

    private async Task ListarAgenciasAsync()
    {
        try
        {
            var agencias = await controlador.ListarAgenciasAsync();
            Console.WriteLine();
            Console.WriteLine($"{MoradoClaro}  Agencias EurekaBank activas{Reset}");
            foreach (var a in agencias)
                Console.WriteLine($"  {MoradoClaro}[{a.Codigo}]{Reset} {a.Nombre} {Tenue}({a.Ciudad}){Reset} - {a.Direccion} {Tenue}| Horario:{Reset} {a.Horario} {Tenue}| Coords:{Reset} {a.Latitud}, {a.Longitud}");
        }
        catch (Exception ex) { Console.WriteLine($"{Rojo}Error al consultar agencias: {ex.Message}{Reset}"); }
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

    private static void Banner()
    {
        Console.WriteLine();
        Console.WriteLine(Borde("╭", "╮", '─'));
        Console.WriteLine(Fila($" {Blanco}EUREKABANK{Reset} {Tenue}· Banca digital{Reset}"));
        Console.WriteLine(Fila($" {Tenue}Cliente de consola · REST · .NET{Reset}"));
        Console.WriteLine(Borde("╰", "╯", '─'));
    }
}
