using EurekaBank.Cliente.Configuracion;
using EurekaBank.Cliente.Controladores;
using EurekaBank.Cliente.Servicios;
using EurekaBank.ClienteConsola.Vistas;

using var httpClient = new HttpClient
{
    BaseAddress = EurekaBankApiConfiguration.GetBaseAddress()
};
var servicio = new EurekaBankService(new EurekaBankApiClient(httpClient));
var controlador = new EurekaBankController(servicio);
var mashup = new MashupConsola(new MashupApiClient(httpClient), () => controlador.Token!);
await new MenuPrincipal(controlador, mashup).EjecutarAsync();
