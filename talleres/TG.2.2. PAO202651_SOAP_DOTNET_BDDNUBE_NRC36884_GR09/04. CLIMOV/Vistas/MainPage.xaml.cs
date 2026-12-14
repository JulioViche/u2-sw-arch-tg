using System.Globalization;
using ec.edu.monster.Controladores;
using ec.edu.monster.Mapa;
using ec.edu.monster.Modelos;
using ec.edu.monster.Servicios;

namespace ec.edu.monster.Vistas;

public partial class MainPage : ContentPage
{
    private EurekaSoapClient? _servicio;
    private EurekaBankController? _controlador;
    private Cuenta? _cuentaActiva;
    private string? _endpointExitoso;

    public MainPage()
    {
        InitializeComponent();
        MostrarLogin();
    }

    private static List<string> ObtenerEndpointsCandidatos()
    {
        var lista = new List<string>();
        var env = Environment.GetEnvironmentVariable("EUREKABANK_SOAP_DOTNET_URL");
        if (!string.IsNullOrWhiteSpace(env))
        {
            lista.Add(env.Trim());
        }

        bool esVirtual = DeviceInfo.Current.DeviceType == DeviceType.Virtual;

        if (esVirtual)
        {
            lista.Add("http://10.0.2.2:5080/WSEureka");
            lista.Add("http://10.0.2.2:5083/WSEureka");
            lista.Add("http://192.168.137.1:5080/WSEureka");
            lista.Add("http://192.168.137.1:5083/WSEureka");
            lista.Add("http://192.168.9.104:5080/WSEureka");
            lista.Add("http://192.168.9.104:5083/WSEureka");
            lista.Add("http://192.168.9.200:5080/WSEureka");
            lista.Add("http://127.0.0.1:5080/WSEureka");
            lista.Add("http://localhost:5080/WSEureka");
        }
        else
        {
            lista.Add("http://192.168.137.1:5080/WSEureka");
            lista.Add("http://192.168.137.1:5083/WSEureka");
            lista.Add("http://192.168.9.104:5080/WSEureka");
            lista.Add("http://192.168.9.104:5083/WSEureka");
            lista.Add("http://192.168.9.200:5080/WSEureka");
            lista.Add("http://127.0.0.1:5080/WSEureka");
            lista.Add("http://10.0.2.2:5080/WSEureka");
            lista.Add("http://10.0.2.2:5083/WSEureka");
            lista.Add("http://localhost:5080/WSEureka");
        }

        var unicos = new List<string>();
        foreach (var u in lista)
        {
            if (!unicos.Contains(u)) unicos.Add(u);
        }
        return unicos;
    }

    private void OcultarTodosLosPaneles()
    {
        PanelLogin.IsVisible = false;
        PanelCuentas.IsVisible = false;
        PanelOperaciones.IsVisible = false;
        PanelMovimientos.IsVisible = false;
        PanelDeposito.IsVisible = false;
        PanelRetiro.IsVisible = false;
        PanelTransferencia.IsVisible = false;
        PanelConversion.IsVisible = false;
        PanelPagosQr.IsVisible = false;
        PanelAgencias.IsVisible = false;
        MensajeGlobal.Text = "";
    }

    private void MostrarLogin()
    {
        OcultarTodosLosPaneles();
        TituloSeccion.Text = "Banca Móvil";
        DetalleSeccion.Text = "Inicie sesión para continuar";
        PanelLogin.IsVisible = true;
    }

    private void CambiarVisibilidadContrasena_Clicked(object? sender, EventArgs e) =>
        Contrasena.IsPassword = !Contrasena.IsPassword;

    private async void IniciarSesion_Click(object? sender, EventArgs e)
    {
        var user = Usuario.Text?.Trim() ?? "";
        var pass = Contrasena.Text ?? "";

        if (string.IsNullOrWhiteSpace(user) || string.IsNullOrWhiteSpace(pass))
        {
            Avisos.Error(MensajeGlobal, string.IsNullOrWhiteSpace(user) ? "Ingrese su usuario." : "Ingrese su contraseña.");
            return;
        }

        BtnIngresar.IsEnabled = false;
        BtnIngresar.Text = "Conectando...";
        Avisos.Info(MensajeGlobal, "Verificando conexión con el servidor...");

        try
        {
            var candidatos = ObtenerEndpointsCandidatos();
            if (!string.IsNullOrWhiteSpace(_endpointExitoso) && !candidatos.Contains(_endpointExitoso))
            {
                candidatos.Insert(0, _endpointExitoso);
            }

            bool autenticado = false;
            bool respondio = false;

            foreach (var cand in candidatos)
            {
                var servicioTemp = new EurekaSoapClient(cand);
                var controladorTemp = new EurekaBankController(servicioTemp);
                try
                {
                    autenticado = await controladorTemp.IniciarSesionAsync(user, pass);
                    respondio = true;
                }
                // Solo sin respuesta (no conecta o se agota el tiempo) se prueba el siguiente candidato.
                catch (Exception ex) when (ex is HttpRequestException { HttpRequestError: HttpRequestError.ConnectionError or HttpRequestError.NameResolutionError }
                    or TaskCanceledException { InnerException: TimeoutException })
                {
                }
                finally
                {
                    if (!autenticado) servicioTemp.Dispose();
                }

                if (!respondio) continue;
                if (autenticado)
                {
                    _endpointExitoso = cand;
                    _servicio?.Dispose();
                    _servicio = servicioTemp;
                    _controlador = controladorTemp;
                }
                break;
            }

            if (autenticado)
            {
                Contrasena.Text = "";
                Contrasena.IsPassword = true;
                MensajeGlobal.Text = "";
                MostrarDashboardCuentas();
            }
            else
            {
                Avisos.Error(MensajeGlobal, respondio
                    ? "Usuario o contraseña incorrectos."
                    : "No hay conexión con el servidor. Verifique su red y que el servidor esté en ejecución.");
            }
        }
        catch (Exception ex)
        {
            Avisos.Error(MensajeGlobal, ex);
        }
        finally
        {
            BtnIngresar.IsEnabled = true;
            BtnIngresar.Text = "Iniciar sesión";
        }
    }

    private void MostrarDashboardCuentas()
    {
        OcultarTodosLosPaneles();
        TituloSeccion.Text = "Mis Cuentas";
        DetalleSeccion.Text = $"Hola, {Usuario.Text?.Trim()}. Seleccione una cuenta para operar:";
        PanelCuentas.IsVisible = true;
        RenderizarTarjetasCuentas();
    }

    private void RenderizarTarjetasCuentas()
    {
        ContenedorTarjetasCuentas.Children.Clear();
        if (_controlador == null || _controlador.Cuentas.Count == 0)
        {
            ContenedorTarjetasCuentas.Children.Add(new Label
            {
                Text = "No tiene cuentas activas asignadas a este usuario.",
                TextColor = Color.FromArgb("#A33445"),
                FontSize = 14
            });
            return;
        }

        foreach (var c in _controlador.Cuentas)
        {
            var cuentaCapturada = c;
            var border = new Border
            {
                BackgroundColor = Color.FromArgb("#FFFFFF"),
                Stroke = Color.FromArgb("#E7E0EF"),
                StrokeThickness = 1,
                StrokeShape = new Microsoft.Maui.Controls.Shapes.RoundRectangle { CornerRadius = new CornerRadius(14) },
                Padding = new Thickness(16, 14),
                Margin = new Thickness(0, 2)
            };

            var stack = new VerticalStackLayout { Spacing = 4 };

            // Fila 1: Cuenta a la izquierda, Moneda Badge a la derecha
            var fila1 = new Grid
            {
                ColumnDefinitions =
                {
                    new ColumnDefinition { Width = GridLength.Star },
                    new ColumnDefinition { Width = GridLength.Auto }
                }
            };

            var lblNum = new Label
            {
                Text = $"Cuenta {cuentaCapturada.Numero}",
                TextColor = Color.FromArgb("#211933"),
                FontAttributes = FontAttributes.Bold,
                FontSize = 16,
                VerticalOptions = LayoutOptions.Center
            };
            Grid.SetColumn(lblNum, 0);
            fila1.Children.Add(lblNum);

            var badgeBorder = new Border
            {
                BackgroundColor = Color.FromArgb("#F0E9FF"),
                Stroke = Color.FromArgb("#DCCDF7"),
                StrokeThickness = 1,
                StrokeShape = new Microsoft.Maui.Controls.Shapes.RoundRectangle { CornerRadius = new CornerRadius(8) },
                Padding = new Thickness(8, 2),
                VerticalOptions = LayoutOptions.Center
            };
            badgeBorder.Content = new Label
            {
                Text = cuentaCapturada.NombreMoneda.ToUpperInvariant(),
                TextColor = Color.FromArgb("#5C35B2"),
                FontSize = 11,
                FontAttributes = FontAttributes.Bold
            };
            Grid.SetColumn(badgeBorder, 1);
            fila1.Children.Add(badgeBorder);
            stack.Children.Add(fila1);

            // Fila 2: Saldo destacado
            var lblSaldo = new Label
            {
                Text = $"Saldo: {cuentaCapturada.Simbolo} {cuentaCapturada.SaldoFormateado}",
                TextColor = Color.FromArgb("#5C35B2"),
                FontSize = 18,
                FontAttributes = FontAttributes.Bold,
                Margin = new Thickness(0, 4, 0, 2)
            };
            stack.Children.Add(lblSaldo);

            // Fila 3: Link de acción
            var lblLink = new Label
            {
                Text = "Toca para operar  ›",
                TextColor = Color.FromArgb("#5C35B2"),
                FontSize = 13
            };
            stack.Children.Add(lblLink);

            border.Content = stack;

            var gesture = new TapGestureRecognizer();
            gesture.Tapped += (s, e) =>
            {
                _cuentaActiva = cuentaCapturada;
                MostrarOperacionesCuenta();
            };
            border.GestureRecognizers.Add(gesture);

            ContenedorTarjetasCuentas.Children.Add(border);
        }
    }

    private void MostrarOperacionesCuenta()
    {
        if (_cuentaActiva == null) return;
        OcultarTodosLosPaneles();
        TituloSeccion.Text = "Operaciones";
        DetalleSeccion.Text = "Gestión integral de la cuenta activa.";
        ActualizarBannerCuentaActiva();
        PanelOperaciones.IsVisible = true;
    }

    private void ActualizarBannerCuentaActiva()
    {
        if (_cuentaActiva == null) return;
        var textoCuenta = $"Cuenta {_cuentaActiva.Numero}  ·  {_cuentaActiva.NombreMoneda}";
        var textoSaldo = $"Saldo disponible: {_cuentaActiva.Simbolo} {_cuentaActiva.SaldoFormateado}";

        BannerCuentaNumero.Text = textoCuenta;
        BannerCuentaSaldo.Text = textoSaldo;

        BannerMovimientosNumero.Text = textoCuenta;
        BannerMovimientosSaldo.Text = textoSaldo;

        BannerDepositoNumero.Text = textoCuenta;
        BannerDepositoSaldo.Text = textoSaldo;

        BannerRetiroNumero.Text = textoCuenta;
        BannerRetiroSaldo.Text = textoSaldo;

        BannerTransferenciaNumero.Text = textoCuenta;
        BannerTransferenciaSaldo.Text = textoSaldo;
    }

    private async Task RefrescarSaldosDesdeServidorAsync()
    {
        if (_controlador == null) return;
        try
        {
            await _controlador.RefrescarCuentasAsync();
            if (_cuentaActiva != null)
            {
                var actualizada = _controlador.Cuentas.FirstOrDefault(c => c.Numero == _cuentaActiva.Numero);
                if (actualizada != null)
                {
                    _cuentaActiva = actualizada;
                }
            }
            ActualizarBannerCuentaActiva();
        }
        catch { }
    }

    private void IrAMovimientos_Clicked(object? sender, EventArgs e)
    {
        OcultarTodosLosPaneles();
        TituloSeccion.Text = "Movimientos";
        DetalleSeccion.Text = "Historial de transacciones de sus cuentas.";
        PanelMovimientos.IsVisible = true;
        ActualizarBannerCuentaActiva();
        ActualizarMovimientos_Clicked(sender, e);
    }

    private void AlCambiarFiltroMovimientos(object? sender, CheckedChangedEventArgs e)
    {
        if (PanelMovimientos?.IsVisible == true) ActualizarMovimientos_Clicked(sender, e);
    }

    private async void ActualizarMovimientos_Clicked(object? sender, EventArgs e)
    {
        if (_controlador == null || _cuentaActiva == null) return;

        if (!BtnActualizarMovimientos.IsEnabled) return;
        var seleccionada = _cuentaActiva;
        var todas = TodasLasCuentas.IsChecked;
        TodasLasCuentas.IsEnabled = false;
        ResumenMovimientos.Text = "";
        BtnActualizarMovimientos.IsEnabled = false;
        BtnActualizarMovimientos.Text = "Cargando movimientos...";
        ContenedorMovimientos.Children.Clear();

        try
        {
            await RefrescarSaldosDesdeServidorAsync();
            var cuentas = todas ? _controlador.Cuentas.ToArray() : new[] { seleccionada };
            var historial = new List<(Cuenta Cuenta, IReadOnlyList<Movimiento> Movimientos)>();
            foreach (var cuenta in cuentas)
            {
                var movimientos = await _controlador.TraerMovimientosAsync(cuenta.Numero);
                if (movimientos.Count > 0) historial.Add((cuenta, movimientos));
            }
            if (!PanelMovimientos.IsVisible || _cuentaActiva?.Numero != seleccionada.Numero) return;
            var total = historial.Sum(grupo => grupo.Movimientos.Count);
            ResumenMovimientos.Text = total == 0 ? "No hay movimientos registrados." : $"Movimientos encontrados: {total}";

            foreach (var (cuenta, movimientos) in historial)
            {
                if (todas)
                {
                    ContenedorMovimientos.Children.Add(new Label
                    {
                        Text = $"Cuenta {cuenta.Numero} · {cuenta.NombreMoneda}",
                        TextColor = Color.FromArgb("#5C35B2"),
                        FontAttributes = FontAttributes.Bold
                    });
                }
                var simbolo = cuenta.Simbolo;
                foreach (var m in movimientos)
                {
                    var card = new Border
                    {
                        BackgroundColor = Color.FromArgb("#FFFFFF"),
                        Stroke = Color.FromArgb("#E7E0EF"),
                        StrokeThickness = 1,
                        StrokeShape = new Microsoft.Maui.Controls.Shapes.RoundRectangle { CornerRadius = new CornerRadius(12) },
                        Padding = new Thickness(16, 12),
                        Margin = new Thickness(0, 2)
                    };

                    var cardStack = new VerticalStackLayout { Spacing = 4 };

                    // Fila 1: Tipo a la izquierda, Monto con divisa a la derecha
                    var f1 = new Grid
                    {
                        ColumnDefinitions =
                        {
                            new ColumnDefinition { Width = GridLength.Star },
                            new ColumnDefinition { Width = GridLength.Auto }
                        }
                    };

                    var lblTipo = new Label
                    {
                        Text = string.IsNullOrWhiteSpace(m.Tipo) ? "MOVIMIENTO" : m.Tipo.ToUpperInvariant(),
                        TextColor = Color.FromArgb("#211933"),
                        FontSize = 14,
                        FontAttributes = FontAttributes.Bold,
                        VerticalOptions = LayoutOptions.Center
                    };
                    Grid.SetColumn(lblTipo, 0);
                    f1.Children.Add(lblTipo);

                    var colorMonto = m.EsIngreso ? Color.FromArgb("#5C35B2") : Color.FromArgb("#DC2626");
                    var lblMonto = new Label
                    {
                        Text = $"{m.Signo}{simbolo} {m.ImporteFormateado}",
                        TextColor = colorMonto,
                        FontSize = 16,
                        FontAttributes = FontAttributes.Bold,
                        VerticalOptions = LayoutOptions.Center
                    };
                    Grid.SetColumn(lblMonto, 1);
                    f1.Children.Add(lblMonto);
                    cardStack.Children.Add(f1);

                    // Fila 2: Fecha · Mov # a la izquierda, Badge a la derecha
                    var f2 = new Grid
                    {
                        ColumnDefinitions =
                        {
                            new ColumnDefinition { Width = GridLength.Star },
                            new ColumnDefinition { Width = GridLength.Auto }
                        }
                    };

                    var lblDetalle = new Label
                    {
                        Text = $"{m.FechaFormateada}  ·  Mov. #{m.Nromov}" + (m.CuentaRelacionada == "—" ? "" : $"  ·  {(m.EsIngreso ? "Desde" : "Hacia")} {m.CuentaReferencia}"),
                        TextColor = Color.FromArgb("#655D74"),
                        FontSize = 12,
                        VerticalOptions = LayoutOptions.Center
                    };
                    Grid.SetColumn(lblDetalle, 0);
                    f2.Children.Add(lblDetalle);

                    var badgeAccion = new Border
                    {
                        BackgroundColor = m.EsIngreso ? Color.FromArgb("#F0E9FF") : Color.FromArgb("#FEF2F2"),
                        Stroke = m.EsIngreso ? Color.FromArgb("#DCCDF7") : Color.FromArgb("#FECACA"),
                        StrokeThickness = 1,
                        StrokeShape = new Microsoft.Maui.Controls.Shapes.RoundRectangle { CornerRadius = new CornerRadius(6) },
                        Padding = new Thickness(8, 2),
                        VerticalOptions = LayoutOptions.Center
                    };
                    badgeAccion.Content = new Label
                    {
                        Text = (m.Accion ?? "").ToUpperInvariant(),
                        TextColor = m.EsIngreso ? Color.FromArgb("#5C35B2") : Color.FromArgb("#B91C1C"),
                        FontSize = 11,
                        FontAttributes = FontAttributes.Bold
                    };
                    Grid.SetColumn(badgeAccion, 1);
                    f2.Children.Add(badgeAccion);
                    cardStack.Children.Add(f2);

                    card.Content = cardStack;
                    ContenedorMovimientos.Children.Add(card);
                }
            }
        }
        catch (Exception ex)
        {
            ContenedorMovimientos.Children.Add(new Label
            {
                Text = $"⚠ No se pudieron consultar los movimientos. {Avisos.Texto(ex)}",
                TextColor = Color.FromArgb("#A33445"),
                FontSize = 13
            });
        }
        finally
        {
            TodasLasCuentas.IsEnabled = true;
            BtnActualizarMovimientos.IsEnabled = true;
            BtnActualizarMovimientos.Text = "Actualizar movimientos";
        }
    }

    private void IrADeposito_Clicked(object? sender, EventArgs e)
    {
        if (_cuentaActiva == null) return;
        OcultarTodosLosPaneles();
        TituloSeccion.Text = "Registrar depósito";
        DetalleSeccion.Text = "Acredite fondos a la cuenta seleccionada.";
        LabelImporteDeposito.Text = $"Importe a depositar ({_cuentaActiva.Simbolo})";
        ImporteDeposito.Text = "";
        MensajeDeposito.Text = "";
        ActualizarBannerCuentaActiva();
        PanelDeposito.IsVisible = true;
    }

    private async void Depositar_Clicked(object? sender, EventArgs e)
    {
        if (_controlador == null || _cuentaActiva == null) return;
        if (!Avisos.LeerImporte(ImporteDeposito.Text, out var monto))
        {
            Avisos.Error(MensajeDeposito, Avisos.ImporteInvalido);
            return;
        }

        BtnDepositar.IsEnabled = false;
        BtnDepositar.Text = "Procesando...";
        Avisos.Info(MensajeDeposito, "Registrando el depósito…");

        try
        {
            if (await _controlador.RegistrarDepositoAsync(_cuentaActiva.Numero, monto))
            {
                await RefrescarSaldosDesdeServidorAsync();
                Avisos.Exito(MensajeDeposito, $"Depósito registrado.\nNuevo saldo disponible: {_cuentaActiva.Simbolo} {_cuentaActiva.SaldoFormateado}");
                ImporteDeposito.Text = "";
            }
            else
            {
                Avisos.Error(MensajeDeposito, "El servidor rechazó el depósito. Verifique que la cuenta esté activa.");
            }
        }
        catch (Exception ex)
        {
            Avisos.Error(MensajeDeposito, ex);
        }
        finally
        {
            BtnDepositar.IsEnabled = true;
            BtnDepositar.Text = "Registrar depósito";
        }
    }

    private void IrARetiro_Clicked(object? sender, EventArgs e)
    {
        if (_cuentaActiva == null) return;
        OcultarTodosLosPaneles();
        TituloSeccion.Text = "Registrar retiro";
        DetalleSeccion.Text = "Debite fondos de la cuenta seleccionada.";
        LabelImporteRetiro.Text = $"Importe a retirar ({_cuentaActiva.Simbolo})";
        ImporteRetiro.Text = "";
        MensajeRetiro.Text = "";
        ActualizarBannerCuentaActiva();
        PanelRetiro.IsVisible = true;
    }

    private async void Retirar_Clicked(object? sender, EventArgs e)
    {
        if (_controlador == null || _cuentaActiva == null) return;
        if (!Avisos.LeerImporte(ImporteRetiro.Text, out var monto))
        {
            Avisos.Error(MensajeRetiro, Avisos.ImporteInvalido);
            return;
        }
        if (monto > _cuentaActiva.Saldo)
        {
            Avisos.Error(MensajeRetiro, $"Saldo insuficiente: dispone de {_cuentaActiva.Simbolo} {_cuentaActiva.SaldoFormateado}.");
            return;
        }

        BtnRetirar.IsEnabled = false;
        BtnRetirar.Text = "Procesando...";
        Avisos.Info(MensajeRetiro, "Registrando el retiro…");

        try
        {
            if (await _controlador.RegistrarRetiroAsync(_cuentaActiva.Numero, monto))
            {
                await RefrescarSaldosDesdeServidorAsync();
                Avisos.Exito(MensajeRetiro, $"Retiro registrado.\nNuevo saldo disponible: {_cuentaActiva.Simbolo} {_cuentaActiva.SaldoFormateado}");
                ImporteRetiro.Text = "";
            }
            else
            {
                Avisos.Error(MensajeRetiro, "El servidor rechazó el retiro. Verifique su saldo disponible.");
            }
        }
        catch (Exception ex)
        {
            Avisos.Error(MensajeRetiro, ex);
        }
        finally
        {
            BtnRetirar.IsEnabled = true;
            BtnRetirar.Text = "Registrar retiro";
        }
    }

    private async void IrATransferencia_Clicked(object? sender, EventArgs e)
    {
        if (_controlador == null || _cuentaActiva == null) return;
        OcultarTodosLosPaneles();
        TituloSeccion.Text = "Transferir";
        DetalleSeccion.Text = "Transferencia entre cuentas de la misma divisa.";
        LabelDestinoCompatibilidad.Text = $"Cuenta destino · 8 dígitos (misma divisa: {_cuentaActiva.NombreMoneda})";
        LabelImporteTransferencia.Text = $"Importe a transferir ({_cuentaActiva.Simbolo})";
        ImporteTransferencia.Text = "";
        MensajeTransferencia.Text = "";
        ActualizarBannerCuentaActiva();

        // Cargar cuentas compatibles exclusivamente
        await RefrescarSaldosDesdeServidorAsync();
        var cuentasCompatibles = _controlador.Cuentas
            .Where(c => c.Numero != _cuentaActiva.Numero && c.Moneda == _cuentaActiva.Moneda)
            .ToList();

        // El destino se escribe a mano (puede ser de otro cliente); las cuentas propias de la misma moneda solo se sugieren.
        EntradaDestino.Text = "";
        AvisoNoCuentasCompatibles.Text = "Tus otras cuentas en esta divisa: " + string.Join(", ", cuentasCompatibles.Select(c => c.Numero));
        AvisoNoCuentasCompatibles.IsVisible = cuentasCompatibles.Count > 0;
        BtnTransferir.IsEnabled = true;

        PanelTransferencia.IsVisible = true;
    }

    private async void Transferir_Clicked(object? sender, EventArgs e)
    {
        if (_controlador == null || _cuentaActiva == null) return;
        var destino = (EntradaDestino.Text ?? "").Trim();
        if (!System.Text.RegularExpressions.Regex.IsMatch(destino, "^[0-9]{8}$"))
        {
            Avisos.Error(MensajeTransferencia, "La cuenta de destino debe tener exactamente 8 dígitos.");
            return;
        }
        if (destino == _cuentaActiva.Numero)
        {
            Avisos.Error(MensajeTransferencia, "La cuenta de destino debe ser distinta de la cuenta de origen.");
            return;
        }
        if (!Avisos.LeerImporte(ImporteTransferencia.Text, out var monto))
        {
            Avisos.Error(MensajeTransferencia, Avisos.ImporteInvalido);
            return;
        }
        if (monto > _cuentaActiva.Saldo)
        {
            Avisos.Error(MensajeTransferencia, $"Saldo insuficiente: dispone de {_cuentaActiva.Simbolo} {_cuentaActiva.SaldoFormateado}.");
            return;
        }
        if (!await DisplayAlertAsync("Confirmar transferencia",
                $"¿Transferir {_cuentaActiva.Simbolo} {monto:N2} desde la cuenta {_cuentaActiva.Numero} a la cuenta {destino}?",
                "Transferir", "Cancelar"))
        {
            Avisos.Info(MensajeTransferencia, "Transferencia cancelada. No se movió dinero.");
            return;
        }

        BtnTransferir.IsEnabled = false;
        BtnTransferir.Text = "Procesando...";
        Avisos.Info(MensajeTransferencia, "Registrando la transferencia…");

        try
        {
            if (await _controlador.TransferirAsync(_cuentaActiva.Numero, destino, monto))
            {
                await RefrescarSaldosDesdeServidorAsync();
                Avisos.Exito(MensajeTransferencia, $"Transferencia registrada a la cuenta {destino}.\nNuevo saldo disponible: {_cuentaActiva.Simbolo} {_cuentaActiva.SaldoFormateado}");
                ImporteTransferencia.Text = "";
            }
            else
            {
                Avisos.Error(MensajeTransferencia, "Transferencia rechazada. Verifique que la cuenta de destino exista, esté activa y sea de la misma moneda.");
            }
        }
        catch (Exception ex)
        {
            Avisos.Error(MensajeTransferencia, ex);
        }
        finally
        {
            BtnTransferir.IsEnabled = true;
            BtnTransferir.Text = "Transferir";
        }
    }

    private async void VolverAOperaciones_Clicked(object? sender, EventArgs e)
    {
        await RefrescarSaldosDesdeServidorAsync();
        MostrarOperacionesCuenta();
    }

    private async void CambiarCuenta_Clicked(object? sender, EventArgs e)
    {
        _cuentaActiva = null;
        await RefrescarSaldosDesdeServidorAsync();
        MostrarDashboardCuentas();
    }

    private void CerrarSesion_Clicked(object? sender, EventArgs e)
    {
        _controlador?.CerrarSesion();
        _cuentaActiva = null;
        Usuario.Text = "";
        Contrasena.Text = "";
        Contrasena.IsPassword = true;
        _revisionVistaQr++;
        TokenQrEntry.Text = "";
        ImagenQrComercio.Source = null;
        _qrPng = null;
        MostrarLogin();
    }

    private void IrAConversion_Clicked(object? sender, EventArgs e)
    {
        OcultarTodosLosPaneles();
        TituloSeccion.Text = "Conversión Monetaria";
        DetalleSeccion.Text = "Tasas en tiempo real (Frankfurter API).";
        var monedas = new[] { "USD", "EUR", "GBP", "MXN", "COP", "PEN", "BRL", "CHF", "JPY" };
        PickerMonedaOrigen.ItemsSource = monedas;
        PickerMonedaDestino.ItemsSource = monedas;
        if (PickerMonedaOrigen.SelectedIndex < 0) PickerMonedaOrigen.SelectedIndex = 0;
        if (PickerMonedaDestino.SelectedIndex < 0) PickerMonedaDestino.SelectedIndex = 1;
        MensajeConversion.Text = "";
        PanelConversion.IsVisible = true;
    }

    private async void Convertir_Clicked(object? sender, EventArgs e)
    {
        if (_controlador == null) return;
        if (!Avisos.LeerImporte(MontoConversion.Text, out var monto))
        {
            Avisos.Error(MensajeConversion, "Ingrese un monto mayor a cero, con hasta dos decimales.");
            return;
        }
        var orig = PickerMonedaOrigen.SelectedItem as string ?? "USD";
        var dest = PickerMonedaDestino.SelectedItem as string ?? "EUR";
        if (orig == dest)
        {
            Avisos.Error(MensajeConversion, "Elija dos monedas distintas.");
            return;
        }
        Avisos.Info(MensajeConversion, "Consultando la tasa de cambio…");
        try
        {
            var tc = await _controlador.ConvertirMonedaAsync(orig, dest, monto);
            Avisos.Exito(MensajeConversion, $"{tc.MontoOriginal:N2} {tc.Origen} = {tc.MontoConvertido:N2} {tc.Destino}\nTasa: 1 {tc.Origen} = {tc.Tasa} {tc.Destino} ({tc.Fecha})");
        }
        catch (Exception ex) { Avisos.Error(MensajeConversion, ex); }
    }

    private async void IrAPagosQr_Clicked(object? sender, EventArgs e)
    {
        OcultarTodosLosPaneles();
        TituloSeccion.Text = "Pagos con QR";
        DetalleSeccion.Text = "Pague a comercios afiliados desde su cuenta.";
        MensajePagosQr.Text = "";
        PanelPagosQr.IsVisible = true;
        await CargarPagosQrAsync();
    }

    // PNG del QR mostrado en "Pagos con QR", para "Descargar QR".
    private byte[]? _qrPng;
    private int _revisionVistaQr;

    private async Task ActualizarVistaQrAsync(string codigo, string? nombre, byte[]? foto = null)
    {
        var revision = ++_revisionVistaQr;
        _qrPng = null;
        ImagenQrComercio.Source = foto == null ? null : ImageSource.FromStream(() => new MemoryStream(foto));
        var b64 = await _controlador!.GenerarQrBase64Async(codigo);
        if (_revisionVistaQr != revision || !PanelPagosQr.IsVisible) return;

        var bytes = Convert.FromBase64String(b64);
        _qrPng = bytes;
        _qrArchivo = ArchivoQr.Nombre(nombre ?? "QR", codigo);
        if (foto == null) ImagenQrComercio.Source = ImageSource.FromStream(() => new MemoryStream(bytes));
    }
    private string _qrArchivo = "";

    private async void DescargarQr_Clicked(object? sender, EventArgs e) =>
        Avisos.Info(MensajePagosQr, await GaleriaQr.GuardarAsync(_qrPng, _qrArchivo));

    private async Task CargarPagosQrAsync()
    {
        if (_controlador == null) return;
        try
        {
            var revision = _revisionVistaQr;
            var comercios = await _controlador.ListarEstablecimientosAsync();
            if (PanelPagosQr.IsVisible && _revisionVistaQr == revision && string.IsNullOrWhiteSpace(TokenQrEntry.Text)
                && comercios.Count > 0 && !string.IsNullOrWhiteSpace(comercios[0].TokenQr))
            {
                var comercio = comercios[0];
                TokenQrEntry.Text = comercio.TokenQr;
                await ActualizarVistaQrAsync(comercio.TokenQr, comercio.Nombre);
            }
            var pagos = await _controlador.ListarPagosQrAsync();
            ContenedorPagosQr.Children.Clear();
            foreach (var p in pagos)
            {
                ContenedorPagosQr.Children.Add(new Label
                {
                    Text = $"• {p.Referencia} | {p.Establecimiento} | {p.Importe:N2} {p.Moneda} ({p.Estado})",
                    FontSize = 12,
                    TextColor = Color.FromArgb("#211933")
                });
            }
        }
        catch (Exception ex) { Avisos.Error(MensajePagosQr, ex); }
    }

    // Escaneo en vivo: el QR se decodifica en el teléfono, sin enviar foto al servidor.
    private async void EscanearQrEnVivo_Clicked(object? sender, EventArgs e)
    {
        if (await Permissions.RequestAsync<Permissions.Camera>() != PermissionStatus.Granted)
        {
            Avisos.Error(MensajePagosQr, "Se necesita permiso de cámara para escanear el QR. Actívelo en los ajustes del teléfono.");
            return;
        }
        try
        {
            var texto = await EscaneoQrPage.EscanearAsync(Navigation);
            if (texto is null) return;
            var codigo = EscaneoQrPage.ExtraerToken(texto);
            if (string.IsNullOrWhiteSpace(codigo)) return;
            Avisos.Exito(MensajePagosQr, "Código QR leído. Revise el importe y pulse Pagar.");
            TokenQrEntry.Text = codigo;
            await ActualizarVistaQrAsync(codigo, null);
        }
        catch (Exception ex) { Avisos.Error(MensajePagosQr, ex); }
    }

    private async void ElegirImagenQr_Clicked(object? sender, EventArgs e) =>
        await LeerQrAsync(async () =>
            await FilePicker.Default.PickAsync(new PickOptions
            {
                PickerTitle = "Código QR del comercio",
                FileTypes = FilePickerFileType.Images
            }));

    private async Task LeerQrAsync(Func<Task<FileResult?>> obtenerFoto)
    {
        if (_controlador == null) return;
        try
        {
            var foto = await obtenerFoto();
            if (foto is null) return;
            Avisos.Info(MensajePagosQr, "Leyendo el código QR en el servidor…");
            var revision = ++_revisionVistaQr;
            using var flujo = await foto.OpenReadAsync();
            using var memoria = new MemoryStream();
            await flujo.CopyToAsync(memoria);
            var bytes = memoria.ToArray();
            var codigo = await _controlador.LeerQrAsync(bytes);
            if (revision != _revisionVistaQr || !PanelPagosQr.IsVisible || string.IsNullOrWhiteSpace(codigo)) return;
            Avisos.Exito(MensajePagosQr, "Código QR leído. Revise el importe y pulse Pagar.");
            TokenQrEntry.Text = codigo;
            await ActualizarVistaQrAsync(codigo, null, bytes);
        }
        catch (Exception ex) { Avisos.Error(MensajePagosQr, ex); }
    }

    // Cobro con QR dinámico: el importe lo fija el comercio en el servidor; se muestra y se bloquea antes de confirmar.
    private async void TokenQrEntry_TextChanged(object? sender, TextChangedEventArgs e)
    {
        ImporteQrEntry.IsEnabled = true;
        var codigo = e.NewTextValue?.Trim() ?? "";
        if (_controlador == null || !SolicitudPago.EsToken(codigo)) return;
        try
        {
            var s = await _controlador!.ResolverSolicitudPagoAsync(codigo);
            if ((TokenQrEntry.Text?.Trim() ?? "") != codigo) return; // el usuario ya cambió el código
            ImporteQrEntry.Text = s.Importe.ToString("0.00", CultureInfo.InvariantCulture);
            ImporteQrEntry.IsEnabled = false;
            var cobro = $"{s.Establecimiento} cobra {s.Moneda} {ImporteQrEntry.Text}";
            if (s.Pagada) Avisos.Error(MensajePagosQr, $"{cobro}: este cobro ya fue pagado.");
            else if (!s.Vigente) Avisos.Error(MensajePagosQr, $"{cobro}: el código venció. Pida al comercio uno nuevo.");
            else Avisos.Info(MensajePagosQr, $"{cobro}. Vence {s.Expira.Replace('T', ' ')}.");
        }
        catch (Exception ex) { Avisos.Error(MensajePagosQr, ex); }
    }

    private async void PagarQr_Clicked(object? sender, EventArgs e)
    {
        if (_controlador == null) return;
        if (_cuentaActiva == null)
        {
            Avisos.Error(MensajePagosQr, "Seleccione primero la cuenta con la que va a pagar.");
            return;
        }
        var codigo = TokenQrEntry.Text?.Trim() ?? "";
        if (codigo.Length == 0)
        {
            Avisos.Error(MensajePagosQr, "Escanee o elija el código QR del comercio antes de pagar.");
            return;
        }
        if (!Avisos.LeerImporte(ImporteQrEntry.Text, out var imp))
        {
            Avisos.Error(MensajePagosQr, Avisos.ImporteInvalido);
            return;
        }
        if (!await DisplayAlertAsync("Confirmar pago", $"¿Pagar {imp:N2} al comercio con la cuenta {_cuentaActiva.Numero}?", "Pagar", "Cancelar"))
        {
            Avisos.Info(MensajePagosQr, "Pago cancelado. No se movió dinero.");
            return;
        }
        var boton = sender as Button;
        if (boton != null) boton.IsEnabled = false;
        Avisos.Info(MensajePagosQr, "Procesando el pago…");
        try
        {
            var pago = await _controlador.PagarConQrAsync(_cuentaActiva.Numero, codigo, imp);
            Avisos.Exito(MensajePagosQr, $"Pago confirmado. Referencia: {pago.Referencia}");
            await RefrescarSaldosDesdeServidorAsync();
            await CargarPagosQrAsync();
        }
        catch (Exception ex) { Avisos.Error(MensajePagosQr, ex); }
        finally { if (boton != null) boton.IsEnabled = true; }
    }

    private async void IrAAgencias_Clicked(object? sender, EventArgs e)
    {
        OcultarTodosLosPaneles();
        TituloSeccion.Text = "Agencias y Rutas";
        DetalleSeccion.Text = "Explore el mapa, marque su origen (GPS o manual) y calcule la mejor ruta.";
        ContenedorAgencias.Children.Clear();
        PanelAgencias.IsVisible = true;
        if (_controlador == null) return;
        try
        {
            await VistaDesplazable.ScrollToAsync(0, 0, false);
            var agencias = await _controlador.ListarAgenciasAsync();
            // Mismo mapa.js del cliente web, embebido dentro de la pantalla de agencias.
            MapaAgenciasWebView.Source = new HtmlWebViewSource { Html = MapaAgenciasHtml.Generar(agencias, ubicacionNativa: true) };
            foreach (var a in agencias)
            {
                var btn = new Button
                {
                    Text = $"{a.Nombre} ({a.Ciudad})\n{a.Direccion} · {a.Horario}",
                    BackgroundColor = Color.FromArgb("#5C35B2"),
                    TextColor = Colors.White,
                    CornerRadius = 10
                };
                var codigo = a.Codigo;
                btn.Clicked += async (_, _) => await MapaAgenciasWebView.EvaluateJavaScriptAsync(
                    $"document.getElementById('agencia').value='{codigo}';mostrarAgencia();");
                ContenedorAgencias.Children.Add(btn);
            }
        }
        catch (Exception ex) { Avisos.Error(MensajeGlobal, ex); }
    }

    private async void MapaAgenciasWebView_Navigating(object? sender, WebNavigatingEventArgs args)
    {
        if (args.Url.StartsWith(MapaAgenciasHtml.UrlAltura, StringComparison.OrdinalIgnoreCase))
        {
            // La página informa su alto: el WebView crece con su contenido y el scroll lo hace el ScrollView de la pantalla.
            args.Cancel = true;
            var datos = System.Web.HttpUtility.ParseQueryString(new Uri(args.Url).Query);
            if (int.TryParse(datos["h"], out var alto)) MapaAgenciasWebView.HeightRequest = alto;
            if (int.TryParse(datos["mt"], out var arriba) && int.TryParse(datos["mb"], out var abajo)) MauiProgram.ZonaMapa = (arriba, abajo);
            return;
        }
        if (args.Url.StartsWith("https://www.google.com/maps/", StringComparison.OrdinalIgnoreCase))
        {
            // Navegación hasta la agencia: se abre la app de mapas del teléfono, no dentro del WebView.
            args.Cancel = true;
            await Launcher.Default.OpenAsync(args.Url);
            return;
        }
        if (!args.Url.StartsWith(MapaAgenciasHtml.UrlUbicacionNativa, StringComparison.OrdinalIgnoreCase)) return;
        args.Cancel = true;
        string script;
        try
        {
            if (await Permissions.RequestAsync<Permissions.LocationWhenInUse>() != PermissionStatus.Granted)
                throw new PermissionException("Permiso de ubicación denegado.");
            var ubicacion = await Geolocation.Default.GetLocationAsync(new GeolocationRequest(GeolocationAccuracy.Medium, TimeSpan.FromSeconds(15)))
                ?? throw new InvalidOperationException("Ubicación no disponible.");
            script = string.Create(CultureInfo.InvariantCulture,
                $"establecerUbicacionCliente({ubicacion.Latitude}, {ubicacion.Longitude}, 'Ubicación GPS obtenida.');");
        }
        catch (Exception)
        {
            script = "document.getElementById('estadoUbicacion').textContent = 'No se pudo obtener la ubicación GPS. Marca un punto en el mapa o ingresa coordenadas.';";
        }
        await MapaAgenciasWebView.EvaluateJavaScriptAsync(script);
    }
}
