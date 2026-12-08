using Microsoft.Data.SqlClient;

namespace EurekaBank.Api.Datos;

public sealed class SqlServerConnectionFactory(string? connectionString) : ISqlConnectionFactory
{
    private const string CadenaPorDefecto = "Server=127.0.0.1,1433;Database=dotnet_restful_nube;User Id=sa;Password=Password_123!;Encrypt=True;TrustServerCertificate=True";

    public SqlConnection CreateConnection()
    {
        var efectiva = string.IsNullOrWhiteSpace(connectionString) ? CadenaPorDefecto : connectionString;
        return new SqlConnection(efectiva);
    }
}
