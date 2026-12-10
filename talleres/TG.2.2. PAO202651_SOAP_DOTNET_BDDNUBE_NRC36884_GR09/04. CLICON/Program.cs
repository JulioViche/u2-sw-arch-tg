using System.Globalization;
using ec.edu.monster.Controladores;
using ec.edu.monster.Modelos;
using ec.edu.monster.Servicios;

using var servicio = new EurekaSoapClient();
var controlador = new EurekaBankController(servicio);
// Paleta EurekaBank (morado), igual que los demás clientes de consola.
const string Morado = "\u001b[1;95m", MoradoClaro = "\u001b[95m", Verde = "\u001b[32m", Rojo = "\u001b[31m", Tenue = "\u001b[2m", Reset = "\u001b[0m";
try { Console.OutputEncoding = System.Text.Encoding.UTF8; } catch { }
ColoresConsola.Activar();
Console.WriteLine($"{Morado}  ╭────────────────────────────────────────────────╮{Reset}");
Console.WriteLine($"{Morado}  │  EUREKABANK  ·  Banca digital                  │{Reset}");
Console.WriteLine($"{Morado}  ╰────────────────────────────────────────────────╯{Reset}");

while (true)
{
    if (!controlador.SesionActiva)
    {
        Console.Write($"{MoradoClaro}Usuario (vacío para salir):{Reset} ");
        var usuario = Console.ReadLine();
        if (string.IsNullOrWhiteSpace(usuario)) break;
        Console.Write($"{MoradoClaro}Contraseña:{Reset} ");
        var contrasena = LeerContrasena();
        if (string.IsNullOrEmpty(contrasena))
        {
            Console.WriteLine($"{Rojo}Ingrese usuario y contraseña.{Reset}");
            continue;
        }
        try
        {
            if (!await controlador.IniciarSesionAsync(usuario, contrasena))
            {
                Console.WriteLine($"{Rojo}Usuario o contraseña incorrectos.{Reset}");
                continue;
            }
            Console.WriteLine($"{Verde}Sesión iniciada con éxito.{Reset}");
        }
        catch (Exception error) when (error is HttpRequestException or OperationCanceledException)
        {
            Console.WriteLine($"{Rojo}No se pudo conectar con el servidor. Verifique que esté en ejecución.{Reset}");
            continue;
        }
        catch (Exception error)
        {
            Console.WriteLine($"{Rojo}No se pudo iniciar sesión: {error.Message}{Reset}");
            continue;
        }
    }

    if (controlador.Cuentas.Count == 0)
    {
        Console.WriteLine($"{Rojo}No hay cuentas activas asignadas.{Reset}");
        await controlador.CerrarSesionAsync();
        continue;
    }

    Console.WriteLine($"\n{Morado}  =================================================={Reset}");
    Console.WriteLine($"{Morado}    EUREKABANK  /  SELECCIÓN DE CUENTA PARA OPERAR{Reset}");
    Console.WriteLine($"{Morado}  =================================================={Reset}");
    for (var i = 0; i < controlador.Cuentas.Count; i++)
    {
        var c = controlador.Cuentas[i];
        Console.WriteLine($"  {MoradoClaro}[{i + 1}]{Reset} {c.Etiqueta}");
    }
    Console.WriteLine($"{Tenue}  ──────────────────────────────────────────────────{Reset}");
    Console.WriteLine($"  {MoradoClaro}[1-{controlador.Cuentas.Count}]{Reset} Seleccionar cuenta activa");
    Console.WriteLine($"  {MoradoClaro}[C]{Reset}   Cerrar sesión");
    Console.WriteLine($"  {MoradoClaro}[0]{Reset}   Salir");
    Console.Write($"{Morado}Opción:{Reset} ");

    var entrada = Console.ReadLine()?.Trim();
    if (string.IsNullOrEmpty(entrada) || entrada == "0")
    {
        await controlador.CerrarSesionAsync();
        break;
    }
    if (entrada.Equals("c", StringComparison.OrdinalIgnoreCase))
    {
        await controlador.CerrarSesionAsync();
        Console.WriteLine($"{Verde}Sesión cerrada.{Reset}");
        continue;
    }

    if (!int.TryParse(entrada, out var indice) || indice < 1 || indice > controlador.Cuentas.Count)
    {
        Console.WriteLine($"{Rojo}Opción no válida.{Reset}");
        continue;
    }

    var numeroCuentaActiva = controlador.Cuentas[indice - 1].Numero;

    // Sub-menú para la cuenta activa seleccionada
    while (controlador.SesionActiva)
    {
        var cuentaActiva = controlador.Cuentas.FirstOrDefault(c => c.Numero == numeroCuentaActiva);
        if (cuentaActiva is null)
        {
            Console.WriteLine($"{Rojo}La cuenta seleccionada ya no se encuentra disponible.{Reset}");
            break;
        }

        Console.WriteLine($"\n{Morado}  =================================================={Reset}");
        Console.WriteLine($"{Morado}    CUENTA ACTIVA:{Reset} {cuentaActiva.Numero} ({cuentaActiva.NombreMoneda} - Saldo: {cuentaActiva.Simbolo} {cuentaActiva.SaldoFormateado})");
        Console.WriteLine($"{Morado}  =================================================={Reset}");
        Console.WriteLine($"  {MoradoClaro}1.{Reset} Consultar movimientos");
        Console.WriteLine($"  {MoradoClaro}2.{Reset} Registrar depósito");
        Console.WriteLine($"  {MoradoClaro}3.{Reset} Registrar retiro");
        Console.WriteLine($"  {MoradoClaro}4.{Reset} Transferir entre cuentas");
        Console.WriteLine($"  {MoradoClaro}5.{Reset} Cambiar cuenta");
        Console.WriteLine($"  {MoradoClaro}6.{Reset} Cerrar sesión");
        Console.WriteLine($"  {MoradoClaro}0.{Reset} Salir");
        Console.Write($"{Morado}Opción:{Reset} ");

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

        if (opcion == "6")
        {
            await controlador.CerrarSesionAsync();
            Console.WriteLine($"{Verde}Sesión cerrada.{Reset}");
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
                catch (Exception error) { Console.WriteLine($"{Rojo}Error al consultar movimientos: {error.Message}{Reset}"); }
                break;

            case "2":
                Console.Write("Importe a depositar: ");
                if (!decimal.TryParse(Console.ReadLine(), NumberStyles.Number, CultureInfo.CurrentCulture, out var importe)
                    || decimal.Round(importe, 2) != importe || importe <= 0)
                {
                    Console.WriteLine($"{Rojo}Ingrese un importe positivo con hasta dos decimales.{Reset}");
                    break;
                }
                try
                {
                    var registrado = await controlador.RegistrarDepositoAsync(cuentaActiva.Numero, importe);
                    if (registrado)
                    {
                        Console.WriteLine($"{Verde}Depósito registrado con éxito.{Reset}");
                        await RecargarCuentasSeguroAsync(controlador);
                    }
                    else
                    {
                        Console.WriteLine($"{Rojo}No se pudo registrar el depósito.{Reset}");
                    }
                }
                catch (Exception error) { Console.WriteLine($"{Rojo}Error al registrar el depósito: {error.Message}{Reset}"); }
                break;

            case "3":
                Console.Write("Importe a retirar: ");
                if (!decimal.TryParse(Console.ReadLine(), NumberStyles.Number, CultureInfo.CurrentCulture, out var importeRetiro)
                    || decimal.Round(importeRetiro, 2) != importeRetiro || importeRetiro <= 0)
                {
                    Console.WriteLine($"{Rojo}Ingrese un importe positivo con hasta dos decimales.{Reset}");
                    break;
                }
                try
                {
                    var registrado = await controlador.RegistrarRetiroAsync(cuentaActiva.Numero, importeRetiro);
                    if (registrado)
                    {
                        Console.WriteLine($"{Verde}Retiro registrado exitosamente.{Reset}");
                        await RecargarCuentasSeguroAsync(controlador);
                    }
                    else
                    {
                        Console.WriteLine($"{Rojo}No se pudo registrar el retiro. Verifique saldo suficiente.{Reset}");
                    }
                }
                catch (Exception error) { Console.WriteLine($"{Rojo}Error al registrar el retiro: {error.Message}{Reset}"); }
                break;

            case "4":
                // El destino se escribe a mano (puede ser de otro cliente); las cuentas propias de la misma moneda solo se muestran como ayuda.
                var propias = controlador.Cuentas
                    .Where(c => c.Numero != cuentaActiva.Numero && c.Moneda == cuentaActiva.Moneda)
                    .ToList();
                if (propias.Count > 0)
                {
                    Console.WriteLine($"\n{Morado}Tus otras cuentas en la misma moneda ({cuentaActiva.NombreMoneda}):{Reset}");
                    foreach (var propia in propias) Console.WriteLine($"  - {propia.Etiqueta}");
                }

                Console.Write("Número de la cuenta de destino, 8 dígitos (Enter para cancelar): ");
                var destinoSeleccionado = Console.ReadLine()?.Trim() ?? "";
                if (destinoSeleccionado.Length == 0) break;
                if (!System.Text.RegularExpressions.Regex.IsMatch(destinoSeleccionado, "^[0-9]{8}$") || destinoSeleccionado == cuentaActiva.Numero)
                {
                    Console.WriteLine($"{Rojo}La cuenta de destino debe tener 8 dígitos y ser distinta de la de origen.{Reset}");
                    break;
                }

                Console.Write("Importe a transferir: ");
                if (!decimal.TryParse(Console.ReadLine(), NumberStyles.Number, CultureInfo.CurrentCulture, out var importeTransferencia)
                    || importeTransferencia <= 0 || decimal.Round(importeTransferencia, 2) != importeTransferencia)
                {
                    Console.WriteLine($"{Rojo}Ingrese un importe positivo con hasta dos decimales.{Reset}");
                    break;
                }

                try
                {
                    var transferido = await controlador.TransferirAsync(cuentaActiva.Numero, destinoSeleccionado, importeTransferencia);
                    if (transferido)
                    {
                        Console.WriteLine($"{Verde}Transferencia registrada: débito y crédito confirmados.{Reset}");
                        await RecargarCuentasSeguroAsync(controlador);
                    }
                    else
                    {
                        Console.WriteLine($"{Rojo}Transferencia rechazada. Verifique que la cuenta de destino exista, esté activa, sea de la misma moneda y que tenga saldo suficiente.{Reset}");
                    }
                }
                catch (Exception error) { Console.WriteLine($"{Rojo}Error en transferencia: {error.Message}{Reset}"); }
                break;

            default:
                Console.WriteLine($"{Rojo}Opción inválida.{Reset}");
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
    Console.WriteLine($"{Morado}Cuenta       Fecha       Tipo                 Acción      Importe  Relacionada{Reset}");
    foreach (var movimiento in controlador.Movimientos)
        Console.WriteLine($"{movimiento.Cuenta,-12} {movimiento.Fecha:yyyy-MM-dd} {movimiento.Tipo,-20} {movimiento.Accion,-8} {movimiento.Importe,10:N2}  {movimiento.CuentaRelacionada}");
    Console.WriteLine($"{Tenue}Saldo calculado:{Reset} {Verde}{controlador.Saldo:N2}{Reset}");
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

// La ventana clásica de Windows (conhost) muestra los códigos de color como texto si la app no activa el modo VT.
static class ColoresConsola
{
    [System.Runtime.InteropServices.DllImport("kernel32.dll")] static extern IntPtr GetStdHandle(int n);
    [System.Runtime.InteropServices.DllImport("kernel32.dll")] static extern bool GetConsoleMode(IntPtr h, out uint m);
    [System.Runtime.InteropServices.DllImport("kernel32.dll")] static extern bool SetConsoleMode(IntPtr h, uint m);

    public static void Activar()
    {
        if (!OperatingSystem.IsWindows() || Console.IsOutputRedirected) return;
        var salida = GetStdHandle(-11);
        if (GetConsoleMode(salida, out var modo)) SetConsoleMode(salida, modo | 0x0004);
    }
}
