using System.Runtime.Serialization;

namespace ec.edu.monster.Modelos;

[DataContract(Name = "perfil", Namespace = "http://ws.monster.edu.ec/")]
public sealed record Perfil(
    [property: DataMember(Name = "codigoCliente", Order = 1)] string CodigoCliente,
    [property: DataMember(Name = "usuario", Order = 2)] string Usuario,
    [property: DataMember(Name = "nombre", Order = 3)] string Nombre,
    [property: DataMember(Name = "identificacion", Order = 4)] string Identificacion,
    [property: DataMember(Name = "ciudad", Order = 5)] string Ciudad,
    [property: DataMember(Name = "direccion", Order = 6)] string Direccion,
    [property: DataMember(Name = "telefono", Order = 7)] string Telefono,
    [property: DataMember(Name = "correo", Order = 8)] string Correo,
    [property: DataMember(Name = "rol", Order = 9)] string Rol);

[DataContract(Name = "codigoQr", Namespace = "http://ws.monster.edu.ec/")]
public sealed record CodigoQrEmitido(
    [property: DataMember(Name = "idQr", Order = 1)] int IdQr,
    [property: DataMember(Name = "idEstablecimiento", Order = 2)] int IdEstablecimiento,
    [property: DataMember(Name = "establecimiento", Order = 3)] string Establecimiento,
    [property: DataMember(Name = "tokenQr", Order = 4)] string TokenQr,
    [property: DataMember(Name = "estado", Order = 5)] string Estado,
    [property: DataMember(Name = "creacion", Order = 6)] string Creacion,
    [property: DataMember(Name = "expiracion", Order = 7)] string Expiracion);

[DataContract(Name = "comprobanteQr", Namespace = "http://ws.monster.edu.ec/")]
public sealed record ComprobanteQr(
    [property: DataMember(Name = "referencia", Order = 1)] string Referencia,
    [property: DataMember(Name = "fecha", Order = 2)] string Fecha,
    [property: DataMember(Name = "establecimiento", Order = 3)] string Establecimiento,
    [property: DataMember(Name = "ruc", Order = 4)] string Ruc,
    [property: DataMember(Name = "cuentaOrigen", Order = 5)] string CuentaOrigen,
    [property: DataMember(Name = "cuentaDestino", Order = 6)] string CuentaDestino,
    [property: DataMember(Name = "importe", Order = 7)] decimal Importe,
    [property: DataMember(Name = "moneda", Order = 8)] string Moneda,
    [property: DataMember(Name = "estado", Order = 9)] string Estado);

[DataContract(Name = "clienteResumen", Namespace = "http://ws.monster.edu.ec/")]
public sealed record ClienteResumen(
    [property: DataMember(Name = "codigo", Order = 1)] string Codigo,
    [property: DataMember(Name = "nombreCompleto", Order = 2)] string NombreCompleto,
    [property: DataMember(Name = "dni", Order = 3)] string Dni,
    [property: DataMember(Name = "ciudad", Order = 4)] string Ciudad,
    [property: DataMember(Name = "telefono", Order = 5)] string Telefono,
    [property: DataMember(Name = "correo", Order = 6)] string Correo,
    [property: DataMember(Name = "usuario", Order = 7)] string Usuario,
    [property: DataMember(Name = "cuentas", Order = 8)] int Cuentas);

[DataContract(Name = "clienteDetalle", Namespace = "http://ws.monster.edu.ec/")]
public sealed record ClienteDetalle(
    [property: DataMember(Name = "codigo", Order = 1)] string Codigo,
    [property: DataMember(Name = "paterno", Order = 2)] string Paterno,
    [property: DataMember(Name = "materno", Order = 3)] string Materno,
    [property: DataMember(Name = "nombre", Order = 4)] string Nombre,
    [property: DataMember(Name = "dni", Order = 5)] string Dni,
    [property: DataMember(Name = "ciudad", Order = 6)] string Ciudad,
    [property: DataMember(Name = "direccion", Order = 7)] string Direccion,
    [property: DataMember(Name = "telefono", Order = 8)] string Telefono,
    [property: DataMember(Name = "correo", Order = 9)] string Correo,
    [property: DataMember(Name = "usuario", Order = 10)] string Usuario,
    [property: DataMember(Name = "rol", Order = 11)] string Rol,
    [property: DataMember(Name = "cuentas", Order = 12)] List<Cuenta> Cuentas);

[DataContract(Name = "clienteRegistrado", Namespace = "http://ws.monster.edu.ec/")]
public sealed record ClienteRegistrado(
    [property: DataMember(Name = "codigo", Order = 1)] string Codigo,
    [property: DataMember(Name = "nombreCompleto", Order = 2)] string NombreCompleto,
    [property: DataMember(Name = "cuenta", Order = 3)] string Cuenta,
    [property: DataMember(Name = "moneda", Order = 4)] string Moneda,
    [property: DataMember(Name = "usuario", Order = 5)] string Usuario);

/// <summary>QR dinámico: el importe lo fija el servidor; contenido es el texto que va dentro del QR.</summary>
[DataContract(Name = "solicitudPago", Namespace = "http://ws.monster.edu.ec/")]
public sealed record SolicitudPago(
    [property: DataMember(Name = "token", Order = 1)] string Token,
    [property: DataMember(Name = "contenido", Order = 2)] string Contenido,
    [property: DataMember(Name = "idEstablecimiento", Order = 3)] int IdEstablecimiento,
    [property: DataMember(Name = "establecimiento", Order = 4)] string Establecimiento,
    [property: DataMember(Name = "ruc", Order = 5)] string Ruc,
    [property: DataMember(Name = "importe", Order = 6)] decimal Importe,
    [property: DataMember(Name = "moneda", Order = 7)] string Moneda,
    [property: DataMember(Name = "expira", Order = 8)] string Expira,
    [property: DataMember(Name = "pagada", Order = 9)] bool Pagada,
    [property: DataMember(Name = "vigente", Order = 10)] bool Vigente,
    [property: DataMember(Name = "qrBase64", Order = 11)] string QrBase64);
