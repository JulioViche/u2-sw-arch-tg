using System.Runtime.Serialization;

namespace ec.edu.monster.Modelos;

[DataContract(Name = "establecimiento", Namespace = "http://ws.monster.edu.ec/")]
public sealed record Establecimiento(
    [property: DataMember(Name = "idEstablecimiento", Order = 1)] int IdEstablecimiento,
    [property: DataMember(Name = "nombre", Order = 2)] string Nombre,
    [property: DataMember(Name = "ruc", Order = 3)] string Ruc,
    [property: DataMember(Name = "direccion", Order = 4)] string Direccion,
    [property: DataMember(Name = "telefono", Order = 5)] string Telefono,
    [property: DataMember(Name = "correo", Order = 6)] string Correo,
    [property: DataMember(Name = "cuentaReceptora", Order = 7)] string CuentaReceptora,
    [property: DataMember(Name = "tokenQr", Order = 8)] string TokenQr,
    [property: DataMember(Name = "estado", Order = 9)] string Estado);
