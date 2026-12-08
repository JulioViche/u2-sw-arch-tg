namespace ec.edu.monster.Modelos;

public sealed record TasaCambio(
    string Origen,
    string Destino,
    decimal Tasa,
    string Fecha,
    decimal MontoOriginal,
    decimal MontoConvertido);

public sealed record Agencia(
    string Codigo,
    string Nombre,
    string Direccion,
    string Ciudad,
    string Provincia,
    string Telefono,
    string Correo,
    decimal Latitud,
    decimal Longitud,
    string Horario,
    string Servicios,
    string Estado);

public sealed record Establecimiento(
    int IdEstablecimiento,
    string Nombre,
    string Ruc,
    string Direccion,
    string Telefono,
    string Correo,
    string CuentaReceptora,
    string TokenQr,
    string Estado);

public sealed record PagoQr(
    string Referencia,
    string CuentaOrigen,
    string Establecimiento,
    decimal Importe,
    string Moneda,
    string Estado,
    string Fecha);
