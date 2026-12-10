using System.Globalization;
using System.Security.Cryptography;
using System.Text;

namespace EurekaBank.Api.Seguridad;

public sealed class Pbkdf2SecretHasher : ISecretHasher
{
    private const int Iterations = 600_000;
    private const int SaltLength = 16;
    private const int HashLength = 32;

    public string Hash(string password)
    {
        var salt = RandomNumberGenerator.GetBytes(SaltLength);
        var hash = Rfc2898DeriveBytes.Pbkdf2(password, salt, Iterations, HashAlgorithmName.SHA256, HashLength);
        return $"pbkdf2-sha256${Iterations}${Base64Url(salt)}${Base64Url(hash)}";
    }

    private static string Base64Url(byte[] datos) =>
        Convert.ToBase64String(datos).TrimEnd('=').Replace('+', '-').Replace('/', '_');

    public bool Verify(string encodedHash, string password)
    {
        var parts = encodedHash.Trim().Split('$');
        for (int i = 0; i < parts.Length; i++) parts[i] = parts[i].Trim();
        if (parts.Length != 4
            || parts[0] != "pbkdf2-sha256"
            || !int.TryParse(parts[1], NumberStyles.None, CultureInfo.InvariantCulture, out var iterations)
            || iterations != Iterations
            || parts[2].Length != 22
            || parts[3].Length != 43)
        {
            return false;
        }

        try
        {
            var salt = DecodeBase64Url(parts[2]);
            var expectedHash = DecodeBase64Url(parts[3]);
            if (salt.Length != SaltLength || expectedHash.Length != HashLength)
            {
                return false;
            }

            var passwordBytes = Encoding.UTF8.GetBytes(password);
            try
            {
                var actualHash = Rfc2898DeriveBytes.Pbkdf2(
                    passwordBytes, salt, Iterations, HashAlgorithmName.SHA256, HashLength);
                try
                {
                    return CryptographicOperations.FixedTimeEquals(expectedHash, actualHash);
                }
                finally
                {
                    CryptographicOperations.ZeroMemory(actualHash);
                }
            }
            finally
            {
                CryptographicOperations.ZeroMemory(passwordBytes);
            }
        }
        catch (FormatException)
        {
            return false;
        }
    }

    private static byte[] DecodeBase64Url(string value)
    {
        var base64 = value.Replace('-', '+').Replace('_', '/');
        base64 = base64.PadRight(base64.Length + (4 - base64.Length % 4) % 4, '=');
        return Convert.FromBase64String(base64);
    }
}
