using System.Runtime.Serialization;

namespace ec.edu.monster.Modelos;

[DataContract(Name = "pagoQr", Namespace = "http://ws.monster.edu.ec/")]
public sealed record PagoQr(
    [property: DataMember(Name = "referencia", Order = 1)] string Referencia,
    [property: DataMember(Name = "cuentaOrigen", Order = 2)] string CuentaOrigen,
    [property: DataMember(Name = "establecimiento", Order = 3)] string Establecimiento,
    [property: DataMember(Name = "importe", Order = 4)] decimal Importe,
    [property: DataMember(Name = "moneda", Order = 5)] string Moneda,
    [property: DataMember(Name = "estado", Order = 6)] string Estado,
    [property: DataMember(Name = "fecha", Order = 7)] string Fecha);
