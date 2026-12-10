using EurekaBank.Cliente.Configuracion;
using EurekaBank.Cliente.Controladores;
using EurekaBank.Cliente.Servicios;
using EurekaBank.ClienteConsola.Vistas;

try
{
    Console.OutputEncoding = System.Text.Encoding.UTF8;
}
catch
{
    // La salida redirigida puede no admitir cambio de codificación.
}
ColoresConsola.Activar();

using var httpClient = new HttpClient
{
    BaseAddress = EurekaBankApiConfiguration.GetBaseAddress("http://localhost:5081/")
};
var servicio = new EurekaBankService(new EurekaBankApiClient(httpClient));
var controlador = new EurekaBankController(servicio);
await new MenuPrincipal(controlador).EjecutarAsync();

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
