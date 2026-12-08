using EurekaBankMovil;
using System.Net;
using System.Net.Sockets;
using System.Text;

static void Exigir(bool condicion, string mensaje)
{
    if (!condicion) throw new Exception(mensaje);
}

Exigir(ApiRules.Servidor("https://banco.example/EurekaBankMashup/api").AbsoluteUri ==
    "https://banco.example/EurekaBankMashup/api/", "La URL debe terminar con barra.");
Exigir(ApiRules.Servidor("http://10.0.2.2:8080/EurekaBankMashup/api").Host == "10.0.2.2",
    "El emulador debe poder acceder al servidor de desarrollo.");
Exigir(ApiRules.Servidor("http://18.217.158.12:8080/api/eureka").Host == "18.217.158.12", "No se aceptó la IP de laboratorio en ECS.");
try { ApiRules.Servidor("http://banco.example/api"); throw new Exception("Se aceptó HTTP remoto."); }
catch (ArgumentException) { }
try { ApiRules.Servidor("https://user:pass@banco.example/api"); throw new Exception("Se aceptó una URL con credenciales."); }
catch (ArgumentException) { }
Exigir(ApiRules.TokenQr("EUREKABANK|PAY|a3f15d8e-9a21-4e72-8d51-3c7f6b2a91d0") ==
    "a3f15d8e-9a21-4e72-8d51-3c7f6b2a91d0", "No se interpretó el QR.");
try { ApiRules.TokenQr("EUREKABANK|PAY|no-valido"); throw new Exception("Se aceptó un QR inválido."); }
catch (ArgumentException) { }
Exigir(ApiRules.Importe("10,25") == 10.25m, "No se interpretó el importe con coma decimal.");
try { ApiRules.Importe("1.000"); throw new Exception("Se aceptaron tres decimales."); }
catch (ArgumentException) { }
try { ApiRules.Importe("0"); throw new Exception("Se aceptó un importe cero."); }
catch (ArgumentException) { }
Console.WriteLine("Comprobaciones de conexión y QR superadas.");

var puertoLibre = new TcpListener(IPAddress.Loopback, 0);
puertoLibre.Start();
var puerto = ((IPEndPoint)puertoLibre.LocalEndpoint).Port;
puertoLibre.Stop();
using var servidor = new HttpListener();
servidor.Prefixes.Add($"http://127.0.0.1:{puerto}/api/eureka/");
servidor.Start();
var respuestas = Task.Run(async () => {
    for (int i = 0; i < 4; i++) {
        var contexto = await servidor.GetContextAsync().WaitAsync(TimeSpan.FromSeconds(10));
        string json;
        if (i == 0) {
            Exigir(contexto.Request.HttpMethod == "POST" && contexto.Request.Url!.AbsolutePath == "/api/eureka/login", "No llegó el inicio de sesión.");
            json = "{\"autenticado\":true,\"token\":\"token\"}";
        } else {
            Exigir(contexto.Request.Headers["Authorization"] == "Bearer token", "Falta el token Bearer.");
            if (i == 1) json = "{\"nombre\":\"Juan\",\"rol\":\"CLIENTE\"}";
            else if (i == 2) json = "[{\"idCuenta\":\"00102200\",\"numeroCuenta\":\"00102200\",\"tipo\":\"AHORROS\",\"saldo\":12.50,\"moneda\":\"USD\",\"estado\":\"ACTIVA\"}]";
            else {
                contexto.Response.StatusCode = 403;
                json = "{\"codigo\":\"NO_AUTORIZADO\",\"mensaje\":\"Acceso rechazado\"}";
            }
        }
        var bytes = Encoding.UTF8.GetBytes(json);
        contexto.Response.ContentType = "application/json";
        contexto.Response.ContentLength64 = bytes.Length;
        await contexto.Response.OutputStream.WriteAsync(bytes);
        contexto.Response.Close();
    }
});
using var api = new BancoApi(ApiRules.Servidor($"http://127.0.0.1:{puerto}/api/eureka"));
await api.IniciarSesion("jperez", "prueba");
var cuentas = await api.Obtener<List<Cuenta>>("cuentas");
Exigir(cuentas.Count == 1 && cuentas[0].Saldo == 12.50m && cuentas[0].IdCuenta == "00102200", "No se interpretaron las cuentas.");
try { await api.Obtener<Perfil>("perfil"); throw new Exception("Se aceptó una respuesta 403."); }
catch (InvalidOperationException e) { Exigir(e.Message == "Acceso rechazado", "No se mostró el error del servidor."); }
await respuestas;
Console.WriteLine("Comprobaciones HTTP de sesión, cuentas y errores superadas.");
