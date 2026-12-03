namespace ec.edu.monster.Modelos;

public sealed class Movimiento
{
    public string Cuenta { get; set; } = "";
    public int Nromov { get; set; }
    public DateTime Fecha { get; set; }
    public string Tipo { get; set; } = "";
    public string Accion { get; set; } = "";
    public decimal Importe { get; set; }

    public bool EsIngreso => Accion.Contains("INGRESO", StringComparison.OrdinalIgnoreCase)
        || Accion.Contains("CREDITO", StringComparison.OrdinalIgnoreCase)
        || Accion.Contains("ABONO", StringComparison.OrdinalIgnoreCase)
        || Accion.Contains("DEP", StringComparison.OrdinalIgnoreCase);

    public string Signo => EsIngreso ? "+ " : "- ";
    public string ImporteFormateado => Importe.ToString("N2");
    public string FechaFormateada => Fecha.ToString("yyyy-MM-dd HH:mm");
}
