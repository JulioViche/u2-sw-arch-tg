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

using var httpClient = new HttpClient
{
    BaseAddress = EurekaBankApiConfiguration.GetBaseAddress("http://localhost:5081/")
};
var servicio = new EurekaBankService(new EurekaBankApiClient(httpClient));
var controlador = new EurekaBankController(servicio);
await new MenuPrincipal(controlador).EjecutarAsync();
