using System.Data;
using ec.edu.monster.Conexion;
using ec.edu.monster.Modelos;
using Microsoft.Data.SqlClient;

namespace ec.edu.monster.Repositorios;

public sealed class EurekaBankRepository(ConexionDb conexiones)
{
    private const string TipoDeposito = "003";
    private const string EmpleadoDeposito = "0001";
    private const string TipoRetiro = "004";
    private const string EmpleadoRetiro = "0001";

    public async Task<string?> ObtenerHashAsync(string usuario)
    {
        await using var conexion = conexiones.CrearConexion();
        await conexion.OpenAsync();
        await using var comando = new SqlCommand("SELECT contrasena FROM dbo.Credenciales WHERE usuario = @usuario", conexion);
        comando.Parameters.Add("@usuario", System.Data.SqlDbType.VarChar, 30).Value = usuario;
        return (await comando.ExecuteScalarAsync() as string)?.Trim();
    }

    public async Task<CredencialUsuario?> ObtenerCredencialAsync(string usuario)
    {
        await using var conexion = conexiones.CrearConexion();
        await conexion.OpenAsync();
        await using var comando = new SqlCommand(
            "SELECT contrasena, chr_cliecodigo, vch_rol FROM dbo.Credenciales WHERE usuario = @usuario", conexion);
        comando.Parameters.Add("@usuario", SqlDbType.VarChar, 30).Value = usuario;
        await using var lector = await comando.ExecuteReaderAsync();
        return await lector.ReadAsync()
            ? new CredencialUsuario(lector.GetString(0).Trim(), lector.IsDBNull(1) ? null : lector.GetString(1).TrimEnd(), lector.GetString(2).Trim())
            : null;
    }

    public async Task<List<Cuenta>> TraerCuentasAsync(string codigoCliente)
    {
        const string sql = "SELECT chr_cuencodigo, chr_monecodigo, dec_cuensaldo FROM dbo.Cuenta "
            + "WHERE chr_cliecodigo = @cliente AND vch_cuenestado = 'ACTIVO' ORDER BY chr_cuencodigo";
        var cuentas = new List<Cuenta>();
        await using var conexion = conexiones.CrearConexion();
        await conexion.OpenAsync();
        await using var comando = new SqlCommand(sql, conexion);
        comando.Parameters.Add("@cliente", SqlDbType.Char, 5).Value = codigoCliente;
        await using var lector = await comando.ExecuteReaderAsync();
        while (await lector.ReadAsync())
            cuentas.Add(new Cuenta(lector.GetString(0).TrimEnd(), lector.GetString(1).TrimEnd(), lector.GetDecimal(2)));
        return cuentas;
    }

    public async Task<List<Movimiento>> TraerMovimientosAsync(string cuenta, string codigoCliente)
    {
        const string sql = "SELECT m.chr_cuencodigo, m.int_movinumero, m.dtt_movifecha, t.vch_tipodescripcion, t.vch_tipoaccion, m.dec_moviimporte, m.chr_cuenreferencia "
            + "FROM dbo.Movimiento m INNER JOIN dbo.TipoMovimiento t ON t.chr_tipocodigo = m.chr_tipocodigo "
            + "INNER JOIN dbo.Cuenta c ON c.chr_cuencodigo = m.chr_cuencodigo "
            + "WHERE m.chr_cuencodigo = @cuenta AND c.chr_cliecodigo = @cliente AND c.vch_cuenestado = 'ACTIVO' "
            + "ORDER BY m.int_movinumero DESC";
        var movimientos = new List<Movimiento>();
        await using var conexion = conexiones.CrearConexion();
        await conexion.OpenAsync();
        await using var comando = new SqlCommand(sql, conexion);
        comando.Parameters.Add("@cuenta", System.Data.SqlDbType.Char, 8).Value = cuenta;
        comando.Parameters.Add("@cliente", System.Data.SqlDbType.Char, 5).Value = codigoCliente;
        await using var lector = await comando.ExecuteReaderAsync();
        while (await lector.ReadAsync())
        {
            movimientos.Add(new Movimiento
            {
                Cuenta = lector.GetString(0).TrimEnd(),
                Nromov = lector.GetInt32(1),
                Fecha = lector.GetDateTime(2),
                Tipo = lector.GetString(3),
                Accion = lector.GetString(4),
                Importe = lector.GetDecimal(5),
                CuentaReferencia = lector.IsDBNull(6) ? null : lector.GetString(6).TrimEnd()
            });
        }
        return movimientos;
    }

    public async Task RegistrarDepositoAsync(string cuenta, decimal importe, string codigoCliente)
    {
        await using var conexion = conexiones.CrearConexion();
        await conexion.OpenAsync();
        await using var transaccion = (SqlTransaction)await conexion.BeginTransactionAsync(IsolationLevel.Serializable);
        try
        {
            decimal saldo;
            await using (var comando = new SqlCommand("SELECT dec_cuensaldo FROM dbo.Cuenta WITH (UPDLOCK, HOLDLOCK) WHERE chr_cuencodigo = @cuenta AND chr_cliecodigo = @cliente AND vch_cuenestado = 'ACTIVO'", conexion, transaccion))
            {
                comando.Parameters.Add("@cuenta", System.Data.SqlDbType.Char, 8).Value = cuenta;
                comando.Parameters.Add("@cliente", System.Data.SqlDbType.Char, 5).Value = codigoCliente;
                var resultado = await comando.ExecuteScalarAsync();
                if (resultado is null or DBNull) throw new InvalidOperationException("La cuenta no existe o no está activa.");
                saldo = (decimal)resultado;
            }

            int siguienteMovimiento;
            await using (var comando = new SqlCommand("SELECT COALESCE(MAX(int_movinumero), 0) + 1 FROM dbo.Movimiento WHERE chr_cuencodigo = @cuenta", conexion, transaccion))
            {
                comando.Parameters.Add("@cuenta", System.Data.SqlDbType.Char, 8).Value = cuenta;
                siguienteMovimiento = Convert.ToInt32(await comando.ExecuteScalarAsync(), System.Globalization.CultureInfo.InvariantCulture);
            }

            await using (var comando = new SqlCommand("UPDATE dbo.Cuenta SET dec_cuensaldo = @saldo, int_cuencontmov = int_cuencontmov + 1 WHERE chr_cuencodigo = @cuenta AND vch_cuenestado = 'ACTIVO'", conexion, transaccion))
            {
                comando.Parameters.Add("@saldo", System.Data.SqlDbType.Decimal).Value = saldo + importe;
                comando.Parameters["@saldo"].Precision = 12;
                comando.Parameters["@saldo"].Scale = 2;
                comando.Parameters.Add("@cuenta", System.Data.SqlDbType.Char, 8).Value = cuenta;
                if (await comando.ExecuteNonQueryAsync() != 1) throw new InvalidOperationException("No se pudo actualizar el saldo.");
            }

            await using (var comando = new SqlCommand("INSERT INTO dbo.Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte) VALUES (@cuenta, @numero, CONVERT(date, GETDATE()), @empleado, @tipo, @importe)", conexion, transaccion))
            {
                comando.Parameters.Add("@cuenta", System.Data.SqlDbType.Char, 8).Value = cuenta;
                comando.Parameters.Add("@numero", System.Data.SqlDbType.Int).Value = siguienteMovimiento;
                comando.Parameters.Add("@empleado", System.Data.SqlDbType.Char, 4).Value = EmpleadoDeposito;
                comando.Parameters.Add("@tipo", System.Data.SqlDbType.Char, 3).Value = TipoDeposito;
                comando.Parameters.Add("@importe", System.Data.SqlDbType.Decimal).Value = importe;
                comando.Parameters["@importe"].Precision = 12;
                comando.Parameters["@importe"].Scale = 2;
                await comando.ExecuteNonQueryAsync();
            }

            await transaccion.CommitAsync();
        }
        catch (Exception excepcion)
        {
            try { await transaccion.RollbackAsync(); }
            catch (Exception errorRollback) { excepcion.Data["ErrorRollback"] = errorRollback; }
            throw;
        }
    }

    
    public async Task RegistrarRetiroAsync(string cuenta, decimal importe, string codigoCliente)
    {
        if (importe <= 0) throw new ArgumentOutOfRangeException(nameof(importe), "El importe debe ser positivo.");
        await using var conexion = conexiones.CrearConexion();
        await conexion.OpenAsync();
        await using var transaccion = (SqlTransaction)await conexion.BeginTransactionAsync(IsolationLevel.Serializable);
        try
        {
            decimal saldo;
            await using (var comando = new SqlCommand("SELECT dec_cuensaldo FROM dbo.Cuenta WITH (UPDLOCK, HOLDLOCK) WHERE chr_cuencodigo = @cuenta AND chr_cliecodigo = @cliente AND vch_cuenestado = 'ACTIVO'", conexion, transaccion))
            {
                comando.Parameters.Add("@cuenta", System.Data.SqlDbType.Char, 8).Value = cuenta;
                comando.Parameters.Add("@cliente", System.Data.SqlDbType.Char, 5).Value = codigoCliente;
                var resultado = await comando.ExecuteScalarAsync();
                if (resultado is null or DBNull) throw new InvalidOperationException("La cuenta no existe o no está activa.");
                saldo = (decimal)resultado;
            }

            if (saldo < importe) throw new InvalidOperationException("Saldo insuficiente para realizar el retiro.");

            int siguienteMovimiento;
            await using (var comando = new SqlCommand("SELECT COALESCE(MAX(int_movinumero), 0) + 1 FROM dbo.Movimiento WHERE chr_cuencodigo = @cuenta", conexion, transaccion))
            {
                comando.Parameters.Add("@cuenta", System.Data.SqlDbType.Char, 8).Value = cuenta;
                siguienteMovimiento = Convert.ToInt32(await comando.ExecuteScalarAsync(), System.Globalization.CultureInfo.InvariantCulture);
            }

            await using (var comando = new SqlCommand("UPDATE dbo.Cuenta SET dec_cuensaldo = @saldo, int_cuencontmov = int_cuencontmov + 1 WHERE chr_cuencodigo = @cuenta AND vch_cuenestado = 'ACTIVO'", conexion, transaccion))
            {
                comando.Parameters.Add("@saldo", System.Data.SqlDbType.Decimal).Value = saldo - importe;
                comando.Parameters["@saldo"].Precision = 12;
                comando.Parameters["@saldo"].Scale = 2;
                comando.Parameters.Add("@cuenta", System.Data.SqlDbType.Char, 8).Value = cuenta;
                if (await comando.ExecuteNonQueryAsync() != 1) throw new InvalidOperationException("No se pudo actualizar el saldo.");
            }

            await using (var comando = new SqlCommand("INSERT INTO dbo.Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, chr_tipocodigo, dec_moviimporte) VALUES (@cuenta, @numero, CONVERT(date, GETDATE()), @empleado, @tipo, @importe)", conexion, transaccion))
            {
                comando.Parameters.Add("@cuenta", System.Data.SqlDbType.Char, 8).Value = cuenta;
                comando.Parameters.Add("@numero", System.Data.SqlDbType.Int).Value = siguienteMovimiento;
                comando.Parameters.Add("@empleado", System.Data.SqlDbType.Char, 4).Value = EmpleadoRetiro;
                comando.Parameters.Add("@tipo", System.Data.SqlDbType.Char, 3).Value = TipoRetiro;
                comando.Parameters.Add("@importe", System.Data.SqlDbType.Decimal).Value = importe;
                comando.Parameters["@importe"].Precision = 12;
                comando.Parameters["@importe"].Scale = 2;
                await comando.ExecuteNonQueryAsync();
            }

            await transaccion.CommitAsync();
        }
        catch (Exception excepcion)
        {
            try { await transaccion.RollbackAsync(); }
            catch (Exception errorRollback) { excepcion.Data["ErrorRollback"] = errorRollback; }
            throw;
        }
    }

    public async Task<bool> TransferirAsync(string usuario, string codigoCliente, TransferenciaRequest solicitud)
    {
        await using var conexion = conexiones.CrearConexion();
        await conexion.OpenAsync();
        await using var transaccion = (SqlTransaction)await conexion.BeginTransactionAsync(IsolationLevel.Serializable);
        try
        {
            await using (var existente = new SqlCommand(
                "SELECT chr_cuencodigo_origen, chr_cuencodigo_destino, dec_importe " +
                "FROM dbo.Transferencias WITH (UPDLOCK, HOLDLOCK) WHERE usuario = @usuario AND clave_operacion = @clave;",
                conexion, transaccion))
            {
                existente.Parameters.Add("@usuario", SqlDbType.VarChar, 30).Value = usuario;
                existente.Parameters.Add("@clave", SqlDbType.UniqueIdentifier).Value = solicitud.ClaveOperacion;
                await using var lector = await existente.ExecuteReaderAsync();
                if (await lector.ReadAsync())
                {
                    var misma = lector.GetString(0).TrimEnd() == solicitud.CuentaOrigen
                        && lector.GetString(1).TrimEnd() == solicitud.CuentaDestino
                        && lector.GetDecimal(2) == solicitud.Importe;
                    await lector.DisposeAsync();
                    await transaccion.CommitAsync();
                    return misma;
                }
            }

            var cuentas = new Dictionary<string, CuentaTransferencia>(StringComparer.Ordinal);
            foreach (var codigo in new[] { solicitud.CuentaOrigen, solicitud.CuentaDestino }.Order(StringComparer.Ordinal))
            {
                var cuenta = await BloquearCuentaAsync(conexion, transaccion, codigo);
                if (cuenta is null || cuenta.Estado != "ACTIVO")
                {
                    await transaccion.RollbackAsync();
                    return false;
                }
                cuentas[codigo] = cuenta;
            }
            var origen = cuentas[solicitud.CuentaOrigen];
            var destino = cuentas[solicitud.CuentaDestino];
            if (origen.CodigoCliente != codigoCliente || origen.Moneda != destino.Moneda || origen.Saldo < solicitud.Importe)
            {
                await transaccion.RollbackAsync();
                return false;
            }

            var id = Guid.NewGuid();
            await using (var insertar = new SqlCommand(
                "INSERT INTO dbo.Transferencias (id_transferencia, usuario, clave_operacion, chr_cliecodigo, " +
                "chr_cuencodigo_origen, chr_cuencodigo_destino, dec_importe, dtt_fecha) " +
                "VALUES (@id, @usuario, @clave, @cliente, @origen, @destino, @importe, SYSUTCDATETIME());", conexion, transaccion))
            {
                insertar.Parameters.Add("@id", SqlDbType.UniqueIdentifier).Value = id;
                insertar.Parameters.Add("@usuario", SqlDbType.VarChar, 30).Value = usuario;
                insertar.Parameters.Add("@clave", SqlDbType.UniqueIdentifier).Value = solicitud.ClaveOperacion;
                insertar.Parameters.Add("@cliente", SqlDbType.Char, 5).Value = codigoCliente;
                insertar.Parameters.Add("@origen", SqlDbType.Char, 8).Value = solicitud.CuentaOrigen;
                insertar.Parameters.Add("@destino", SqlDbType.Char, 8).Value = solicitud.CuentaDestino;
                insertar.Parameters.Add("@importe", SqlDbType.Decimal).Value = solicitud.Importe;
                insertar.Parameters["@importe"].Precision = 12;
                insertar.Parameters["@importe"].Scale = 2;
                await insertar.ExecuteNonQueryAsync();
            }

            await ActualizarSaldoAsync(conexion, transaccion, solicitud.CuentaOrigen, -solicitud.Importe);
            await ActualizarSaldoAsync(conexion, transaccion, solicitud.CuentaDestino, solicitud.Importe);
            var numeroOrigen = await SiguienteMovimientoAsync(conexion, transaccion, solicitud.CuentaOrigen);
            var numeroDestino = await SiguienteMovimientoAsync(conexion, transaccion, solicitud.CuentaDestino);
            await InsertarMovimientoAsync(conexion, transaccion, solicitud.CuentaOrigen, numeroOrigen,
                solicitud.CuentaDestino, "009", solicitud.Importe, id);
            await InsertarMovimientoAsync(conexion, transaccion, solicitud.CuentaDestino, numeroDestino,
                solicitud.CuentaOrigen, "008", solicitud.Importe, id);
            await transaccion.CommitAsync();
            return true;
        }
        catch (SqlException error) when (error.Number is 2601 or 2627)
        {
            try { await transaccion.RollbackAsync(); } catch { }
            return await EsMismaTransferenciaAsync(usuario, solicitud);
        }
        catch (Exception error)
        {
            try { await transaccion.RollbackAsync(); }
            catch (Exception rollbackError) { error.Data["ErrorRollback"] = rollbackError; }
            throw;
        }
    }

    private static async Task<CuentaTransferencia?> BloquearCuentaAsync(
        SqlConnection conexion, SqlTransaction transaccion, string cuenta)
    {
        await using var comando = new SqlCommand(
            "SELECT chr_cliecodigo, chr_monecodigo, dec_cuensaldo, vch_cuenestado " +
            "FROM dbo.Cuenta WITH (UPDLOCK, HOLDLOCK) WHERE chr_cuencodigo = @cuenta;", conexion, transaccion);
        comando.Parameters.Add("@cuenta", SqlDbType.Char, 8).Value = cuenta;
        await using var lector = await comando.ExecuteReaderAsync();
        return await lector.ReadAsync()
            ? new CuentaTransferencia(lector.GetString(0).TrimEnd(), lector.GetString(1).TrimEnd(),
                lector.GetDecimal(2), lector.GetString(3).TrimEnd())
            : null;
    }

    private static async Task ActualizarSaldoAsync(SqlConnection conexion, SqlTransaction transaccion, string cuenta, decimal delta)
    {
        await using var comando = new SqlCommand(
            "UPDATE dbo.Cuenta SET dec_cuensaldo = dec_cuensaldo + @delta, int_cuencontmov = int_cuencontmov + 1 " +
            "WHERE chr_cuencodigo = @cuenta AND vch_cuenestado = N'ACTIVO';", conexion, transaccion);
        comando.Parameters.Add("@delta", SqlDbType.Decimal).Value = delta;
        comando.Parameters["@delta"].Precision = 12;
        comando.Parameters["@delta"].Scale = 2;
        comando.Parameters.Add("@cuenta", SqlDbType.Char, 8).Value = cuenta;
        if (await comando.ExecuteNonQueryAsync() != 1) throw new InvalidOperationException("No se actualizaron ambas cuentas.");
    }

    private static async Task<int> SiguienteMovimientoAsync(SqlConnection conexion, SqlTransaction transaccion, string cuenta)
    {
        await using var comando = new SqlCommand(
            "SELECT ISNULL(MAX(int_movinumero), 0) + 1 FROM dbo.Movimiento WITH (UPDLOCK, HOLDLOCK) WHERE chr_cuencodigo = @cuenta;",
            conexion, transaccion);
        comando.Parameters.Add("@cuenta", SqlDbType.Char, 8).Value = cuenta;
        return Convert.ToInt32(await comando.ExecuteScalarAsync(), System.Globalization.CultureInfo.InvariantCulture);
    }

    private static async Task InsertarMovimientoAsync(SqlConnection conexion, SqlTransaction transaccion,
        string cuenta, int numero, string referencia, string tipo, decimal importe, Guid id)
    {
        await using var comando = new SqlCommand(
            "INSERT INTO dbo.Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, " +
            "chr_tipocodigo, dec_moviimporte, chr_cuenreferencia, id_transferencia) " +
            "VALUES (@cuenta, @numero, CONVERT(date, SYSUTCDATETIME()), '0001', @tipo, @importe, @referencia, @id);",
            conexion, transaccion);
        comando.Parameters.Add("@cuenta", SqlDbType.Char, 8).Value = cuenta;
        comando.Parameters.Add("@numero", SqlDbType.Int).Value = numero;
        comando.Parameters.Add("@tipo", SqlDbType.Char, 3).Value = tipo;
        comando.Parameters.Add("@importe", SqlDbType.Decimal).Value = importe;
        comando.Parameters["@importe"].Precision = 12;
        comando.Parameters["@importe"].Scale = 2;
        comando.Parameters.Add("@referencia", SqlDbType.Char, 8).Value = referencia;
        comando.Parameters.Add("@id", SqlDbType.UniqueIdentifier).Value = id;
        await comando.ExecuteNonQueryAsync();
    }

    private async Task<bool> EsMismaTransferenciaAsync(string usuario, TransferenciaRequest solicitud)
    {
        await using var conexion = conexiones.CrearConexion();
        await conexion.OpenAsync();
        await using var comando = new SqlCommand(
            "SELECT chr_cuencodigo_origen, chr_cuencodigo_destino, dec_importe FROM dbo.Transferencias " +
            "WHERE usuario = @usuario AND clave_operacion = @clave;", conexion);
        comando.Parameters.Add("@usuario", SqlDbType.VarChar, 30).Value = usuario;
        comando.Parameters.Add("@clave", SqlDbType.UniqueIdentifier).Value = solicitud.ClaveOperacion;
        await using var lector = await comando.ExecuteReaderAsync();
        return await lector.ReadAsync() && lector.GetString(0).TrimEnd() == solicitud.CuentaOrigen
            && lector.GetString(1).TrimEnd() == solicitud.CuentaDestino && lector.GetDecimal(2) == solicitud.Importe;
    }

    public async Task<List<Agencia>> ListarAgenciasActivasAsync()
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
        var lista = new List<Agencia>();
        await using var conexion = conexiones.CrearConexion();
        await conexion.OpenAsync();
        await using var cmd = new SqlCommand(sql, conexion);
        await using var r = await cmd.ExecuteReaderAsync();
        while (await r.ReadAsync())
        {
            lista.Add(new Agencia(
                r.GetString(0).TrimEnd(), r.GetString(1), r.GetString(2), r.GetString(3),
                r.GetString(4), r.GetString(5), r.GetString(6), r.GetDecimal(7),
                r.GetDecimal(8), r.GetString(9), r.GetString(10), r.GetString(11)));
        }
        return lista;
    }

    public async Task<List<Establecimiento>> ListarEstablecimientosAsync()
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
        var lista = new List<Establecimiento>();
        await using var conexion = conexiones.CrearConexion();
        await conexion.OpenAsync();
        await using var cmd = new SqlCommand(sql, conexion);
        await using var r = await cmd.ExecuteReaderAsync();
        while (await r.ReadAsync())
        {
            lista.Add(new Establecimiento(
                r.GetInt32(0), r.GetString(1), r.GetString(2), r.GetString(3),
                r.GetString(4), r.GetString(5), r.GetString(6).TrimEnd(),
                r.GetString(7).TrimEnd(), r.GetString(8)));
        }
        return lista;
    }

    public async Task<PagoQr> PagarConQrAsync(string codigoCliente, string cuentaOrigen, string tokenQr,
        decimal importe, string claveIdempotencia)
    {
        var tokenLimpio = LimpiarTokenQr(tokenQr);
        await using var conexion = conexiones.CrearConexion();
        await conexion.OpenAsync();
        await using var tx = (SqlTransaction)await conexion.BeginTransactionAsync(IsolationLevel.ReadCommitted);
        try
        {
            var existente = await BuscarPagoPorIdempotenciaAsync(conexion, tx, claveIdempotencia);
            if (existente is not null) { await tx.CommitAsync(); return existente; }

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
                    "WHERE s.chr_soltoken = @tok AND e.vch_estestado = 'ACTIVO';", conexion, tx);
                cmd.Parameters.Add("@tok", SqlDbType.Char, LongitudTokenSolicitud).Value = tokenLimpio;
                await using var r = await cmd.ExecuteReaderAsync();
                if (!await r.ReadAsync())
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
                    "AND (q.dtt_qrexpiracion IS NULL OR q.dtt_qrexpiracion > SYSDATETIME());", conexion, tx);
                cmd.Parameters.Add("@tok", SqlDbType.Char, 36).Value = tokenLimpio;
                await using var r = await cmd.ExecuteReaderAsync();
                if (!await r.ReadAsync())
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
                var c = await BloquearCuentaAsync(conexion, tx, cod)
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

            await ActualizarSaldoAsync(conexion, tx, cuentaOrigen, -importe);
            await ActualizarSaldoAsync(conexion, tx, cuentaComercio, importe);

            var movOrig = await SiguienteMovimientoAsync(conexion, tx, cuentaOrigen);
            await InsertarMovimientoQrAsync(conexion, tx, cuentaOrigen, movOrig, cuentaComercio, TipoRetiro, importe);

            var movDest = await SiguienteMovimientoAsync(conexion, tx, cuentaComercio);
            await InsertarMovimientoQrAsync(conexion, tx, cuentaComercio, movDest, cuentaOrigen, TipoDeposito, importe);

            await using (var cmd = new SqlCommand(
                "INSERT INTO dbo.PagoQR (vch_pagoreferencia, chr_cliecodigo, chr_cuenorigen, int_estid, int_qrid, " +
                "int_solid, dec_pagoimporte, vch_pagomoneda, vch_pagoestado, vch_pagoidempotencia) OUTPUT INSERTED.int_pagoid " +
                "VALUES (@ref, @cli, @orig, @est, @qr, @sol, @imp, @mon, 'PAGADO', @idemp);", conexion, tx))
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
                var idPago = (int)(await cmd.ExecuteScalarAsync())!;
                if (idSolicitud is not null)
                {
                    await using var marcar = new SqlCommand(
                        "UPDATE dbo.SolicitudPagoQR SET bit_solpagada = 1, int_pagoid = @pago WHERE int_solid = @sol;", conexion, tx);
                    marcar.Parameters.Add("@pago", SqlDbType.Int).Value = idPago;
                    marcar.Parameters.Add("@sol", SqlDbType.Int).Value = idSolicitud;
                    await marcar.ExecuteNonQueryAsync();
                }
            }

            await tx.CommitAsync();
            return new PagoQr(referencia, cuentaOrigen, nombreEst, importe, moneda, "PAGADO",
                DateTime.Now.ToString("yyyy-MM-ddTHH:mm:ss"));
        }
        catch
        {
            await tx.RollbackAsync();
            throw;
        }
    }

    public async Task<List<PagoQr>> ListarPagosQrAsync(string codigoCliente)
    {
        const string sql = """
            SELECT p.vch_pagoreferencia, p.chr_cuenorigen, e.vch_estnombre,
                   p.dec_pagoimporte, p.vch_pagomoneda, p.vch_pagoestado, p.dtt_pagofecha
            FROM dbo.PagoQR p
            JOIN dbo.Establecimiento e ON e.int_estid = p.int_estid
            WHERE p.chr_cliecodigo = @cli
            ORDER BY p.int_pagoid DESC;
            """;
        var lista = new List<PagoQr>();
        await using var conexion = conexiones.CrearConexion();
        await conexion.OpenAsync();
        await using var cmd = new SqlCommand(sql, conexion);
        cmd.Parameters.Add("@cli", SqlDbType.Char, 5).Value = codigoCliente;
        await using var r = await cmd.ExecuteReaderAsync();
        while (await r.ReadAsync())
        {
            lista.Add(new PagoQr(
                r.GetString(0), r.GetString(1).TrimEnd(), r.GetString(2),
                r.GetDecimal(3), r.GetString(4), r.GetString(5),
                r.GetDateTime(6).ToString("yyyy-MM-ddTHH:mm:ss")));
        }
        return lista;
    }

    public async Task<bool> AnularPagoQrAsync(string codigoCliente, string referencia)
    {
        await using var conexion = conexiones.CrearConexion();
        await conexion.OpenAsync();
        await using var tx = (SqlTransaction)await conexion.BeginTransactionAsync(IsolationLevel.ReadCommitted);
        try
        {
            string cuentaOrigen, cuentaComercio;
            decimal importe;
            await using (var cmd = new SqlCommand(
                "SELECT p.chr_cuenorigen, e.chr_cuencodigo, p.dec_pagoimporte, p.vch_pagoestado " +
                "FROM dbo.PagoQR p WITH (UPDLOCK, HOLDLOCK) " +
                "JOIN dbo.Establecimiento e ON e.int_estid = p.int_estid " +
                "WHERE p.vch_pagoreferencia = @ref AND p.chr_cliecodigo = @cli;", conexion, tx))
            {
                cmd.Parameters.Add("@ref", SqlDbType.VarChar, 50).Value = referencia;
                cmd.Parameters.Add("@cli", SqlDbType.Char, 5).Value = codigoCliente;
                await using var r = await cmd.ExecuteReaderAsync();
                if (!await r.ReadAsync() || r.GetString(3) != "PAGADO") { await tx.RollbackAsync(); return false; }
                cuentaOrigen = r.GetString(0).TrimEnd();
                cuentaComercio = r.GetString(1).TrimEnd();
                importe = r.GetDecimal(2);
            }

            var monedas = new Dictionary<string, string>();
            foreach (var cod in new[] { cuentaOrigen, cuentaComercio }.OrderBy(c => c, StringComparer.Ordinal))
            {
                var c = await BloquearCuentaAsync(conexion, tx, cod);
                if (c is null || (cod == cuentaComercio && c.Saldo < importe))
                {
                    await tx.RollbackAsync(); return false;
                }
                monedas[cod] = c.Moneda;
            }
            // Un pago hecho cuando el comercio cobraba en otra moneda no se revierte contra su cuenta actual.
            if (monedas[cuentaOrigen] != monedas[cuentaComercio]) { await tx.RollbackAsync(); return false; }

            await ActualizarSaldoAsync(conexion, tx, cuentaComercio, -importe);
            await ActualizarSaldoAsync(conexion, tx, cuentaOrigen, importe);

            var movCom = await SiguienteMovimientoAsync(conexion, tx, cuentaComercio);
            await InsertarMovimientoQrAsync(conexion, tx, cuentaComercio, movCom, cuentaOrigen, TipoRetiro, importe);

            var movCli = await SiguienteMovimientoAsync(conexion, tx, cuentaOrigen);
            await InsertarMovimientoQrAsync(conexion, tx, cuentaOrigen, movCli, cuentaComercio, TipoDeposito, importe);

            await using (var cmd = new SqlCommand(
                "UPDATE dbo.PagoQR SET vch_pagoestado = 'ANULADO' WHERE vch_pagoreferencia = @ref;", conexion, tx))
            {
                cmd.Parameters.Add("@ref", SqlDbType.VarChar, 50).Value = referencia;
                await cmd.ExecuteNonQueryAsync();
            }

            await tx.CommitAsync();
            return true;
        }
        catch
        {
            await tx.RollbackAsync();
            throw;
        }
    }

    private static async Task<PagoQr?> BuscarPagoPorIdempotenciaAsync(SqlConnection conexion, SqlTransaction tx, string clave)
    {
        if (string.IsNullOrWhiteSpace(clave)) return null;
        await using var cmd = new SqlCommand(
            "SELECT p.vch_pagoreferencia, p.chr_cuenorigen, e.vch_estnombre, " +
            "p.dec_pagoimporte, p.vch_pagomoneda, p.vch_pagoestado, p.dtt_pagofecha " +
            "FROM dbo.PagoQR p JOIN dbo.Establecimiento e ON e.int_estid = p.int_estid " +
            "WHERE p.vch_pagoidempotencia = @idemp;", conexion, tx);
        cmd.Parameters.Add("@idemp", SqlDbType.VarChar, 64).Value = clave;
        await using var r = await cmd.ExecuteReaderAsync();
        if (!await r.ReadAsync()) return null;
        return new PagoQr(r.GetString(0), r.GetString(1).TrimEnd(), r.GetString(2),
            r.GetDecimal(3), r.GetString(4), r.GetString(5), r.GetDateTime(6).ToString("yyyy-MM-ddTHH:mm:ss"));
    }

    private static async Task InsertarMovimientoQrAsync(SqlConnection conexion, SqlTransaction tx,
        string cuenta, int numero, string referencia, string tipo, decimal importe)
    {
        await using var cmd = new SqlCommand(
            "INSERT INTO dbo.Movimiento (chr_cuencodigo, int_movinumero, dtt_movifecha, chr_emplcodigo, " +
            "chr_tipocodigo, dec_moviimporte, chr_cuenreferencia) " +
            "VALUES (@cuenta, @numero, CONVERT(date, SYSUTCDATETIME()), '0001', @tipo, @importe, @referencia);",
            conexion, tx);
        cmd.Parameters.Add("@cuenta", SqlDbType.Char, 8).Value = cuenta;
        cmd.Parameters.Add("@numero", SqlDbType.Int).Value = numero;
        cmd.Parameters.Add("@tipo", SqlDbType.Char, 3).Value = tipo;
        cmd.Parameters.Add("@importe", SqlDbType.Decimal).Value = importe;
        cmd.Parameters["@importe"].Precision = 12;
        cmd.Parameters["@importe"].Scale = 2;
        cmd.Parameters.Add("@referencia", SqlDbType.Char, 8).Value = referencia;
        await cmd.ExecuteNonQueryAsync();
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

    private static string CodigoMoneda(string codigo) => codigo switch
    {
        "01" => "PEN",
        "02" => "USD",
        "03" => "EUR",
        _ => codigo
    };

    private sealed record CuentaTransferencia(string CodigoCliente, string Moneda, decimal Saldo, string Estado);
}
