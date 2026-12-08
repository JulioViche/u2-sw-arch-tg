using System.Runtime.Serialization;

namespace ec.edu.monster.Modelos;

[DataContract(Name = "tasaCambio", Namespace = "http://ws.monster.edu.ec/")]
public sealed record TasaCambio(
    [property: DataMember(Name = "origen", Order = 1)] string Origen,
    [property: DataMember(Name = "destino", Order = 2)] string Destino,
    [property: DataMember(Name = "tasa", Order = 3)] decimal Tasa,
    [property: DataMember(Name = "fecha", Order = 4)] string Fecha,
    [property: DataMember(Name = "montoOriginal", Order = 5)] decimal MontoOriginal,
    [property: DataMember(Name = "montoConvertido", Order = 6)] decimal MontoConvertido);
