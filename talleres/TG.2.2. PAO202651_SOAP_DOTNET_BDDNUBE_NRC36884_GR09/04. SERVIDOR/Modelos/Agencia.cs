using System.Runtime.Serialization;

namespace ec.edu.monster.Modelos;

[DataContract(Name = "agencia", Namespace = "http://ws.monster.edu.ec/")]
public sealed record Agencia(
    [property: DataMember(Name = "codigo", Order = 1)] string Codigo,
    [property: DataMember(Name = "nombre", Order = 2)] string Nombre,
    [property: DataMember(Name = "direccion", Order = 3)] string Direccion,
    [property: DataMember(Name = "ciudad", Order = 4)] string Ciudad,
    [property: DataMember(Name = "provincia", Order = 5)] string Provincia,
    [property: DataMember(Name = "telefono", Order = 6)] string Telefono,
    [property: DataMember(Name = "correo", Order = 7)] string Correo,
    [property: DataMember(Name = "latitud", Order = 8)] decimal Latitud,
    [property: DataMember(Name = "longitud", Order = 9)] decimal Longitud,
    [property: DataMember(Name = "horario", Order = 10)] string Horario,
    [property: DataMember(Name = "servicios", Order = 11)] string Servicios,
    [property: DataMember(Name = "estado", Order = 12)] string Estado);
