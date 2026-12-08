using EurekaBank.Cliente.Modelos;
using EurekaBank.Cliente.Servicios;

namespace EurekaBank.ClienteWeb.Modelos;

public sealed record MovimientoConSaldo(MovimientoDto Movimiento, decimal SaldoResultante);

public sealed class MovimientosViewModel
{
    public IReadOnlyList<CuentaDto> Cuentas { get; set; } = [];
    public CuentaDto? CuentaActual { get; set; }
    public IReadOnlyList<MovimientoConSaldo> Movimientos { get; set; } = [];
    public string? Mensaje { get; set; }
    public bool EsError { get; set; }
}

public sealed class ConversionViewModel
{
    public IReadOnlyList<CuentaDto> Cuentas { get; set; } = [];
    public decimal Importe { get; set; } = 1m;
    public string Origen { get; set; } = "USD";
    public string Destino { get; set; } = "EUR";
    public Conversion? Resultado { get; set; }
    public string? Error { get; set; }
}

public sealed class PerfilViewModel
{
    public PerfilCliente? Perfil { get; set; }
    public string Usuario { get; set; } = string.Empty;
    public string? Error { get; set; }
}
