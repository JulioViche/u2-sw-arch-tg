using EurekaBank.Api.Datos;
using EurekaBank.Api.Seguridad;
using EurekaBank.Api.Servicios;
using Microsoft.EntityFrameworkCore;

var builder = WebApplication.CreateBuilder(args);
builder.WebHost.UseUrls(builder.Configuration["Urls"] ?? "http://0.0.0.0:5081");

builder.Services.AddControllers();
// Variable propia del taller primero: cada taller tiene su base en BDDNUBE; la genérica queda para uso local.
var cadena = builder.Configuration["EUREKABANK_TG24_DB_CONNECTION_STRING"] ?? builder.Configuration["EUREKABANK_DB_CONNECTION_STRING"];
var fabrica = new SqlServerConnectionFactory(cadena);
builder.Services.AddSingleton<ISqlConnectionFactory>(fabrica);
builder.Services.AddDbContext<EurekaBankContext>(o => o.UseSqlServer(fabrica.CreateConnection().ConnectionString));
builder.Services.AddScoped<AdministracionService>();
builder.Services.AddSingleton<ISecretHasher, Pbkdf2SecretHasher>();
builder.Services.AddSingleton<SesionesActivas>();
builder.Services.AddScoped<IEurekaBankRepository, SqlEurekaBankRepository>();
builder.Services.AddScoped<IEurekaBankService, EurekaBankService>();

var app = builder.Build();
app.MapControllers();
app.MapGet("/", () => Results.Text("EurekaBank REST disponible. Las operaciones están en /api/eureka (piden iniciar sesión)."));
app.Run();

public partial class Program { }
