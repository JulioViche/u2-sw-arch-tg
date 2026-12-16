package ec.edu.monster.vista;

import ec.edu.monster.controlador.EurekaControlador;
import ec.edu.monster.modelo.Movimiento;
import ec.edu.monster.modelo.Cuenta;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.Insets;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.ScrollPaneConstants;
import javax.swing.BoxLayout;
import javax.swing.DefaultListCellRenderer;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;

public final class VistaEureka {
    private static final Color AZUL = new Color(92, 53, 178);
    private static final Color TURQUESA = new Color(71, 35, 143);
    private static final Color FONDO = new Color(247, 245, 251);
    private static final Color TEXTO_OSCURO = new Color(33, 25, 51);
    private static final Color MUTED = new Color(101, 93, 116);
    private static final Color BORDE = new Color(231, 224, 239);

    private final EurekaControlador controlador;
    private final JFrame ventana = new JFrame("EurekaBank | Banca personal");
    private final CardLayout tarjetas = new CardLayout();
    private final JPanel contenido = new JPanel(tarjetas);

    private final JTextField usuario = campoTexto(20);
    private final JPasswordField contrasena = campoPassword(20);

    private Cuenta cuentaActiva = null;
    private final JPanel panelCuentasTarjetas = new JPanel(new GridLayout(0, 3, 12, 12));
    private final JPanel cardVacioSeleccion = crearCardVacioSeleccion();
    private final JPanel panelOperacionesContainer = new JPanel();
    private final JLabel lblBannerCuentaActiva = new JLabel("", SwingConstants.LEFT);
    private final JLabel lblTituloTabla = new JLabel("Movimientos de la cuenta", SwingConstants.LEFT);

    private final JLabel lblChipDeposito = new JLabel("", SwingConstants.LEFT);
    private final JLabel lblChipRetiro = new JLabel("", SwingConstants.LEFT);
    private final JLabel lblChipOrigen = new JLabel("", SwingConstants.LEFT);

    private final JPanel gridOperaciones = new JPanel(new GridLayout(1, 3, 14, 14));
    private final JLabel activas = new JLabel("", SwingConstants.RIGHT);
    private final JTextField importeDeposito = campoTexto(10);
    private final JTextField importeRetiro = campoTexto(10);
    // Editable: el número de destino se escribe a mano; las cuentas propias de la misma moneda solo se sugieren.
    private final JComboBox<String> cuentaDestino = new JComboBox<>();
    private final JTextField importeTransferencia = campoTexto(10);
    private final JLabel resumenTransferencia = new JLabel("Elige una cuenta de destino para continuar.");
    private final JLabel lblUsuarioSesion = new JLabel("Sesión activa", SwingConstants.CENTER);
    private final JLabel estado = new JLabel("Listo para realizar operaciones bancarias.");
    private final JPanel contenedorMapa = new JPanel(new BorderLayout());
    private PanelMapaWeb mapaWeb; // se crea al abrir Agencias y rutas: JavaFX solo arranca si se usa

    private final DefaultTableModel tablaModelo = new DefaultTableModel(
            new Object[]{"N.º", "Cuenta", "Fecha", "Tipo", "Acción", "Importe", "Cuenta relacionada"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };

    public VistaEureka(EurekaControlador controlador) {
        this.controlador = controlador;
        ventana.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        ventana.setMinimumSize(new Dimension(740, 560));
        ventana.setSize(1020, 820);
        ventana.setLocationRelativeTo(null);
        ventana.addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override
            public void componentResized(java.awt.event.ComponentEvent e) {
                ajustarResponsividad();
            }
        });

        contenido.add(crearLogin(), "login");
        contenido.add(crearPanelPrincipal(), "principal");
        contenido.add(crearPanelAgencias(), "agencias");
        ventana.setContentPane(contenido);
        tarjetas.show(contenido, "login");
    }

    public void mostrar() { ventana.setVisible(true); }

    private JPanel crearLogin() {
        JPanel exterior = new FondoGradiente();
        exterior.setLayout(new GridBagLayout());

        Tarjeta tarjeta = new Tarjeta(new GridBagLayout());
        tarjeta.setBorder(BorderFactory.createEmptyBorder(32, 40, 32, 40));

        GridBagConstraints g = restricciones();

        int fila = 0;
        java.net.URL recursoImagen = getClass().getResource("/login-hero.png");
        if (recursoImagen != null) {
            Image imagen = new ImageIcon(recursoImagen).getImage().getScaledInstance(330, 110, Image.SCALE_SMOOTH);
            JLabel ilustracion = new JLabel(new ImageIcon(imagen));
            ilustracion.setHorizontalAlignment(SwingConstants.CENTER);
            agregar(tarjeta, ilustracion, g, 0, fila++, 2);
            agregar(tarjeta, espaciador(14), g, 0, fila++, 2);
        }

        JLabel insignia = new JLabel("EB", SwingConstants.CENTER) {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g2 = (Graphics2D) graphics.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(AZUL);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                g2.setColor(Color.WHITE);
                g2.setFont(new Font("Segoe UI", Font.BOLD, 19));
                FontMetrics fm = g2.getFontMetrics();
                int x = (getWidth() - fm.stringWidth("EB")) / 2;
                int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                g2.drawString("EB", x, y);
                g2.dispose();
            }
        };
        insignia.setPreferredSize(new Dimension(48, 48));
        agregar(tarjeta, insignia, g, 0, fila++, 2);

        JLabel titulo = new JLabel("EUREKABANK", SwingConstants.CENTER);
        titulo.setForeground(AZUL);
        titulo.setFont(new Font("Segoe UI", Font.BOLD, 22));
        agregar(tarjeta, titulo, g, 0, fila++, 2);

        JLabel subtitulo = new JLabel("Banca personal segura", SwingConstants.CENTER);
        subtitulo.setForeground(MUTED);
        subtitulo.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        agregar(tarjeta, subtitulo, g, 0, fila++, 2);

        agregar(tarjeta, espaciador(18), g, 0, fila++, 2);

        JLabel lblUsuario = new JLabel("Usuario");
        lblUsuario.setForeground(TEXTO_OSCURO);
        lblUsuario.setFont(new Font("Segoe UI", Font.BOLD, 12));
        agregar(tarjeta, lblUsuario, g, 0, fila++, 2);
        agregar(tarjeta, usuario, g, 0, fila++, 2);

        agregar(tarjeta, espaciador(10), g, 0, fila++, 2);

        JLabel lblPass = new JLabel("Contraseña");
        lblPass.setForeground(TEXTO_OSCURO);
        lblPass.setFont(new Font("Segoe UI", Font.BOLD, 12));
        agregar(tarjeta, lblPass, g, 0, fila++, 2);
        agregar(tarjeta, contrasena, g, 0, fila++, 2);

        contrasena.addActionListener(e -> iniciarSesion());
        usuario.addActionListener(e -> contrasena.requestFocusInWindow());

        agregar(tarjeta, espaciador(22), g, 0, fila++, 2);

        BotonPrimario ingresar = new BotonPrimario("Iniciar sesión");
        ingresar.addActionListener(e -> iniciarSesion());
        agregar(tarjeta, ingresar, g, 0, fila++, 2);

        exterior.add(tarjeta);
        return exterior;
    }

    private JPanel crearPanelPrincipal() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(FONDO);

        // 1. Barra superior corporativa
        JPanel topbar = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setColor(AZUL);
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(new Color(255, 255, 255, 15));
                g2.fillRect(0, getHeight() - 1, getWidth(), 1);
                g2.dispose();
            }
        };
        topbar.setPreferredSize(new Dimension(0, 60));
        topbar.setBorder(BorderFactory.createEmptyBorder(0, 28, 0, 28));

        JLabel logo = new JLabel("EUREKABANK");
        logo.setForeground(Color.WHITE);
        logo.setFont(new Font("Segoe UI", Font.BOLD, 20));

        lblUsuarioSesion.setForeground(new Color(229, 219, 247));
        lblUsuarioSesion.setFont(new Font("Segoe UI", Font.BOLD, 14));

        BotonSecundario salir = new BotonSecundario("Cerrar sesión");
        salir.addActionListener(e -> {
            try { controlador.cerrarSesion(); } catch (Exception ignored) {}
            usuario.setText("");
            contrasena.setText("");
            cuentaActiva = null;
            tablaModelo.setRowCount(0);
            tarjetas.show(contenido, "login");
        });

        BotonSecundario agencias = new BotonSecundario("Agencias y rutas");
        agencias.addActionListener(e -> abrirAgencias());
        JPanel acciones = new JPanel(new GridLayout(1, 2, 8, 0));
        acciones.setOpaque(false);
        acciones.add(agencias);
        acciones.add(salir);

        topbar.add(logo, BorderLayout.WEST);
        topbar.add(lblUsuarioSesion, BorderLayout.CENTER);
        topbar.add(acciones, BorderLayout.EAST);
        root.add(topbar, BorderLayout.NORTH);

        // 2. Contenedor central con scroll
        JPanel cuerpo = new JPanel();
        cuerpo.setLayout(new BoxLayout(cuerpo, BoxLayout.Y_AXIS));
        cuerpo.setBackground(FONDO);
        cuerpo.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        // Sección encabezado Mis Cuentas
        JPanel secHeader = new JPanel(new BorderLayout());
        secHeader.setOpaque(false);
        secHeader.setMaximumSize(new Dimension(Short.MAX_VALUE, 46));

        JPanel textoSec = new JPanel(new GridLayout(2, 1, 0, 2));
        textoSec.setOpaque(false);
        JLabel eyebrow = new JLabel("TU DINERO, DE UN VISTAZO");
        eyebrow.setForeground(TURQUESA);
        eyebrow.setFont(new Font("Segoe UI", Font.BOLD, 11));
        JLabel tituloSec = new JLabel("Mis cuentas");
        tituloSec.setForeground(AZUL);
        tituloSec.setFont(new Font("Segoe UI", Font.BOLD, 22));
        textoSec.add(eyebrow);
        textoSec.add(tituloSec);

        activas.setText("0 activas");
        activas.setForeground(MUTED);
        activas.setFont(new Font("Segoe UI", Font.BOLD, 13));

        secHeader.add(textoSec, BorderLayout.WEST);
        secHeader.add(activas, BorderLayout.EAST);
        cuerpo.add(secHeader);
        cuerpo.add(espaciador(12));

        // Tarjetas de Cuentas
        panelCuentasTarjetas.setOpaque(false);
        cuerpo.add(panelCuentasTarjetas);
        cuerpo.add(espaciador(14));

        // Estado Vacío: Sin cuenta seleccionada
        cuerpo.add(cardVacioSeleccion);

        // Setup panelOperacionesContainer
        panelOperacionesContainer.setLayout(new BoxLayout(panelOperacionesContainer, BoxLayout.Y_AXIS));
        panelOperacionesContainer.setOpaque(false);
        panelOperacionesContainer.setVisible(false);

        // Banner Cuenta Activa
        Tarjeta bannerActiva = new Tarjeta(new BorderLayout(10, 0));
        bannerActiva.setFondoCustom(new Color(240, 233, 255));
        bannerActiva.setBordeCustom(new Color(215, 199, 247));
        bannerActiva.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
        lblBannerCuentaActiva.setForeground(AZUL);
        lblBannerCuentaActiva.setFont(new Font("Segoe UI", Font.BOLD, 14));
        JLabel hintCambio = new JLabel("Haga clic en otra cuenta arriba para cambiar", SwingConstants.RIGHT);
        hintCambio.setForeground(MUTED);
        hintCambio.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        bannerActiva.add(lblBannerCuentaActiva, BorderLayout.CENTER);
        bannerActiva.add(hintCambio, BorderLayout.EAST);
        panelOperacionesContainer.add(bannerActiva);
        panelOperacionesContainer.add(espaciador(14));

        // 3. Cuadrícula de Operaciones (3 tarjetas de transacciones)
        gridOperaciones.setOpaque(false);

        // Tarjeta 1: Registrar Depósito
        Tarjeta cardDeposito = new Tarjeta(new BorderLayout(10, 10));
        cardDeposito.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));
        JLabel tDeposito = new JLabel("Registrar depósito");
        tDeposito.setForeground(AZUL);
        tDeposito.setFont(new Font("Segoe UI", Font.BOLD, 16));
        cardDeposito.add(tDeposito, BorderLayout.NORTH);

        JPanel pDepCampos = new JPanel(new GridLayout(0, 1, 0, 6));
        pDepCampos.setOpaque(false);
        pDepCampos.add(crearChipCuenta("Cuenta destino:", lblChipDeposito));
        pDepCampos.add(etiquetaCampo("Importe en la moneda de la cuenta"));
        pDepCampos.add(importeDeposito);
        cardDeposito.add(pDepCampos, BorderLayout.CENTER);

        BotonPrimario btnDeposito = new BotonPrimario("Confirmar depósito");
        btnDeposito.addActionListener(e -> depositar());
        cardDeposito.add(btnDeposito, BorderLayout.SOUTH);
        gridOperaciones.add(cardDeposito);

        // Tarjeta 2: Registrar Retiro
        Tarjeta cardRetiro = new Tarjeta(new BorderLayout(10, 10));
        cardRetiro.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));
        JLabel tRetiro = new JLabel("Registrar retiro");
        tRetiro.setForeground(AZUL);
        tRetiro.setFont(new Font("Segoe UI", Font.BOLD, 16));
        cardRetiro.add(tRetiro, BorderLayout.NORTH);

        JPanel pRetCampos = new JPanel(new GridLayout(0, 1, 0, 6));
        pRetCampos.setOpaque(false);
        pRetCampos.add(crearChipCuenta("Cuenta origen:", lblChipRetiro));
        pRetCampos.add(etiquetaCampo("Importe en la moneda de la cuenta"));
        pRetCampos.add(importeRetiro);
        cardRetiro.add(pRetCampos, BorderLayout.CENTER);

        BotonPrimario btnRetiro = new BotonPrimario("Confirmar retiro");
        btnRetiro.addActionListener(e -> retirar());
        cardRetiro.add(btnRetiro, BorderLayout.SOUTH);
        gridOperaciones.add(cardRetiro);

        // Tarjeta 3: Transferir (con selector de cuentas compatibles por divisa)
        Tarjeta cardTransfer = new Tarjeta(new BorderLayout(10, 10));
        cardTransfer.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));
        JLabel tTransfer = new JLabel("Transferir");
        tTransfer.setForeground(AZUL);
        tTransfer.setFont(new Font("Segoe UI", Font.BOLD, 16));
        cardTransfer.add(tTransfer, BorderLayout.NORTH);

        JPanel pTransCampos = new JPanel(new GridLayout(0, 1, 0, 4));
        pTransCampos.setOpaque(false);
        pTransCampos.add(crearChipCuenta("Cuenta de origen:", lblChipOrigen));
        pTransCampos.add(etiquetaCampo("Cuenta de destino · 8 dígitos, misma moneda"));

        cuentaDestino.setEditable(true);
        cuentaDestino.setRenderer(new DefaultListCellRenderer() {
            @Override
            public java.awt.Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                controlador.cuentas().stream().filter(c -> c.numero().equals(value)).findFirst()
                        .ifPresent(c -> setText(c.numero() + " · " + c.nombreMoneda() + " (" + c.simbolo() + " " + c.saldoFormateado() + ")"));
                return this;
            }
        });

        pTransCampos.add(cuentaDestino);
        resumenTransferencia.setForeground(MUTED);
        resumenTransferencia.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        pTransCampos.add(resumenTransferencia);
        pTransCampos.add(etiquetaCampo("Importe en la moneda de la cuenta"));
        pTransCampos.add(importeTransferencia);
        cardTransfer.add(pTransCampos, BorderLayout.CENTER);

        cuentaDestino.addActionListener(e -> resumirDestino());

        BotonPrimario btnTransfer = new BotonPrimario("Confirmar transferencia");
        btnTransfer.addActionListener(e -> transferir());
        cardTransfer.add(btnTransfer, BorderLayout.SOUTH);
        gridOperaciones.add(cardTransfer);

        panelOperacionesContainer.add(gridOperaciones);
        panelOperacionesContainer.add(espaciador(18));

        // 4. Tarjeta Tabla de Movimientos (Actualizada en tiempo real)
        Tarjeta cardTabla = new Tarjeta(new BorderLayout(10, 10));
        cardTabla.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));

        JPanel headerTabla = new JPanel(new BorderLayout());
        headerTabla.setOpaque(false);
        lblTituloTabla.setForeground(AZUL);
        lblTituloTabla.setFont(new Font("Segoe UI", Font.BOLD, 16));

        BotonSecundario btnRefrescarMovs = new BotonSecundario("↻ Actualizar movimientos");
        btnRefrescarMovs.setToolTipText("Consultar movimientos directamente a la base de datos");
        btnRefrescarMovs.addActionListener(e -> {
            if (cuentaActiva != null) {
                estado.setText("Consultando movimientos en la base de datos...");
                ejecutar(() -> controlador.consultarMovimientos(cuentaActiva.numero()), this::mostrarMovimientos);
            }
        });

        headerTabla.add(lblTituloTabla, BorderLayout.WEST);
        headerTabla.add(btnRefrescarMovs, BorderLayout.EAST);
        cardTabla.add(headerTabla, BorderLayout.NORTH);

        JTable tabla = new JTable(tablaModelo);
        tabla.setRowHeight(32);
        tabla.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        tabla.setForeground(TEXTO_OSCURO);
        tabla.setGridColor(new Color(236, 231, 243));
        tabla.setShowVerticalLines(false);
        tabla.setShowHorizontalLines(true);
        tabla.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        tabla.getTableHeader().setBackground(new Color(250, 248, 253));
        tabla.getTableHeader().setForeground(MUTED);
        tabla.getTableHeader().setPreferredSize(new Dimension(0, 34));

        JScrollPane scroll = new JScrollPane(tabla);
        scroll.setBorder(BorderFactory.createLineBorder(new Color(231, 224, 239), 1, true));
        scroll.getViewport().setBackground(Color.WHITE);
        scroll.setPreferredSize(new Dimension(0, 200));
        cardTabla.add(scroll, BorderLayout.CENTER);

        estado.setForeground(MUTED);
        estado.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        cardTabla.add(estado, BorderLayout.SOUTH);

        panelOperacionesContainer.add(cardTabla);

        cuerpo.add(panelOperacionesContainer);

        JScrollPane rootScroll = new JScrollPane(cuerpo);
        rootScroll.setBorder(null);
        rootScroll.getVerticalScrollBar().setUnitIncrement(16);
        rootScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        root.add(rootScroll, BorderLayout.CENTER);

        return root;
    }

    private JPanel crearPanelAgencias() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(FONDO);

        JPanel barra = new JPanel(new BorderLayout());
        barra.setBackground(AZUL);
        barra.setPreferredSize(new Dimension(0, 60));
        barra.setBorder(BorderFactory.createEmptyBorder(0, 28, 0, 28));
        JLabel titulo = new JLabel("Agencias y rutas");
        titulo.setForeground(Color.WHITE);
        titulo.setFont(new Font("Segoe UI", Font.BOLD, 20));
        BotonSecundario volver = new BotonSecundario("‹ Volver a mis cuentas");
        volver.addActionListener(e -> tarjetas.show(contenido, "principal"));
        barra.add(titulo, BorderLayout.WEST);
        barra.add(volver, BorderLayout.EAST);
        root.add(barra, BorderLayout.NORTH);

        contenedorMapa.setOpaque(false);
        root.add(contenedorMapa, BorderLayout.CENTER);
        return root;
    }

    private void abrirAgencias() {
        if (mapaWeb == null) {
            try {
                mapaWeb = new PanelMapaWeb();
            } catch (RuntimeException | LinkageError e) {
                aviso("No se pudo iniciar el mapa embebido (JavaFX): " + e.getMessage());
                return;
            }
            contenedorMapa.add(mapaWeb, BorderLayout.CENTER);
        }
        mapaWeb.cargar(paginaAviso("Cargando agencias…"));
        tarjetas.show(contenido, "agencias");
        ejecutar(() -> {
            try { return MapaAgenciasHtml.generar(controlador.listarAgencias()); }
            catch (IllegalStateException | java.io.IOException e) {
                return paginaAviso(e.getMessage() + " Vuelva a abrir «Agencias y rutas».");
            }
        }, mapaWeb::cargar);
    }

    private static String paginaAviso(String texto) {
        return "<body style=\"font:15px 'Segoe UI',sans-serif;color:#655d74;padding:24px\">"
                + texto.replace("&", "&amp;").replace("<", "&lt;") + "</body>";
    }

    private void iniciarSesion() {
        String u = usuario.getText().strip();
        String c = new String(contrasena.getPassword());
        if (u.isEmpty() || c.isEmpty()) {
            aviso("Ingrese usuario y contraseña.");
            return;
        }
        ejecutar(() -> {
            try { return controlador.iniciarSesion(u, c) ? null : "Usuario o contraseña incorrectos."; }
            catch (IllegalStateException e) { return e.getMessage(); }
        }, (String error) -> {
            if (error == null) {
                lblUsuarioSesion.setText("Sesión de " + u);
                refrescarCuentasYSaldos(null);
                tarjetas.show(contenido, "principal");
            } else {
                aviso(error);
            }
        });
    }

    private void depositar() {
        if (cuentaActiva == null) { aviso("Seleccione una cuenta activa para el depósito."); return; }
        BigDecimal valor;
        try { valor = new BigDecimal(importeDeposito.getText().strip().replace(',', '.')); }
        catch (NumberFormatException e) { aviso("Ingrese un importe numérico válido."); return; }
        if (valor.signum() <= 0 || valor.scale() > 2) { aviso("El importe debe ser positivo y tener hasta 2 decimales."); return; }

        final String cuentaTarget = cuentaActiva.numero();
        ejecutar(() -> controlador.registrarDeposito(cuentaTarget, valor), (Boolean ok) -> {
            if (Boolean.TRUE.equals(ok)) {
                importeDeposito.setText("");
                estado.setText("Depósito registrado exitosamente en cuenta " + cuentaTarget + ".");
                refrescarCuentasYSaldos(cuentaTarget);
            } else {
                aviso("No se pudo registrar el depósito.");
            }
        });
    }

    private void retirar() {
        if (cuentaActiva == null) { aviso("Seleccione una cuenta activa para el retiro."); return; }
        BigDecimal valor;
        try { valor = new BigDecimal(importeRetiro.getText().strip().replace(',', '.')); }
        catch (NumberFormatException e) { aviso("Ingrese un importe numérico válido."); return; }
        if (valor.signum() <= 0 || valor.scale() > 2) { aviso("El importe debe ser positivo y tener hasta 2 decimales."); return; }

        final String cuentaTarget = cuentaActiva.numero();
        ejecutar(() -> controlador.registrarRetiro(cuentaTarget, valor), (Boolean ok) -> {
            if (Boolean.TRUE.equals(ok)) {
                importeRetiro.setText("");
                estado.setText("Retiro registrado exitosamente en cuenta " + cuentaTarget + ".");
                refrescarCuentasYSaldos(cuentaTarget);
            } else {
                aviso("No se pudo registrar el retiro. Verifique saldo disponible.");
            }
        });
    }

    private void transferir() {
        if (cuentaActiva == null) { aviso("Seleccione una cuenta activa de origen."); return; }
        String destino = destinoEscrito();
        if (!destino.matches("[0-9]{8}")) { aviso("Escriba el número de la cuenta de destino (8 dígitos)."); return; }
        if (cuentaActiva.numero().equals(destino)) {
            aviso("La cuenta de destino debe ser diferente a la de origen.");
            return;
        }
        BigDecimal valor;
        try { valor = new BigDecimal(importeTransferencia.getText().strip().replace(',', '.')); }
        catch (NumberFormatException e) { aviso("Ingrese un importe numérico válido."); return; }
        if (valor.signum() <= 0 || valor.scale() > 2) { aviso("El importe debe ser positivo y tener hasta 2 decimales."); return; }

        final String origenNum = cuentaActiva.numero();
        final String destNum = destino;
        ejecutar(() -> controlador.transferir(origenNum, destNum, valor), (Boolean ok) -> {
            if (Boolean.TRUE.equals(ok)) {
                importeTransferencia.setText("");
                estado.setText("Transferencia registrada exitosamente entre " + origenNum + " y " + destNum + ".");
                refrescarCuentasYSaldos(origenNum);
            } else {
                aviso("Transferencia rechazada. Verifique que la cuenta de destino exista, esté activa, sea de la misma moneda y que tenga saldo suficiente.");
            }
        });
    }

    private void refrescarCuentasYSaldos(String cuentaPreferida) {
        ejecutar(() -> {
            controlador.recargarCuentas();
            return controlador.cuentas();
        }, cuentas -> {
            panelCuentasTarjetas.removeAll();
            for (Cuenta c : cuentas) {
                panelCuentasTarjetas.add(new TarjetaCuentaEB(c));
            }
            activas.setText(cuentas.size() + " activas");
            ajustarResponsividad();

            Cuenta aSeleccionar = null;
            for (Cuenta c : cuentas) {
                if (cuentaPreferida != null && c.numero().equals(cuentaPreferida)) {
                    aSeleccionar = c;
                    break;
                } else if (cuentaPreferida == null && cuentaActiva != null && c.numero().equals(cuentaActiva.numero())) {
                    aSeleccionar = c;
                    break;
                }
            }

            if (aSeleccionar == null && !cuentas.isEmpty()) {
                aSeleccionar = cuentas.get(0);
            }

            if (aSeleccionar != null) {
                seleccionarCuenta(aSeleccionar, true);
            } else {
                cuentaActiva = null;
                cardVacioSeleccion.setVisible(true);
                panelOperacionesContainer.setVisible(false);
            }
        });
    }

    private void seleccionarCuenta(Cuenta c, boolean cargarMovimientos) {
        this.cuentaActiva = c;
        cardVacioSeleccion.setVisible(false);
        panelOperacionesContainer.setVisible(true);

        lblBannerCuentaActiva.setText("Operando sobre la cuenta: " + c.numero() + " · " + c.nombreMoneda() + " (" + c.simbolo() + " " + c.saldoFormateado() + ")");
        lblTituloTabla.setText("Movimientos de la cuenta " + c.numero());

        String chipTexto = c.numero() + " · " + c.nombreMoneda() + " (" + c.simbolo() + ")";
        lblChipDeposito.setText(chipTexto);
        lblChipRetiro.setText(chipTexto);
        lblChipOrigen.setText(chipTexto);

        actualizarDestino();
        actualizarEstilosTarjetas();

        if (cargarMovimientos) {
            tablaModelo.setRowCount(0);
            estado.setText("Cargando movimientos de la cuenta " + c.numero() + "...");
            ejecutar(() -> controlador.consultarMovimientos(c.numero()), this::mostrarMovimientos);
        }
    }

    private void actualizarEstilosTarjetas() {
        for (java.awt.Component comp : panelCuentasTarjetas.getComponents()) {
            if (comp instanceof TarjetaCuentaEB card) {
                card.actualizarSeleccion(cuentaActiva != null && card.getCuenta().numero().equals(cuentaActiva.numero()));
            }
        }
    }

    private void ajustarResponsividad() {
        int w = ventana.getWidth();
        int cols = (w < 720) ? 1 : (w < 980 ? 2 : 3);
        panelCuentasTarjetas.setLayout(new GridLayout(0, cols, 12, 12));

        int n = panelCuentasTarjetas.getComponentCount();
        if (n > 0) {
            int rows = (int) Math.ceil((double) n / cols);
            int h = rows * 82 + (rows - 1) * 12;
            Dimension d = new Dimension(w - 70, h);
            panelCuentasTarjetas.setPreferredSize(d);
            panelCuentasTarjetas.setMaximumSize(new Dimension(Short.MAX_VALUE, h));
        }

        if (w < 840) {
            gridOperaciones.setLayout(new GridLayout(0, 1, 12, 12));
        } else {
            gridOperaciones.setLayout(new GridLayout(1, 3, 14, 14));
        }

        panelCuentasTarjetas.revalidate();
        gridOperaciones.revalidate();
        contenido.revalidate();
        contenido.repaint();
    }

    private void actualizarDestino() {
        cuentaDestino.removeAllItems();
        if (cuentaActiva != null) {
            for (Cuenta c : controlador.cuentas()) {
                if (!c.numero().equals(cuentaActiva.numero()) && cuentaActiva.moneda().equals(c.moneda())) {
                    cuentaDestino.addItem(c.numero());
                }
            }
        }
        cuentaDestino.setSelectedItem("");
        resumirDestino();
    }

    private String destinoEscrito() {
        Object valor = cuentaDestino.getEditor().getItem();
        return valor == null ? "" : valor.toString().strip();
    }

    private void resumirDestino() {
        String destino = destinoEscrito();
        if (cuentaActiva == null || !destino.matches("[0-9]{8}")) {
            resumenTransferencia.setText("Escriba el número de la cuenta de destino (8 dígitos).");
        } else {
            resumenTransferencia.setText("Desde " + cuentaActiva.numero() + " hacia " + destino + " (" + cuentaActiva.nombreMoneda() + ")");
        }
    }
    private class TarjetaCuentaEB extends Tarjeta {
        private final Cuenta cuenta;
        private final JLabel lblEstado;
        private final JLabel lblSaldo;

        TarjetaCuentaEB(Cuenta cuenta) {
            super(new BorderLayout(10, 0));
            this.cuenta = cuenta;
            boolean esSeleccionada = (cuentaActiva != null && cuenta.numero().equals(cuentaActiva.numero()));
            setFondoCustom(esSeleccionada ? new Color(240, 233, 255) : Color.WHITE);
            setBordeCustom(esSeleccionada ? TURQUESA : BORDE);
            setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            add(new InsigniaEB(), BorderLayout.WEST);

            JPanel centro = new JPanel(new GridLayout(3, 1, 0, 1));
            centro.setOpaque(false);
            JLabel lblMoneda = new JLabel(cuenta.nombreMoneda().toUpperCase());
            lblMoneda.setForeground(MUTED);
            lblMoneda.setFont(new Font("Segoe UI", Font.BOLD, 10));

            JLabel lblNum = new JLabel(cuenta.numero());
            lblNum.setForeground(AZUL);
            lblNum.setFont(new Font("Segoe UI", Font.BOLD, 15));

            lblEstado = new JLabel(esSeleccionada ? "✓ Seleccionada" : "Clic para operar");
            lblEstado.setForeground(esSeleccionada ? TURQUESA : MUTED);
            lblEstado.setFont(new Font("Segoe UI", esSeleccionada ? Font.BOLD : Font.PLAIN, 11));

            centro.add(lblMoneda);
            centro.add(lblNum);
            centro.add(lblEstado);
            add(centro, BorderLayout.CENTER);

            JPanel der = new JPanel(new GridLayout(2, 1, 0, 2));
            der.setOpaque(false);
            JLabel lblDisp = new JLabel("Saldo", SwingConstants.RIGHT);
            lblDisp.setForeground(MUTED);
            lblDisp.setFont(new Font("Segoe UI", Font.PLAIN, 11));

            lblSaldo = new JLabel(cuenta.simbolo() + " " + cuenta.saldoFormateado(), SwingConstants.RIGHT);
            lblSaldo.setForeground(AZUL);
            lblSaldo.setFont(new Font("Segoe UI", Font.BOLD, 15));

            der.add(lblDisp);
            der.add(lblSaldo);
            add(der, BorderLayout.EAST);

            addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    seleccionarCuenta(cuenta, true);
                }
            });
        }

        Cuenta getCuenta() { return cuenta; }

        void actualizarSeleccion(boolean esSeleccionada) {
            setFondoCustom(esSeleccionada ? new Color(240, 233, 255) : Color.WHITE);
            setBordeCustom(esSeleccionada ? TURQUESA : BORDE);
            lblEstado.setText(esSeleccionada ? "✓ Seleccionada" : "Clic para operar");
            lblEstado.setForeground(esSeleccionada ? TURQUESA : MUTED);
            lblEstado.setFont(new Font("Segoe UI", esSeleccionada ? Font.BOLD : Font.PLAIN, 11));
            lblSaldo.setText(cuenta.simbolo() + " " + cuenta.saldoFormateado());
            repaint();
        }
    }

    private static JPanel crearCardVacioSeleccion() {
        Tarjeta card = new Tarjeta(new GridBagLayout());
        card.setBorder(BorderFactory.createEmptyBorder(28, 20, 28, 20));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0; c.gridy = 0; c.anchor = GridBagConstraints.CENTER;
        JLabel emoji = new JLabel("👆");
        emoji.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 32));
        card.add(emoji, c);

        c.gridy = 1;
        JLabel titulo = new JLabel("Seleccione una cuenta para operar");
        titulo.setForeground(AZUL);
        titulo.setFont(new Font("Segoe UI", Font.BOLD, 17));
        card.add(titulo, c);

        c.gridy = 2;
        JLabel desc = new JLabel("Haga clic en cualquiera de sus cuentas arriba para ver sus movimientos o realizar depósitos, retiros y transferencias.");
        desc.setForeground(MUTED);
        desc.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        card.add(desc, c);
        return card;
    }

    private static JPanel crearChipCuenta(String etiqueta, JLabel lblValor) {
        JPanel p = new JPanel(new BorderLayout(8, 2));
        p.setBackground(new Color(250, 248, 253));
        p.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(215, 199, 247), 1, true),
            BorderFactory.createEmptyBorder(6, 10, 6, 10)
        ));
        JLabel lbl = new JLabel(etiqueta);
        lbl.setForeground(MUTED);
        lbl.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblValor.setForeground(AZUL);
        lblValor.setFont(new Font("Segoe UI", Font.BOLD, 13));
        p.add(lbl, BorderLayout.NORTH);
        p.add(lblValor, BorderLayout.CENTER);
        return p;
    }

    private void mostrarMovimientos(List<Movimiento> movimientos) {
        tablaModelo.setRowCount(0);
        for (Movimiento m : movimientos) {
            tablaModelo.addRow(new Object[]{m.numero(), m.cuenta(), m.fecha(), m.tipo(), m.accion(), m.importe(),
                    m.cuentaReferencia() == null || m.cuentaReferencia().isBlank() ? "—" : m.cuentaReferencia()});
        }
        if (movimientos.isEmpty()) {
            estado.setText("No hay movimientos registrados para esta cuenta.");
        } else {
            estado.setText("Se cargaron " + movimientos.size() + " movimientos en tiempo real.");
        }
    }

    private <T> void ejecutar(Llamada<T> llamada, Consumer<T> respuesta) {
        new SwingWorker<T, Void>() {
            @Override protected T doInBackground() throws Exception { return llamada.ejecutar(); }
            @Override protected void done() {
                try { respuesta.accept(get()); }
                catch (InterruptedException e) { Thread.currentThread().interrupt(); aviso("Solicitud interrumpida."); }
                catch (ExecutionException e) { aviso("No se pudo comunicar con EurekaBank: " + e.getCause().getMessage()); }
            }
        }.execute();
    }

    private static JLabel etiquetaCampo(String texto) {
        JLabel l = new JLabel(texto);
        l.setForeground(TEXTO_OSCURO);
        l.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        return l;
    }

    private static JTextField campoTexto(int cols) {
        JTextField tf = new JTextField(cols);
        tf.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        tf.setForeground(TEXTO_OSCURO);
        tf.setBackground(Color.WHITE);
        tf.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(198, 187, 211), 1, true),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)));
        return tf;
    }

    private static JPasswordField campoPassword(int cols) {
        JPasswordField pf = new JPasswordField(cols);
        pf.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        pf.setForeground(TEXTO_OSCURO);
        pf.setBackground(Color.WHITE);
        pf.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(198, 187, 211), 1, true),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)));
        return pf;
    }

    private static JComponent espaciador(int alto) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setPreferredSize(new Dimension(1, alto));
        p.setMaximumSize(new Dimension(Short.MAX_VALUE, alto));
        return p;
    }

    private static GridBagConstraints restricciones() {
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 4, 4, 4);
        g.fill = GridBagConstraints.HORIZONTAL;
        return g;
    }

    private static void agregar(JPanel panel, JComponent comp, GridBagConstraints g, int col, int fila, int ancho) {
        g.gridx = col;
        g.gridy = fila;
        g.gridwidth = ancho;
        panel.add(comp, g);
    }

    private void aviso(String msg) {
        JOptionPane.showMessageDialog(ventana, msg, "EurekaBank", JOptionPane.INFORMATION_MESSAGE);
    }

    @FunctionalInterface private interface Llamada<T> { T ejecutar() throws Exception; }

    private static class Tarjeta extends JPanel {
        private Color fondoCustom = null;
        private Color bordeCustom = null;
        Tarjeta(LayoutManager layout) { super(layout); setOpaque(false); }
        void setFondoCustom(Color c) { this.fondoCustom = c; repaint(); }
        void setBordeCustom(Color c) { this.bordeCustom = c; repaint(); }
        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(fondoCustom != null ? fondoCustom : Color.WHITE);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
            g2.setColor(bordeCustom != null ? bordeCustom : BORDE);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static class InsigniaEB extends JComponent {
        InsigniaEB() {
            setPreferredSize(new Dimension(42, 42));
            setMinimumSize(new Dimension(42, 42));
        }
        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(AZUL);
            g2.fillRoundRect(0, 0, 42, 42, 10, 10);
            g2.setColor(Color.WHITE);
            g2.setFont(new Font("Segoe UI", Font.BOLD, 15));
            FontMetrics fm = g2.getFontMetrics();
            int x = (42 - fm.stringWidth("EB")) / 2;
            int y = (42 - fm.getHeight()) / 2 + fm.getAscent();
            g2.drawString("EB", x, y);
            g2.dispose();
        }
    }

    private static class BotonPrimario extends JButton {
        BotonPrimario(String texto) {
            super(texto);
            setContentAreaFilled(false);
            setFocusPainted(false);
            setBorderPainted(false);
            setOpaque(false);
            setForeground(Color.WHITE);
            setFont(new Font("Segoe UI", Font.BOLD, 13));
            setCursor(new Cursor(Cursor.HAND_CURSOR));
            setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
        }
        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color bg = getModel().isPressed() ? new Color(71, 35, 143)
                     : getModel().isRollover() ? new Color(103, 64, 194)
                     : AZUL;
            g2.setColor(bg);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static class BotonSecundario extends JButton {
        BotonSecundario(String texto) {
            super(texto);
            setContentAreaFilled(false);
            setFocusPainted(false);
            setBorderPainted(false);
            setOpaque(false);
            setForeground(AZUL);
            setFont(new Font("Segoe UI", Font.BOLD, 12));
            setCursor(new Cursor(Cursor.HAND_CURSOR));
            setBorder(BorderFactory.createEmptyBorder(7, 14, 7, 14));
        }
        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color bg = getModel().isRollover() ? new Color(240, 233, 255) : Color.WHITE;
            g2.setColor(bg);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
            g2.setColor(BORDE);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static class FondoGradiente extends JPanel {
        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setPaint(new GradientPaint(0, 0, new Color(33, 17, 57), getWidth(), getHeight(), new Color(70, 38, 128)));
            g.fillRect(0, 0, getWidth(), getHeight());
            g.setColor(new Color(255, 255, 255, 18));
            g.fillOval(getWidth() - 230, -130, 360, 360);
            g.dispose();
        }
    }
}