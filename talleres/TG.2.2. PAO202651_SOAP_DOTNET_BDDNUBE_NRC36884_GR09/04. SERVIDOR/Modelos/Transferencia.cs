namespace ec.edu.monster.Modelos;

public sealed record CredencialUsuario(string Hash, string? CodigoCliente, string Rol = "CLIENTE");
public sealed record TransferenciaRequest(string CuentaOrigen, string CuentaDestino, decimal Importe, Guid ClaveOperacion);
