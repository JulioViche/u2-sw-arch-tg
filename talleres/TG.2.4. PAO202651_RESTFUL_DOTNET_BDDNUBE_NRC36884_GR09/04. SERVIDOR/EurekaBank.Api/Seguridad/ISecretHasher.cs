namespace EurekaBank.Api.Seguridad;

public interface ISecretHasher
{
    string Hash(string password);
    bool Verify(string encodedHash, string password);
}
