using WSServidorSOAP_DotNet_GR09.Datos;
using WSServidorSOAP_DotNet_GR09.Seguridad;
using WSServidorSOAP_DotNet_GR09.Servicios;
using WSServidorSOAP_DotNet_GR09.Soap;

var builder = WebApplication.CreateBuilder(args);

// Configuración de Kestrel para escuchar en 0.0.0.0:8733
builder.WebHost.ConfigureKestrel(options =>
{
    options.ListenAnyIP(8733);
});

builder.Services.AddSingleton<AdministradorTokens>();
// BDDNUBE: SQL Server en AWS; la cadena llega por la variable de entorno CONUNI_DB_CONNECTION_STRING.
builder.Services.AddSingleton(sp => new RepositorioConversor(
    builder.Configuration["CONUNI_DB_CONNECTION_STRING"]
        ?? "Server=127.0.0.1,1433;Database=conuni_soap_dotnet;Integrated Security=False;TrustServerCertificate=True",
    sp.GetRequiredService<ILogger<RepositorioConversor>>()));
builder.Services.AddSingleton<ServicioSOAP>();
builder.Services.AddSingleton<ManejadorSOAP>();

var app = builder.Build();

app.UseRouting();

// Rutas compatibles con todos los clientes SOAP (móvil, escritorio, consola, web)
app.MapMethods("/04.SERVIDOR/WSConversionUnidades_DotNet_SOAP_GR09", ["GET", "POST"], async (HttpContext ctx, ManejadorSOAP handler) =>
{
    await handler.ProcesarSolicitudAsync(ctx);
});

app.MapMethods("/ServidorSOAP", ["GET", "POST"], async (HttpContext ctx, ManejadorSOAP handler) =>
{
    await handler.ProcesarSolicitudAsync(ctx);
});

app.MapMethods("/ServidorSOAP/ServicioAutenticacion", ["GET", "POST"], async (HttpContext ctx, ManejadorSOAP handler) =>
{
    await handler.ProcesarSolicitudAsync(ctx);
});

app.MapMethods("/ServidorSOAP/ServicioConversion", ["GET", "POST"], async (HttpContext ctx, ManejadorSOAP handler) =>
{
    await handler.ProcesarSolicitudAsync(ctx);
});

app.MapMethods("/ServicioAutenticacion", ["GET", "POST"], async (HttpContext ctx, ManejadorSOAP handler) =>
{
    await handler.ProcesarSolicitudAsync(ctx);
});

app.MapMethods("/ServicioConversion", ["GET", "POST"], async (HttpContext ctx, ManejadorSOAP handler) =>
{
    await handler.ProcesarSolicitudAsync(ctx);
});

app.MapMethods("/", ["GET", "POST"], async (HttpContext ctx, ManejadorSOAP handler) =>
{
    await handler.ProcesarSolicitudAsync(ctx);
});

app.Run();
