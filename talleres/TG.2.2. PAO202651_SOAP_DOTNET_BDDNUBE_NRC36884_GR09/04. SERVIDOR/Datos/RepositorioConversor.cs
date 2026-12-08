using System.Security.Cryptography;
using Microsoft.Data.SqlClient;

namespace WSServidorSOAP_DotNet_GR09.Datos;

/// <summary>
/// Acceso a SQL Server en la nube (BDDNUBE): usuarios del login e historial de conversiones.
/// Proyecto: TG.2.2 SOAP .NET BDDNUBE - Grupo: GR09
/// </summary>
public sealed class RepositorioConversor(string cadenaConexion, ILogger<RepositorioConversor> log)
{
    public bool ValidarCredenciales(string? usuario, string? clave)
    {
        if (string.IsNullOrWhiteSpace(usuario) || string.IsNullOrEmpty(clave)) return false;
        try
        {
            using var cn = new SqlConnection(cadenaConexion);
            using var cmd = new SqlCommand("SELECT password_hash FROM dbo.usuarios WHERE username = @u AND activo = 1", cn);
            cmd.Parameters.AddWithValue("@u", usuario.Trim());
            cn.Open();
            return cmd.ExecuteScalar() is string hash && VerificarHash(hash, clave);
        }
        catch (SqlException ex)
        {
            log.LogError(ex, "No se pudo validar credenciales en la base de datos");
            return false;
        }
    }

    /// <summary>Registra una conversión exitosa; un fallo no impide responder al cliente.</summary>
    public void RegistrarConversion(string magnitud, double valor, string origen, string destino, double resultado)
    {
        try
        {
            using var cn = new SqlConnection(cadenaConexion);
            using var cmd = new SqlCommand(
                "INSERT INTO dbo.conversiones (magnitud, valor, unidad_origen, unidad_destino, resultado) VALUES (@m, @v, @o, @d, @r)", cn);
            cmd.Parameters.AddWithValue("@m", magnitud);
            cmd.Parameters.AddWithValue("@v", valor);
            cmd.Parameters.AddWithValue("@o", origen);
            cmd.Parameters.AddWithValue("@d", destino);
            cmd.Parameters.AddWithValue("@r", resultado);
            cn.Open();
            cmd.ExecuteNonQuery();
        }
        catch (SqlException ex)
        {
            log.LogWarning(ex, "No se pudo registrar la conversión en el historial");
        }
    }

    /// <summary>Formato: pbkdf2-sha256$iteraciones$salBase64$hashBase64</summary>
    public static bool VerificarHash(string almacenado, string clave)
    {
        var partes = almacenado.Split('$');
        if (partes.Length != 4 || partes[0] != "pbkdf2-sha256" || !int.TryParse(partes[1], out int iteraciones)) return false;
        try
        {
            byte[] sal = Convert.FromBase64String(partes[2]);
            byte[] esperado = Convert.FromBase64String(partes[3]);
            byte[] calculado = Rfc2898DeriveBytes.Pbkdf2(clave, sal, iteraciones, HashAlgorithmName.SHA256, esperado.Length);
            return CryptographicOperations.FixedTimeEquals(esperado, calculado);
        }
        catch (FormatException)
        {
            return false;
        }
    }
}
