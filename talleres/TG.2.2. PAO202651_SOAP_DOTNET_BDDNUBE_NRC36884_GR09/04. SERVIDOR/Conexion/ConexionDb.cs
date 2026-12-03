using Microsoft.Data.SqlClient;

namespace ec.edu.monster.Conexion;

public sealed class ConexionDb
{
    private const string CadenaPorDefecto = "Server=127.0.0.1,1433;Database=EurekaBankGR09;User Id=sa;Password=Password_123!;Encrypt=True;TrustServerCertificate=True";
    private static readonly Lazy<ConexionDb> InstanciaLazy = new(() => new ConexionDb());
    private readonly string _cadenaConexion;

    private ConexionDb()
    {
        var env = Environment.GetEnvironmentVariable("EUREKABANK_DB_CONNECTION_STRING");
        _cadenaConexion = string.IsNullOrWhiteSpace(env) ? CadenaPorDefecto : env;
    }

    public static ConexionDb Instancia => InstanciaLazy.Value;

    public SqlConnection CrearConexion() => new(_cadenaConexion);
}
