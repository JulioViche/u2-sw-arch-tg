using System.Data;
using EurekaBank.Api.Datos;
using EurekaBank.Api.Modelos;
using Microsoft.Data.SqlClient;

namespace EurekaBank.Api.Servicios;

public sealed class SqlEurekaBankRepository(ISqlConnectionFactory connectionFactory) : IEurekaBankRepository
{
    public async Task<CredencialUsuario?> ObtenerCredencialAsync(string usuario, CancellationToken cancellationToken)
    {
        await using var connection = connectionFactory.CreateConnection();
        await connection.OpenAsync(cancellationToken);
        await using var command = new SqlCommand(
            "SELECT contrasena, chr_cliecodigo, vch_rol FROM dbo.Credenciales WHERE usuario = @usuario;", connection);
        command.Parameters.Add("@usuario", SqlDbType.VarChar, 30).Value = usuario;
        await using var reader = await command.ExecuteReaderAsync(cancellationToken);
        return await reader.ReadAsync(cancellationToken)
            ? new CredencialUsuario(reader.GetString(0), reader.IsDBNull(1) ? null : reader.GetString(1).TrimEnd(),
                reader.GetString(2).Trim())
            : null;
    }

    public async Task<IReadOnlyList<CuentaResponse>> ConsultarCuentasAsync(string codigoCliente, CancellationToken cancellationToken)
    {
        const string sql = "SELECT chr_cuencodigo, chr_monecodigo, dec_cuensaldo FROM dbo.Cuenta WHERE chr_cliecodigo = @cliente AND vch_cuenestado = N'ACTIVO' ORDER BY chr_cuencodigo;";
        var cuentas = new List<CuentaResponse>();
        await using var connection = connectionFactory.CreateConnection();
        await connection.OpenAsync(cancellationToken);
        await using var command = new SqlCommand(sql, connection);
        command.Parameters.Add("@cliente", SqlDbType.Char, 5).Value = codigoCliente;
        await using var reader = await command.ExecuteReaderAsync(cancellationToken);
        while (await reader.ReadAsync(cancellationToken))
            cuentas.Add(new CuentaResponse(reader.GetString(0).TrimEnd(), reader.GetString(1).TrimEnd(), reader.GetDecimal(2)));
        return cuentas;
    }

    public async Task<IReadOnlyList<MovimientoResponse>> ConsultarMovimientosAsync(
        string cuenta,
        string codigoCliente,
        CancellationToken cancellationToken)
    {
        const string sql = """
            SELECT m.int_movinumero, m.chr_cuencodigo, m.dtt_movifecha,
                   t.vch_tipodescripcion, t.vch_tipoaccion, m.dec_moviimporte, m.chr_cuenreferencia
            FROM dbo.Movimiento AS m
            INNER JOIN dbo.TipoMovimiento AS t ON t.chr_tipocodigo = m.chr_tipocodigo
            INNER JOIN dbo.Cuenta AS c ON c.chr_cuencodigo = m.chr_cuencodigo
            WHERE m.chr_cuencodigo = @cuenta AND c.chr_cliecodigo = @cliente AND c.vch_cuenestado = N'ACTIVO'
            ORDER BY m.int_movinumero DESC;
            """;
        var movimientos = new List<MovimientoResponse>();

        await using var connection = connectionFactory.CreateConnection();
        await connection.OpenAsync(cancellationToken);
        await using var command = new SqlCommand(sql, connection);
        command.Parameters.Add("@cuenta", SqlDbType.Char, 8).Value = cuenta;
        command.Parameters.Add("@cliente", SqlDbType.Char, 5).Value = codigoCliente;
        await using var reader = await command.ExecuteReaderAsync(cancellationToken);
        while (await reader.ReadAsync(cancellationToken))
        {
            movimientos.Add(new MovimientoResponse(
                reader.GetInt32(0),
                reader.GetString(1).TrimEnd(),
                new DateTimeOffset(DateTime.SpecifyKind(reader.GetDateTime(2), DateTimeKind.Utc)),
                reader.GetString(3),
                reader.GetString(4),
                reader.GetDecimal(5),
                reader.IsDBNull(6) ? null : reader.GetString(6).TrimEnd()));
        }

        return movimientos;
    }

    public async Task<bool> RegistrarDepositoAsync(
        string cuenta,
        decimal importe,
        string codigoCliente,
        CancellationToken cancellationToken)
    {
        await using var connection = connectionFactory.CreateConnection();
        await connection.OpenAsync(cancellationToken);
        await using var transaction = (SqlTransaction)await connection.BeginTransactionAsync(
            IsolationLevel.Serializable, cancellationToken);

        try
        {
            await using var saldoCommand = new SqlCommand(
                "SELECT dec_cuensaldo FROM dbo.Cuenta WITH (UPDLOCK, HOLDLOCK) " +
                "WHERE chr_cuencodigo = @cuenta AND chr_cliecodigo = @cliente AND vch_cuenestado = N'ACTIVO';",
                connection,
                transaction);
            saldoCommand.Parameters.Add("@cuenta", SqlDbType.Char, 8).Value = cuenta;
            saldoCommand.Parameters.Add("@cliente", SqlDbType.Char, 5).Value = codigoCliente;
            var saldoResult = await saldoCommand.ExecuteScalarAsync(cancellationToken);
            if (saldoResult is null or DBNull)
            {
                await transaction.RollbackAsync(cancellationToken);
                return false;
            }

            await using var siguienteCommand = new SqlCommand(
                "SELECT ISNULL(MAX(int_movinumero), 0) + 1 FROM dbo.Movimiento WITH (UPDLOCK, HOLDLOCK) " +
                "WHERE chr_cuencodigo = @cuenta;",
                connection,
                transaction);
            siguienteCommand.Parameters.Add("@cuenta", SqlDbType.Char, 8).Value = cuenta;
            var siguiente = Convert.ToInt32(await siguienteCommand.ExecuteScalarAsync(cancellationToken));

            await using var updateCommand = new SqlCommand(
                "UPDATE dbo.Cuenta SET dec_cuensaldo = dec_cuensaldo + @importe, " +
                "int_cuencontmov = int_cuencontmov + 1 " +
                "WHERE chr_cuencodigo = @cuenta AND vch_cuenestado = N'ACTIVO';",
                connection,
                transaction);
            updateCommand.Parameters.Add("@importe", SqlDbType.Decimal).Precision = 12;
            updateCommand.Parameters["@importe"].Scale = 2;
            updateCommand.Parameters["@importe"].Value = importe;
            updateCommand.Parameters.Add("@cuenta", SqlDbType.Char, 8).Value = cuenta;
            if (await updateCommand.ExecuteNonQueryAsync(cancellationToken) != 1)
            {
                throw new InvalidOperationException("No se pudo actualizar el saldo de la cuenta.");
            }

            await using var insertCommand = new SqlCommand(
                "INSERT INTO dbo.Movimiento " +
                "(chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte) " +
                "VALUES (@cuenta, @numero, CONVERT(date, SYSUTCDATETIME()), @empleado, '003', @importe);",
                connection,
                transaction);
            insertCommand.Parameters.Add("@cuenta", SqlDbType.Char, 8).Value = cuenta;
            insertCommand.Parameters.Add("@numero", SqlDbType.Int).Value = siguiente;
            insertCommand.Parameters.Add("@empleado", SqlDbType.Char, 4).Value = "0001";
            insertCommand.Parameters.Add("@importe", SqlDbType.Decimal).Precision = 12;
            insertCommand.Parameters["@importe"].Scale = 2;
            insertCommand.Parameters["@importe"].Value = importe;
            await insertCommand.ExecuteNonQueryAsync(cancellationToken);

            await transaction.CommitAsync(cancellationToken);
            return true;
        }
        catch (Exception error)
        {
            try
            {
                await transaction.RollbackAsync(CancellationToken.None);
            }
            catch (Exception rollbackError)
            {
                error.Data["RollbackError"] = rollbackError.Message;
            }

            throw;
        }
    }

    
    public async Task<bool> RegistrarRetiroAsync(string cuenta, decimal importe, string codigoCliente, CancellationToken cancellationToken)
    {
        await using var connection = connectionFactory.CreateConnection();
        await connection.OpenAsync(cancellationToken);
        await using var transaction = (SqlTransaction)await connection.BeginTransactionAsync(
            IsolationLevel.Serializable, cancellationToken);

        try
        {
            await using var saldoCommand = new SqlCommand(
                "SELECT dec_cuensaldo FROM dbo.Cuenta WITH (UPDLOCK, HOLDLOCK) " +
                "WHERE chr_cuencodigo = @cuenta AND chr_cliecodigo = @cliente AND vch_cuenestado = N'ACTIVO';",
                connection,
                transaction);
            saldoCommand.Parameters.Add("@cuenta", SqlDbType.Char, 8).Value = cuenta;
            saldoCommand.Parameters.Add("@cliente", SqlDbType.Char, 5).Value = codigoCliente;
            var saldoResult = await saldoCommand.ExecuteScalarAsync(cancellationToken);
            if (saldoResult is null or DBNull)
            {
                await transaction.RollbackAsync(cancellationToken);
                return false;
            }

            var saldoActual = (decimal)saldoResult;
            if (saldoActual < importe)
            {
                await transaction.RollbackAsync(cancellationToken);
                return false;
            }

            await using var siguienteCommand = new SqlCommand(
                "SELECT ISNULL(MAX(int_movinumero), 0) + 1 FROM dbo.Movimiento WITH (UPDLOCK, HOLDLOCK) " +
                "WHERE chr_cuencodigo = @cuenta;",
                connection,
                transaction);
            siguienteCommand.Parameters.Add("@cuenta", SqlDbType.Char, 8).Value = cuenta;
            var siguiente = Convert.ToInt32(await siguienteCommand.ExecuteScalarAsync(cancellationToken));

            await using var updateCommand = new SqlCommand(
                "UPDATE dbo.Cuenta SET dec_cuensaldo = dec_cuensaldo - @importe, " +
                "int_cuencontmov = int_cuencontmov + 1 " +
                "WHERE chr_cuencodigo = @cuenta AND vch_cuenestado = N'ACTIVO';",
                connection,
                transaction);
            updateCommand.Parameters.Add("@importe", SqlDbType.Decimal).Precision = 12;
            updateCommand.Parameters["@importe"].Scale = 2;
            updateCommand.Parameters["@importe"].Value = importe;
            updateCommand.Parameters.Add("@cuenta", SqlDbType.Char, 8).Value = cuenta;
            if (await updateCommand.ExecuteNonQueryAsync(cancellationToken) != 1)
            {
                throw new InvalidOperationException("No se pudo actualizar el saldo de la cuenta.");
            }

            await using var insertCommand = new SqlCommand(
                "INSERT INTO dbo.Movimiento " +
                "(chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte) " +
                "VALUES (@cuenta, @numero, CONVERT(date, SYSUTCDATETIME()), @empleado, '004', @importe);",
                connection,
                transaction);
            insertCommand.Parameters.Add("@cuenta", SqlDbType.Char, 8).Value = cuenta;
            insertCommand.Parameters.Add("@numero", SqlDbType.Int).Value = siguiente;
            insertCommand.Parameters.Add("@empleado", SqlDbType.Char, 4).Value = "0001";
            insertCommand.Parameters.Add("@importe", SqlDbType.Decimal).Precision = 12;
            insertCommand.Parameters["@importe"].Scale = 2;
            insertCommand.Parameters["@importe"].Value = importe;
            await insertCommand.ExecuteNonQueryAsync(cancellationToken);

            await transaction.CommitAsync(cancellationToken);
            return true;
        }
        catch (Exception error)
        {
            try { await transaction.RollbackAsync(cancellationToken); }
            catch (Exception rollbackError) { error.Data["RollbackError"] = rollbackError; }
            throw;
        }
    }

    public async Task<bool> TransferirAsync(
        string usuario,
        string codigoCliente,
        TransferenciaRequest solicitud,
        CancellationToken cancellationToken)
    {
        await using var connection = connectionFactory.CreateConnection();
        await connection.OpenAsync(cancellationToken);
        await using var transaction = (SqlTransaction)await connection.BeginTransactionAsync(
            IsolationLevel.Serializable, cancellationToken);

        try
        {
            await using (var existenteCommand = new SqlCommand(
                "SELECT chr_cuencodigo_origen, chr_cuencodigo_destino, dec_importe " +
                "FROM dbo.Transferencias WITH (UPDLOCK, HOLDLOCK) " +
                "WHERE usuario = @usuario AND clave_operacion = @clave;", connection, transaction))
            {
                existenteCommand.Parameters.Add("@usuario", SqlDbType.VarChar, 30).Value = usuario;
                existenteCommand.Parameters.Add("@clave", SqlDbType.UniqueIdentifier).Value = solicitud.ClaveOperacion;
                await using var reader = await existenteCommand.ExecuteReaderAsync(cancellationToken);
                if (await reader.ReadAsync(cancellationToken))
                {
                    var repetida = reader.GetString(0).TrimEnd() == solicitud.CuentaOrigen
                        && reader.GetString(1).TrimEnd() == solicitud.CuentaDestino
                        && reader.GetDecimal(2) == solicitud.Importe;
                    await reader.DisposeAsync();
                    await transaction.CommitAsync(cancellationToken);
                    return repetida;
                }
            }

            var codigos = new[] { solicitud.CuentaOrigen, solicitud.CuentaDestino }
                .Order(StringComparer.Ordinal);
            var cuentas = new Dictionary<string, CuentaTransferencia>(StringComparer.Ordinal);
            foreach (var codigo in codigos)
            {
                var cuenta = await LeerCuentaTransferenciaAsync(connection, transaction, codigo, cancellationToken);
                if (cuenta is null || cuenta.Estado != "ACTIVO")
                {
                    await transaction.RollbackAsync(cancellationToken);
                    return false;
                }
                cuentas[codigo] = cuenta;
            }

            var origen = cuentas[solicitud.CuentaOrigen];
            var destino = cuentas[solicitud.CuentaDestino];
            if (origen.CodigoCliente != codigoCliente || origen.Moneda != destino.Moneda
                || origen.Saldo < solicitud.Importe)
            {
                await transaction.RollbackAsync(cancellationToken);
                return false;
            }

            var idTransferencia = Guid.NewGuid();
            await using (var insertTransferencia = new SqlCommand(
                "INSERT INTO dbo.Transferencias " +
                "(id_transferencia, usuario, clave_operacion, chr_cliecodigo, chr_cuencodigo_origen, " +
                "chr_cuencodigo_destino, dec_importe, dtt_fecha) " +
                "VALUES (@id, @usuario, @clave, @cliente, @origen, @destino, @importe, SYSUTCDATETIME());",
                connection, transaction))
            {
                insertTransferencia.Parameters.Add("@id", SqlDbType.UniqueIdentifier).Value = idTransferencia;
                insertTransferencia.Parameters.Add("@usuario", SqlDbType.VarChar, 30).Value = usuario;
                insertTransferencia.Parameters.Add("@clave", SqlDbType.UniqueIdentifier).Value = solicitud.ClaveOperacion;
                insertTransferencia.Parameters.Add("@cliente", SqlDbType.Char, 5).Value = codigoCliente;
                insertTransferencia.Parameters.Add("@origen", SqlDbType.Char, 8).Value = solicitud.CuentaOrigen;
                insertTransferencia.Parameters.Add("@destino", SqlDbType.Char, 8).Value = solicitud.CuentaDestino;
                insertTransferencia.Parameters.Add("@importe", SqlDbType.Decimal).Value = solicitud.Importe;
                insertTransferencia.Parameters["@importe"].Precision = 12;
                insertTransferencia.Parameters["@importe"].Scale = 2;
                await insertTransferencia.ExecuteNonQueryAsync(cancellationToken);
            }

            await using (var update = new SqlCommand(
                "UPDATE dbo.Cuenta SET dec_cuensaldo = dec_cuensaldo + @delta, " +
                "int_cuencontmov = int_cuencontmov + 1 WHERE chr_cuencodigo = @cuenta AND vch_cuenestado = N'ACTIVO';",
                connection, transaction))
            {
                update.Parameters.Add("@delta", SqlDbType.Decimal).Precision = 12;
                update.Parameters["@delta"].Scale = 2;
                update.Parameters.Add("@cuenta", SqlDbType.Char, 8);
                foreach (var (cuenta, delta) in new[]
                {
                    (solicitud.CuentaOrigen, -solicitud.Importe),
                    (solicitud.CuentaDestino, solicitud.Importe)
                })
                {
                    update.Parameters["@delta"].Value = delta;
                    update.Parameters["@cuenta"].Value = cuenta;
                    if (await update.ExecuteNonQueryAsync(cancellationToken) != 1)
                        throw new InvalidOperationException("No se pudo actualizar el saldo de ambas cuentas.");
                }
            }

            var numeroOrigen = await SiguienteMovimientoAsync(connection, transaction, solicitud.CuentaOrigen, cancellationToken);
            var numeroDestino = await SiguienteMovimientoAsync(connection, transaction, solicitud.CuentaDestino, cancellationToken);
            await InsertarMovimientoTransferenciaAsync(connection, transaction, solicitud.CuentaOrigen,
                numeroOrigen, solicitud.CuentaDestino, "009", solicitud.Importe, idTransferencia, cancellationToken);
            await InsertarMovimientoTransferenciaAsync(connection, transaction, solicitud.CuentaDestino,
                numeroDestino, solicitud.CuentaOrigen, "008", solicitud.Importe, idTransferencia, cancellationToken);

            await transaction.CommitAsync(cancellationToken);
            return true;
        }
        catch (Exception error)
        {
            try { await transaction.RollbackAsync(CancellationToken.None); }
            catch (Exception rollbackError) { error.Data["RollbackError"] = rollbackError.Message; }
            throw;
        }
    }

    private static async Task<CuentaTransferencia?> LeerCuentaTransferenciaAsync(
        SqlConnection connection, SqlTransaction transaction, string codigo, CancellationToken cancellationToken)
    {
        await using var command = new SqlCommand(
            "SELECT chr_cliecodigo, chr_monecodigo, dec_cuensaldo, vch_cuenestado " +
            "FROM dbo.Cuenta WITH (UPDLOCK, HOLDLOCK) WHERE chr_cuencodigo = @cuenta;", connection, transaction);
        command.Parameters.Add("@cuenta", SqlDbType.Char, 8).Value = codigo;
        await using var reader = await command.ExecuteReaderAsync(cancellationToken);
        return await reader.ReadAsync(cancellationToken)
            ? new CuentaTransferencia(reader.GetString(0).TrimEnd(), reader.GetString(1).TrimEnd(),
                reader.GetDecimal(2), reader.GetString(3).TrimEnd())
            : null;
    }

    private static async Task<int> SiguienteMovimientoAsync(
        SqlConnection connection, SqlTransaction transaction, string cuenta, CancellationToken cancellationToken)
    {
        await using var command = new SqlCommand(
            "SELECT ISNULL(MAX(int_movinumero), 0) + 1 FROM dbo.Movimiento WITH (UPDLOCK, HOLDLOCK) " +
            "WHERE chr_cuencodigo = @cuenta;", connection, transaction);
        command.Parameters.Add("@cuenta", SqlDbType.Char, 8).Value = cuenta;
        return Convert.ToInt32(await command.ExecuteScalarAsync(cancellationToken));
    }

    private static async Task InsertarMovimientoTransferenciaAsync(
        SqlConnection connection, SqlTransaction transaction, string cuenta, int numero, string referencia,
        string tipo, decimal importe, Guid idTransferencia, CancellationToken cancellationToken)
    {
        await using var command = new SqlCommand(
            "INSERT INTO dbo.Movimiento " +
            "(chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, " +
            "dec_moviimporte, chr_cuenreferencia, id_transferencia) " +
            "VALUES (@cuenta, @numero, CONVERT(date, SYSUTCDATETIME()), '0001', @tipo, @importe, @referencia, @transferencia);",
            connection, transaction);
        command.Parameters.Add("@cuenta", SqlDbType.Char, 8).Value = cuenta;
        command.Parameters.Add("@numero", SqlDbType.Int).Value = numero;
        command.Parameters.Add("@tipo", SqlDbType.Char, 3).Value = tipo;
        command.Parameters.Add("@importe", SqlDbType.Decimal).Value = importe;
        command.Parameters["@importe"].Precision = 12;
        command.Parameters["@importe"].Scale = 2;
        command.Parameters.Add("@referencia", SqlDbType.Char, 8).Value = referencia;
        command.Parameters.Add("@transferencia", SqlDbType.UniqueIdentifier).Value = idTransferencia;
        await command.ExecuteNonQueryAsync(cancellationToken);
    }

    public async Task<IReadOnlyList<AgenciaResponse>> ListarAgenciasActivasAsync(CancellationToken cancellationToken)
    {
        const string sql = """
            SELECT chr_agencodigo, vch_agennombre, vch_agendireccion, vch_agenciudad,
                   vch_agenprovincia, ISNULL(vch_agentelefono, ''), ISNULL(vch_agencorreo, ''),
                   dec_agenlatitud, dec_agenlongitud, ISNULL(vch_agenhorario, ''),
                   ISNULL(vch_agenservicios, ''), vch_agenestado
            FROM dbo.Agencia
            WHERE vch_agenestado = 'ACTIVA'
            ORDER BY chr_agencodigo;
            """;
        var lista = new List<AgenciaResponse>();
        await using var connection = connectionFactory.CreateConnection();
        await connection.OpenAsync(cancellationToken);
        await using var cmd = new SqlCommand(sql, connection);
        await using var r = await cmd.ExecuteReaderAsync(cancellationToken);
        while (await r.ReadAsync(cancellationToken))
        {
            lista.Add(new AgenciaResponse(
                r.GetString(0).TrimEnd(), r.GetString(1), r.GetString(2), r.GetString(3),
                r.GetString(4), r.GetString(5), r.GetString(6), r.GetDecimal(7),
                r.GetDecimal(8), r.GetString(9), r.GetString(10), r.GetString(11)));
        }
        return lista;
    }

    public async Task<IReadOnlyList<EstablecimientoResponse>> ListarEstablecimientosAsync(CancellationToken cancellationToken)
    {
        const string sql = """
            SELECT e.int_estid, e.vch_estnombre, e.vch_estruc, e.vch_estdireccion,
                   ISNULL(e.vch_esttelefono, ''), ISNULL(e.vch_estcorreo, ''),
                   e.chr_cuencodigo, ISNULL(q.chr_qrtoken, ''), e.vch_estestado
            FROM dbo.Establecimiento e
            LEFT JOIN dbo.CodigoQR q ON q.int_estid = e.int_estid AND q.vch_qrestado = 'ACTIVO'
            WHERE e.vch_estestado = 'ACTIVO'
            ORDER BY e.int_estid;
            """;
        var lista = new List<EstablecimientoResponse>();
        await using var connection = connectionFactory.CreateConnection();
        await connection.OpenAsync(cancellationToken);
        await using var cmd = new SqlCommand(sql, connection);
        await using var r = await cmd.ExecuteReaderAsync(cancellationToken);
        while (await r.ReadAsync(cancellationToken))
        {
            lista.Add(new EstablecimientoResponse(
                r.GetInt32(0), r.GetString(1), r.GetString(2), r.GetString(3),
                r.GetString(4), r.GetString(5), r.GetString(6).TrimEnd(),
                r.GetString(7).TrimEnd(), r.GetString(8)));
        }
        return lista;
    }

    public async Task<PagoQrResponse> PagarConQrAsync(string codigoCliente, string cuentaOrigen, string tokenQr,
        decimal importe, string claveIdempotencia, CancellationToken cancellationToken)
    {
        var tokenLimpio = LimpiarTokenQr(tokenQr);
        await using var connection = connectionFactory.CreateConnection();
        await connection.OpenAsync(cancellationToken);
        await using var tx = (SqlTransaction)await connection.BeginTransactionAsync(IsolationLevel.ReadCommitted, cancellationToken);
        try
        {
            var existente = await BuscarPagoPorIdempotenciaAsync(connection, tx, claveIdempotencia, cancellationToken);
            if (existente is not null) { await tx.CommitAsync(cancellationToken); return existente; }

            int? idQr = null, idSolicitud = null;
            int idEst;
            string nombreEst, cuentaComercio;
            if (tokenLimpio.Length == LongitudTokenSolicitud)
            {
                // QR dinámico: el importe lo fija la solicitud en el servidor; el que envía el cliente se ignora.
                await using var cmd = new SqlCommand(
                    "SELECT s.int_solid, e.int_estid, e.vch_estnombre, e.chr_cuencodigo, s.dec_solimporte, s.bit_solpagada, " +
                    "CASE WHEN s.dtt_solexpiracion > SYSDATETIME() THEN 1 ELSE 0 END " +
                    "FROM dbo.SolicitudPagoQR s WITH (UPDLOCK, HOLDLOCK) JOIN dbo.Establecimiento e ON e.int_estid = s.int_estid " +
                    "WHERE s.chr_soltoken = @tok AND e.vch_estestado = 'ACTIVO';", connection, tx);
                cmd.Parameters.Add("@tok", SqlDbType.Char, LongitudTokenSolicitud).Value = tokenLimpio;
                await using var r = await cmd.ExecuteReaderAsync(cancellationToken);
                if (!await r.ReadAsync(cancellationToken))
                    throw new InvalidOperationException("La solicitud de pago no existe o el comercio no está activo.");
                if (r.GetBoolean(5)) throw new InvalidOperationException("Esta solicitud de pago ya fue pagada.");
                if (r.GetInt32(6) == 0) throw new InvalidOperationException("La solicitud de pago venció; pida al comercio un nuevo código.");
                idSolicitud = r.GetInt32(0);
                idEst = r.GetInt32(1);
                nombreEst = r.GetString(2);
                cuentaComercio = r.GetString(3).TrimEnd();
                importe = r.GetDecimal(4);
            }
            else
            {
                if (importe <= 0m) throw new ArgumentException("El importe debe ser mayor que cero.");
                await using var cmd = new SqlCommand(
                    "SELECT q.int_qrid, e.int_estid, e.vch_estnombre, e.chr_cuencodigo " +
                    "FROM dbo.CodigoQR q JOIN dbo.Establecimiento e ON e.int_estid = q.int_estid " +
                    "WHERE q.chr_qrtoken = @tok AND q.vch_qrestado = 'ACTIVO' AND e.vch_estestado = 'ACTIVO' " +
                    "AND (q.dtt_qrexpiracion IS NULL OR q.dtt_qrexpiracion > SYSDATETIME());", connection, tx);
                cmd.Parameters.Add("@tok", SqlDbType.Char, 36).Value = tokenLimpio;
                await using var r = await cmd.ExecuteReaderAsync(cancellationToken);
                if (!await r.ReadAsync(cancellationToken))
                    throw new InvalidOperationException("El código QR no existe, está inactivo o expiró.");
                idQr = r.GetInt32(0);
                idEst = r.GetInt32(1);
                nombreEst = r.GetString(2);
                cuentaComercio = r.GetString(3).TrimEnd();
            }

            if (cuentaOrigen == cuentaComercio)
                throw new InvalidOperationException("La cuenta origen no puede ser la misma cuenta comercial.");

            var bloqueadas = new Dictionary<string, CuentaTransferencia>();
            foreach (var cod in new[] { cuentaOrigen, cuentaComercio }.OrderBy(c => c, StringComparer.Ordinal))
            {
                var c = await BloquearCuentaQrAsync(connection, tx, cod, cancellationToken)
                    ?? throw new InvalidOperationException($"Cuenta no encontrada o inactiva: {cod}");
                bloqueadas[cod] = c;
            }

            var origen = bloqueadas[cuentaOrigen];
            if (origen.CodigoCliente != codigoCliente)
                throw new InvalidOperationException("La cuenta origen no pertenece al cliente autenticado.");
            var comercio = bloqueadas[cuentaComercio];
            if (origen.Estado != "ACTIVO" || comercio.Estado != "ACTIVO")
                throw new InvalidOperationException("La cuenta origen o la cuenta del comercio no está activa.");
            // Sin conversión: el importe se debita y acredita tal cual, así que ambas cuentas deben tener la misma moneda.
            if (origen.Moneda != comercio.Moneda)
                throw new InvalidOperationException(
                    $"El comercio recibe pagos en {CodigoMoneda(comercio.Moneda)}; pague desde una cuenta en esa moneda.");
            if (origen.Saldo < importe)
                throw new InvalidOperationException("Saldo insuficiente para realizar el pago QR.");

            var moneda = CodigoMoneda(origen.Moneda);
            var referencia = "QR-" + Guid.NewGuid().ToString("N")[..8].ToUpperInvariant();

            await ActualizarSaldoQrAsync(connection, tx, cuentaOrigen, -importe, cancellationToken);
            await ActualizarSaldoQrAsync(connection, tx, cuentaComercio, importe, cancellationToken);

            var movOrig = await SiguienteMovimientoAsync(connection, tx, cuentaOrigen, cancellationToken);
            await InsertarMovimientoQrAsync(connection, tx, cuentaOrigen, movOrig, cuentaComercio, "004", importe, cancellationToken);

            var movDest = await SiguienteMovimientoAsync(connection, tx, cuentaComercio, cancellationToken);
            await InsertarMovimientoQrAsync(connection, tx, cuentaComercio, movDest, cuentaOrigen, "003", importe, cancellationToken);

            await using (var cmd = new SqlCommand(
                "INSERT INTO dbo.PagoQR (vch_pagoreferencia, chr_cliecodigo, chr_cuenorigen, int_estid, int_qrid, " +
                "int_solid, dec_pagoimporte, vch_pagomoneda, vch_pagoestado, vch_pagoidempotencia) OUTPUT INSERTED.int_pagoid " +
                "VALUES (@ref, @cli, @orig, @est, @qr, @sol, @imp, @mon, 'PAGADO', @idemp);", connection, tx))
            {
                cmd.Parameters.Add("@ref", SqlDbType.VarChar, 50).Value = referencia;
                cmd.Parameters.Add("@cli", SqlDbType.Char, 5).Value = codigoCliente;
                cmd.Parameters.Add("@orig", SqlDbType.Char, 8).Value = cuentaOrigen;
                cmd.Parameters.Add("@est", SqlDbType.Int).Value = idEst;
                cmd.Parameters.Add("@qr", SqlDbType.Int).Value = (object?)idQr ?? DBNull.Value;
                cmd.Parameters.Add("@sol", SqlDbType.Int).Value = (object?)idSolicitud ?? DBNull.Value;
                cmd.Parameters.Add("@imp", SqlDbType.Decimal).Value = importe;
                cmd.Parameters["@imp"].Precision = 12;
                cmd.Parameters["@imp"].Scale = 2;
                cmd.Parameters.Add("@mon", SqlDbType.VarChar, 3).Value = moneda;
                cmd.Parameters.Add("@idemp", SqlDbType.VarChar, 64).Value = claveIdempotencia;
                var idPago = (int)(await cmd.ExecuteScalarAsync(cancellationToken))!;
                if (idSolicitud is not null)
                {
                    await using var marcar = new SqlCommand(
                        "UPDATE dbo.SolicitudPagoQR SET bit_solpagada = 1, int_pagoid = @pago WHERE int_solid = @sol;", connection, tx);
                    marcar.Parameters.Add("@pago", SqlDbType.Int).Value = idPago;
                    marcar.Parameters.Add("@sol", SqlDbType.Int).Value = idSolicitud;
                    await marcar.ExecuteNonQueryAsync(cancellationToken);
                }
            }

            await tx.CommitAsync(cancellationToken);
            return new PagoQrResponse(referencia, cuentaOrigen, nombreEst, importe, moneda, "PAGADO",
                DateTime.Now.ToString("yyyy-MM-ddTHH:mm:ss"));
        }
        catch
        {
            await tx.RollbackAsync(cancellationToken);
            throw;
        }
    }

    public async Task<IReadOnlyList<PagoQrResponse>> ListarPagosQrAsync(string codigoCliente, CancellationToken cancellationToken)
    {
        const string sql = """
            SELECT p.vch_pagoreferencia, p.chr_cuenorigen, e.vch_estnombre,
                   p.dec_pagoimporte, p.vch_pagomoneda, p.vch_pagoestado, p.dtt_pagofecha
            FROM dbo.PagoQR p
            JOIN dbo.Establecimiento e ON e.int_estid = p.int_estid
            WHERE p.chr_cliecodigo = @cli
            ORDER BY p.int_pagoid DESC;
            """;
        var lista = new List<PagoQrResponse>();
        await using var connection = connectionFactory.CreateConnection();
        await connection.OpenAsync(cancellationToken);
        await using var cmd = new SqlCommand(sql, connection);
        cmd.Parameters.Add("@cli", SqlDbType.Char, 5).Value = codigoCliente;
        await using var r = await cmd.ExecuteReaderAsync(cancellationToken);
        while (await r.ReadAsync(cancellationToken))
        {
            lista.Add(new PagoQrResponse(
                r.GetString(0), r.GetString(1).TrimEnd(), r.GetString(2),
                r.GetDecimal(3), r.GetString(4), r.GetString(5),
                r.GetDateTime(6).ToString("yyyy-MM-ddTHH:mm:ss")));
        }
        return lista;
    }

    public async Task<bool> AnularPagoQrAsync(string codigoCliente, string referencia, CancellationToken cancellationToken)
    {
        await using var connection = connectionFactory.CreateConnection();
        await connection.OpenAsync(cancellationToken);
        await using var tx = (SqlTransaction)await connection.BeginTransactionAsync(IsolationLevel.ReadCommitted, cancellationToken);
        try
        {
            string cuentaOrigen, cuentaComercio;
            decimal importe;
            await using (var cmd = new SqlCommand(
                "SELECT p.chr_cuenorigen, e.chr_cuencodigo, p.dec_pagoimporte, p.vch_pagoestado " +
                "FROM dbo.PagoQR p WITH (UPDLOCK, HOLDLOCK) " +
                "JOIN dbo.Establecimiento e ON e.int_estid = p.int_estid " +
                "WHERE p.vch_pagoreferencia = @ref AND p.chr_cliecodigo = @cli;", connection, tx))
            {
                cmd.Parameters.Add("@ref", SqlDbType.VarChar, 50).Value = referencia;
                cmd.Parameters.Add("@cli", SqlDbType.Char, 5).Value = codigoCliente;
                await using var r = await cmd.ExecuteReaderAsync(cancellationToken);
                if (!await r.ReadAsync(cancellationToken) || r.GetString(3) != "PAGADO") { await tx.RollbackAsync(cancellationToken); return false; }
                cuentaOrigen = r.GetString(0).TrimEnd();
                cuentaComercio = r.GetString(1).TrimEnd();
                importe = r.GetDecimal(2);
            }

            var monedas = new Dictionary<string, string>();
            foreach (var cod in new[] { cuentaOrigen, cuentaComercio }.OrderBy(c => c, StringComparer.Ordinal))
            {
                var c = await BloquearCuentaQrAsync(connection, tx, cod, cancellationToken);
                if (c is null || (cod == cuentaComercio && c.Saldo < importe))
                {
                    await tx.RollbackAsync(cancellationToken); return false;
                }
                monedas[cod] = c.Moneda;
            }
            // Un pago hecho cuando el comercio cobraba en otra moneda no se revierte contra su cuenta actual.
            if (monedas[cuentaOrigen] != monedas[cuentaComercio]) { await tx.RollbackAsync(cancellationToken); return false; }

            await ActualizarSaldoQrAsync(connection, tx, cuentaComercio, -importe, cancellationToken);
            await ActualizarSaldoQrAsync(connection, tx, cuentaOrigen, importe, cancellationToken);

            var movCom = await SiguienteMovimientoAsync(connection, tx, cuentaComercio, cancellationToken);
            await InsertarMovimientoQrAsync(connection, tx, cuentaComercio, movCom, cuentaOrigen, "004", importe, cancellationToken);

            var movCli = await SiguienteMovimientoAsync(connection, tx, cuentaOrigen, cancellationToken);
            await InsertarMovimientoQrAsync(connection, tx, cuentaOrigen, movCli, cuentaComercio, "003", importe, cancellationToken);

            await using (var cmd = new SqlCommand(
                "UPDATE dbo.PagoQR SET vch_pagoestado = 'ANULADO' WHERE vch_pagoreferencia = @ref;", connection, tx))
            {
                cmd.Parameters.Add("@ref", SqlDbType.VarChar, 50).Value = referencia;
                await cmd.ExecuteNonQueryAsync(cancellationToken);
            }

            await tx.CommitAsync(cancellationToken);
            return true;
        }
        catch
        {
            await tx.RollbackAsync(cancellationToken);
            throw;
        }
    }

    private static async Task<PagoQrResponse?> BuscarPagoPorIdempotenciaAsync(SqlConnection connection, SqlTransaction tx, string clave, CancellationToken cancellationToken)
    {
        if (string.IsNullOrWhiteSpace(clave)) return null;
        await using var cmd = new SqlCommand(
            "SELECT p.vch_pagoreferencia, p.chr_cuenorigen, e.vch_estnombre, " +
            "p.dec_pagoimporte, p.vch_pagomoneda, p.vch_pagoestado, p.dtt_pagofecha " +
            "FROM dbo.PagoQR p JOIN dbo.Establecimiento e ON e.int_estid = p.int_estid " +
            "WHERE p.vch_pagoidempotencia = @idemp;", connection, tx);
        cmd.Parameters.Add("@idemp", SqlDbType.VarChar, 64).Value = clave;
        await using var r = await cmd.ExecuteReaderAsync(cancellationToken);
        if (!await r.ReadAsync(cancellationToken)) return null;
        return new PagoQrResponse(r.GetString(0), r.GetString(1).TrimEnd(), r.GetString(2),
            r.GetDecimal(3), r.GetString(4), r.GetString(5), r.GetDateTime(6).ToString("yyyy-MM-ddTHH:mm:ss"));
    }

    private static async Task ActualizarSaldoQrAsync(SqlConnection connection, SqlTransaction tx, string cuenta, decimal delta, CancellationToken cancellationToken)
    {
        await using var cmd = new SqlCommand(
            "UPDATE dbo.Cuenta SET dec_cuensaldo = dec_cuensaldo + @delta, int_cuencontmov = int_cuencontmov + 1 " +
            "WHERE chr_cuencodigo = @cuenta AND vch_cuenestado = N'ACTIVO';", connection, tx);
        cmd.Parameters.Add("@delta", SqlDbType.Decimal).Value = delta;
        cmd.Parameters["@delta"].Precision = 12;
        cmd.Parameters["@delta"].Scale = 2;
        cmd.Parameters.Add("@cuenta", SqlDbType.Char, 8).Value = cuenta;
        if (await cmd.ExecuteNonQueryAsync(cancellationToken) != 1) throw new InvalidOperationException("No se pudo actualizar la cuenta.");
    }

    private static async Task InsertarMovimientoQrAsync(SqlConnection connection, SqlTransaction tx,
        string cuenta, int numero, string referencia, string tipo, decimal importe, CancellationToken cancellationToken)
    {
        await using var cmd = new SqlCommand(
            "INSERT INTO dbo.Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, " +
            "chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) " +
            "VALUES (@cuenta, @numero, CONVERT(date, SYSUTCDATETIME()), '0001', @tipo, @importe, @referencia);",
            connection, tx);
        cmd.Parameters.Add("@cuenta", SqlDbType.Char, 8).Value = cuenta;
        cmd.Parameters.Add("@numero", SqlDbType.Int).Value = numero;
        cmd.Parameters.Add("@tipo", SqlDbType.Char, 3).Value = tipo;
        cmd.Parameters.Add("@importe", SqlDbType.Decimal).Value = importe;
        cmd.Parameters["@importe"].Precision = 12;
        cmd.Parameters["@importe"].Scale = 2;
        cmd.Parameters.Add("@referencia", SqlDbType.Char, 8).Value = referencia;
        await cmd.ExecuteNonQueryAsync(cancellationToken);
    }

    /// <summary>Token de una SolicitudPagoQR: 32 bytes aleatorios en hexadecimal.</summary>
    public const int LongitudTokenSolicitud = 64;

    private static string LimpiarTokenQr(string tokenQr)
    {
        var t = (tokenQr ?? string.Empty).Trim();
        return t.StartsWith("EUREKABANK|PAY|", StringComparison.Ordinal)
            ? t["EUREKABANK|PAY|".Length..].Trim()
            : t;
    }

    private static async Task<CuentaTransferencia?> BloquearCuentaQrAsync(
        SqlConnection connection, SqlTransaction transaction, string codigo, CancellationToken cancellationToken)
    {
        await using var command = new SqlCommand(
            "SELECT chr_cliecodigo, chr_monecodigo, dec_cuensaldo, vch_cuenestado " +
            "FROM dbo.Cuenta WITH (UPDLOCK, HOLDLOCK) WHERE chr_cuencodigo = @cuenta;", connection, transaction);
        command.Parameters.Add("@cuenta", SqlDbType.Char, 8).Value = codigo;
        await using var reader = await command.ExecuteReaderAsync(cancellationToken);
        return await reader.ReadAsync(cancellationToken)
            ? new CuentaTransferencia(reader.GetString(0).TrimEnd(), reader.GetString(1).TrimEnd(),
                reader.GetDecimal(2), reader.GetString(3).TrimEnd())
            : null;
    }

    public async Task<PerfilResponse?> ObtenerPerfilAsync(string codigoCliente, string usuario, string rol, CancellationToken cancellationToken)
    {
        const string sql = """
            SELECT vch_clienombre, vch_cliepaterno, vch_cliematerno, chr_cliedni, vch_clieciudad,
                   vch_cliedireccion, ISNULL(vch_clietelefono, ''), ISNULL(vch_clieemail, '')
            FROM dbo.Cliente WHERE chr_cliecodigo = @cli;
            """;
        await using var connection = connectionFactory.CreateConnection();
        await connection.OpenAsync(cancellationToken);
        await using var cmd = new SqlCommand(sql, connection);
        cmd.Parameters.Add("@cli", SqlDbType.Char, 5).Value = codigoCliente;
        await using var r = await cmd.ExecuteReaderAsync(cancellationToken);
        if (!await r.ReadAsync(cancellationToken)) return null;
        var nombre = $"{r.GetString(0).Trim()} {r.GetString(1).Trim()} {r.GetString(2).Trim()}".Trim();
        return new PerfilResponse(codigoCliente, usuario, nombre, r.GetString(3).Trim(), r.GetString(4).Trim(),
            r.GetString(5).Trim(), r.GetString(6).Trim(), r.GetString(7).Trim(), rol);
    }

    public async Task<EstablecimientoResponse> RegistrarEstablecimientoAsync(RegistrarEstablecimientoRequest s, CancellationToken cancellationToken)
    {
        await using var connection = connectionFactory.CreateConnection();
        await connection.OpenAsync(cancellationToken);
        await using var tx = (SqlTransaction)await connection.BeginTransactionAsync(IsolationLevel.Serializable, cancellationToken);
        try
        {
            var cuenta = await BloquearCuentaQrAsync(connection, tx, s.CuentaReceptora!, cancellationToken);
            if (cuenta is null || cuenta.Estado != "ACTIVO")
                throw new ArgumentException("La cuenta receptora no existe o no está ACTIVA.");

            await using (var cmd = new SqlCommand(
                "SELECT SUM(CASE WHEN vch_estruc = @ruc THEN 1 ELSE 0 END), SUM(CASE WHEN chr_cuencodigo = @cuenta THEN 1 ELSE 0 END) " +
                "FROM dbo.Establecimiento WITH (UPDLOCK, HOLDLOCK);", connection, tx))
            {
                cmd.Parameters.Add("@ruc", SqlDbType.VarChar, 20).Value = s.Ruc;
                cmd.Parameters.Add("@cuenta", SqlDbType.Char, 8).Value = s.CuentaReceptora;
                await using var r = await cmd.ExecuteReaderAsync(cancellationToken);
                await r.ReadAsync(cancellationToken);
                if (!r.IsDBNull(0) && r.GetInt32(0) > 0) throw new ArgumentException("Ya existe un comercio con ese RUC.");
                if (!r.IsDBNull(1) && r.GetInt32(1) > 0) throw new ArgumentException("La cuenta receptora ya está asignada a otro comercio.");
            }

            int idEst;
            await using (var cmd = new SqlCommand(
                "INSERT INTO dbo.Establecimiento (vch_estnombre, vch_estruc, vch_estdireccion, vch_esttelefono, vch_estcorreo, chr_cuencodigo, vch_estestado) " +
                "OUTPUT INSERTED.int_estid VALUES (@nom, @ruc, @dir, @tel, @cor, @cuenta, 'ACTIVO');", connection, tx))
            {
                cmd.Parameters.Add("@nom", SqlDbType.VarChar, 120).Value = s.Nombre;
                cmd.Parameters.Add("@ruc", SqlDbType.VarChar, 20).Value = s.Ruc;
                cmd.Parameters.Add("@dir", SqlDbType.VarChar, 200).Value = s.Direccion;
                cmd.Parameters.Add("@tel", SqlDbType.VarChar, 20).Value = string.IsNullOrEmpty(s.Telefono) ? DBNull.Value : s.Telefono;
                cmd.Parameters.Add("@cor", SqlDbType.VarChar, 120).Value = string.IsNullOrEmpty(s.Correo) ? DBNull.Value : s.Correo;
                cmd.Parameters.Add("@cuenta", SqlDbType.Char, 8).Value = s.CuentaReceptora;
                idEst = (int)(await cmd.ExecuteScalarAsync(cancellationToken))!;
            }

            var token = Guid.NewGuid().ToString();
            await InsertarCodigoQrAsync(connection, tx, idEst, token, cancellationToken);
            await tx.CommitAsync(cancellationToken);
            return new EstablecimientoResponse(idEst, s.Nombre!, s.Ruc!, s.Direccion!, s.Telefono ?? "", s.Correo ?? "",
                s.CuentaReceptora!, token, "ACTIVO");
        }
        catch
        {
            await tx.RollbackAsync(cancellationToken);
            throw;
        }
    }

    public async Task<CodigoQrResponse> EmitirCodigoQrAsync(int idEstablecimiento, CancellationToken cancellationToken)
    {
        await using var connection = connectionFactory.CreateConnection();
        await connection.OpenAsync(cancellationToken);
        await using var tx = (SqlTransaction)await connection.BeginTransactionAsync(IsolationLevel.ReadCommitted, cancellationToken);
        try
        {
            string nombre;
            await using (var cmd = new SqlCommand(
                "SELECT vch_estnombre FROM dbo.Establecimiento WITH (UPDLOCK, HOLDLOCK) WHERE int_estid = @id AND vch_estestado = 'ACTIVO';",
                connection, tx))
            {
                cmd.Parameters.Add("@id", SqlDbType.Int).Value = idEstablecimiento;
                nombre = await cmd.ExecuteScalarAsync(cancellationToken) as string
                    ?? throw new ArgumentException("El comercio no existe o no está activo.");
            }

            // Un comercio tiene un solo QR activo: el nuevo reemplaza al anterior (igual que TG 2.3).
            await using (var cmd = new SqlCommand(
                "UPDATE dbo.CodigoQR SET vch_qrestado = 'INACTIVO' WHERE int_estid = @id AND vch_qrestado = 'ACTIVO';", connection, tx))
            {
                cmd.Parameters.Add("@id", SqlDbType.Int).Value = idEstablecimiento;
                await cmd.ExecuteNonQueryAsync(cancellationToken);
            }

            var token = Guid.NewGuid().ToString();
            var (idQr, creacion) = await InsertarCodigoQrAsync(connection, tx, idEstablecimiento, token, cancellationToken);
            await tx.CommitAsync(cancellationToken);
            return new CodigoQrResponse(idQr, idEstablecimiento, nombre, token, "ACTIVO",
                creacion.ToString("yyyy-MM-ddTHH:mm:ss"), "");
        }
        catch
        {
            await tx.RollbackAsync(cancellationToken);
            throw;
        }
    }

    public async Task<IReadOnlyList<CodigoQrResponse>> ListarCodigosQrAsync(CancellationToken cancellationToken)
    {
        const string sql = """
            SELECT q.int_qrid, q.int_estid, e.vch_estnombre, q.chr_qrtoken, q.vch_qrestado, q.dtt_qrcreacion, q.dtt_qrexpiracion
            FROM dbo.CodigoQR q JOIN dbo.Establecimiento e ON e.int_estid = q.int_estid
            ORDER BY q.int_qrid DESC;
            """;
        var lista = new List<CodigoQrResponse>();
        await using var connection = connectionFactory.CreateConnection();
        await connection.OpenAsync(cancellationToken);
        await using var cmd = new SqlCommand(sql, connection);
        await using var r = await cmd.ExecuteReaderAsync(cancellationToken);
        while (await r.ReadAsync(cancellationToken))
        {
            lista.Add(new CodigoQrResponse(r.GetInt32(0), r.GetInt32(1), r.GetString(2), r.GetString(3).TrimEnd(),
                r.GetString(4), r.GetDateTime(5).ToString("yyyy-MM-ddTHH:mm:ss"),
                r.IsDBNull(6) ? "" : r.GetDateTime(6).ToString("yyyy-MM-ddTHH:mm:ss")));
        }
        return lista;
    }

    public async Task<EstablecimientoResponse?> BuscarEstablecimientoPorTokenAsync(string tokenQr, CancellationToken cancellationToken)
    {
        const string sql = """
            SELECT e.int_estid, e.vch_estnombre, e.vch_estruc, e.vch_estdireccion,
                   ISNULL(e.vch_esttelefono, ''), ISNULL(e.vch_estcorreo, ''),
                   e.chr_cuencodigo, q.chr_qrtoken, e.vch_estestado
            FROM dbo.CodigoQR q JOIN dbo.Establecimiento e ON e.int_estid = q.int_estid
            WHERE q.chr_qrtoken = @tok AND q.vch_qrestado = 'ACTIVO' AND e.vch_estestado = 'ACTIVO'
              AND (q.dtt_qrexpiracion IS NULL OR q.dtt_qrexpiracion > SYSDATETIME())
            UNION ALL
            SELECT e.int_estid, e.vch_estnombre, e.vch_estruc, e.vch_estdireccion,
                   ISNULL(e.vch_esttelefono, ''), ISNULL(e.vch_estcorreo, ''),
                   e.chr_cuencodigo, s.chr_soltoken, e.vch_estestado
            FROM dbo.SolicitudPagoQR s JOIN dbo.Establecimiento e ON e.int_estid = s.int_estid
            WHERE s.chr_soltoken = @tok AND e.vch_estestado = 'ACTIVO';
            """;
        await using var connection = connectionFactory.CreateConnection();
        await connection.OpenAsync(cancellationToken);
        await using var cmd = new SqlCommand(sql, connection);
        cmd.Parameters.Add("@tok", SqlDbType.VarChar, LongitudTokenSolicitud).Value = LimpiarTokenQr(tokenQr);
        await using var r = await cmd.ExecuteReaderAsync(cancellationToken);
        return await r.ReadAsync(cancellationToken)
            ? new EstablecimientoResponse(r.GetInt32(0), r.GetString(1), r.GetString(2), r.GetString(3),
                r.GetString(4), r.GetString(5), r.GetString(6).TrimEnd(), r.GetString(7).TrimEnd(), r.GetString(8))
            : null;
    }

    public async Task<ComprobanteQrResponse?> ObtenerComprobanteQrAsync(string codigoCliente, string referencia, CancellationToken cancellationToken)
    {
        const string sql = """
            SELECT p.vch_pagoreferencia, p.dtt_pagofecha, e.vch_estnombre, e.vch_estruc, p.chr_cuenorigen,
                   e.chr_cuencodigo, p.dec_pagoimporte, p.vch_pagomoneda, p.vch_pagoestado
            FROM dbo.PagoQR p JOIN dbo.Establecimiento e ON e.int_estid = p.int_estid
            WHERE p.vch_pagoreferencia = @ref AND p.chr_cliecodigo = @cli;
            """;
        await using var connection = connectionFactory.CreateConnection();
        await connection.OpenAsync(cancellationToken);
        await using var cmd = new SqlCommand(sql, connection);
        cmd.Parameters.Add("@ref", SqlDbType.VarChar, 50).Value = referencia;
        cmd.Parameters.Add("@cli", SqlDbType.Char, 5).Value = codigoCliente;
        await using var r = await cmd.ExecuteReaderAsync(cancellationToken);
        return await r.ReadAsync(cancellationToken)
            ? new ComprobanteQrResponse(r.GetString(0), r.GetDateTime(1).ToString("yyyy-MM-ddTHH:mm:ss"),
                r.GetString(2), r.GetString(3), r.GetString(4).TrimEnd(), r.GetString(5).TrimEnd(),
                r.GetDecimal(6), r.GetString(7), r.GetString(8))
            : null;
    }

    private static async Task<(int IdQr, DateTime Creacion)> InsertarCodigoQrAsync(SqlConnection connection, SqlTransaction tx, int idEstablecimiento,
        string token, CancellationToken cancellationToken)
    {
        await using var cmd = new SqlCommand(
            "INSERT INTO dbo.CodigoQR (int_estid, chr_qrtoken, vch_qrestado) OUTPUT INSERTED.int_qrid, INSERTED.dtt_qrcreacion VALUES (@id, @tok, 'ACTIVO');",
            connection, tx);
        cmd.Parameters.Add("@id", SqlDbType.Int).Value = idEstablecimiento;
        cmd.Parameters.Add("@tok", SqlDbType.Char, 36).Value = token;
        await using var r = await cmd.ExecuteReaderAsync(cancellationToken);
        await r.ReadAsync(cancellationToken);
        return (r.GetInt32(0), r.GetDateTime(1));
    }

    private static string CodigoMoneda(string codigo) => codigo switch
    {
        "01" => "PEN",
        "02" => "USD",
        "03" => "EUR",
        _ => codigo
    };

    private sealed record CuentaTransferencia(string CodigoCliente, string Moneda, decimal Saldo, string Estado);
}
