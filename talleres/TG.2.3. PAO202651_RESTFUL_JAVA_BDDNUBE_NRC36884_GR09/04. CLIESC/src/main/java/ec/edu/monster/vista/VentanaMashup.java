package ec.edu.monster.vista;

import com.fasterxml.jackson.databind.JsonNode;
import ec.edu.monster.modelo.Cuenta;
import ec.edu.monster.servicios.ClienteEurekaRest;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Desktop;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.Window;
import java.math.BigDecimal;
import java.net.URI;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;

/** Bloques del Mashup: conversión de divisas (Frankfurter), pagos con código QR y agencias cercanas (OSRM). */
final class VentanaMashup extends JDialog {
    private static final double LAT_ESPE = -0.3126, LON_ESPE = -78.4458;

    private static final Color PRIMARIO = new Color(92, 53, 178);
    private static final Color PRIMARIO_OSCURO = new Color(71, 35, 143);
    private static final Color FONDO = new Color(247, 245, 251);
    private static final Color TEXTO = new Color(33, 25, 51);
    private static final Color MUTED = new Color(101, 93, 116);
    private static final Color BORDE = new Color(231, 224, 239);
    private static final Color SUAVE = new Color(240, 233, 255);
    private static final Color OSCURO = new Color(33, 17, 57);

    private final ClienteEurekaRest cliente;
    private final Supplier<String> token;
    private final Runnable alCambiarSaldo;
    private final JLabel estado = new JLabel("Conversión con Frankfurter, pagos con código QR y localizador de agencias.");

    private final JComboBox<Cuenta> cuentaConversion, cuentaPago;
    private final JTextField destino = new JTextField("EUR", 4), importeConversion = new JTextField(10);
    private final JLabel resultadoConversion = new JLabel(" ");
    private final JTextField contenidoQr = new JTextField(28), importePago = new JTextField(10);
    private final JLabel comercio = new JLabel("Consulte un QR para ver el comercio.");
    private final JButton pagar = boton("Confirmar pago", true);
    private final DefaultTableModel pagos = modelo("Fecha", "Comercio", "Cuenta", "Importe", "Estado");
    private final List<JsonNode> filasPagos = new ArrayList<>();
    private final JTextField ubicacion = new JTextField(LAT_ESPE + ", " + LON_ESPE, 18);
    private final DefaultTableModel agencias = modelo("Km", "Agencia", "Dirección", "Ciudad");
    private final List<JsonNode> filasAgencias = new ArrayList<>();
    private JTable tablaPagos, tablaAgencias;
    private JsonNode pendiente;
    private String contenidoPendiente;

    VentanaMashup(Window duenio, ClienteEurekaRest cliente, Supplier<String> token, List<Cuenta> cuentas, Runnable alCambiarSaldo) {
        this(duenio, cliente, token, cuentas, alCambiarSaldo, 0);
    }

    VentanaMashup(Window duenio, ClienteEurekaRest cliente, Supplier<String> token, List<Cuenta> cuentas,
                  Runnable alCambiarSaldo, int pestanaInicial) {
        super(duenio, "EurekaBank · Mashup", ModalityType.MODELESS);
        this.cliente = cliente;
        this.token = token;
        this.alCambiarSaldo = alCambiarSaldo;
        cuentaConversion = new JComboBox<>(cuentas.toArray(Cuenta[]::new));
        cuentaPago = new JComboBox<>(cuentas.toArray(Cuenta[]::new));

        getContentPane().setBackground(FONDO);
        JPanel raiz = new JPanel(new BorderLayout());
        raiz.setBackground(FONDO);
        raiz.add(cabecera(), BorderLayout.NORTH);

        JTabbedPane pestanas = new JTabbedPane();
        pestanas.setFont(new Font("Segoe UI", Font.BOLD, 13));
        pestanas.setBackground(FONDO);
        pestanas.setForeground(TEXTO);
        pestanas.addTab("Conversión de divisas", conversion());
        pestanas.addTab("Pagos QR", pagosQr());
        pestanas.addTab("Agencias y rutas", panelAgencias());
        if ("ADMIN".equalsIgnoreCase(ec.edu.monster.servicios.ClienteEurekaRest.rolDeToken(token.get()))) {
            pestanas.addTab("Códigos QR (ADMIN)", panelAdminQr());
        }
        raiz.add(pestanas, BorderLayout.CENTER);

        estado.setBorder(BorderFactory.createEmptyBorder(10, 18, 12, 18));
        estado.setForeground(MUTED);
        estado.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        raiz.add(estado, BorderLayout.SOUTH);

        setContentPane(raiz);
        setSize(940, 640);
        setLocationRelativeTo(duenio);
        if (pestanas.getTabCount() > 0) {
            pestanas.setSelectedIndex(Math.max(0, Math.min(pestanaInicial, pestanas.getTabCount() - 1)));
        }
        cargarPagos();
        cargarAgencias();
    }

    private JPanel cabecera() {
        JPanel cabecera = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setPaint(new GradientPaint(0, 0, OSCURO, getWidth(), 0, new Color(70, 38, 128)));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(new Color(255, 255, 255, 20));
                g2.fillOval(getWidth() - 160, -70, 220, 220);
                g2.dispose();
            }
        };
        cabecera.setPreferredSize(new java.awt.Dimension(0, 84));
        cabecera.setBorder(BorderFactory.createEmptyBorder(16, 22, 16, 22));

        JPanel textos = new JPanel();
        textos.setOpaque(false);
        textos.setLayout(new BoxLayout(textos, BoxLayout.Y_AXIS));
        JLabel marca = new JLabel("EurekaBank");
        marca.setForeground(Color.WHITE);
        marca.setFont(new Font("Segoe UI", Font.BOLD, 20));
        JLabel sub = new JLabel("Servicios Mashup · divisas, pagos QR y agencias");
        sub.setForeground(new Color(229, 219, 247));
        sub.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        textos.add(marca);
        textos.add(sub);
        cabecera.add(textos, BorderLayout.WEST);

        JLabel pista = new JLabel("Grupo 09");
        pista.setForeground(new Color(206, 189, 240));
        pista.setFont(new Font("Segoe UI", Font.BOLD, 11));
        pista.setHorizontalAlignment(SwingConstants.RIGHT);
        cabecera.add(pista, BorderLayout.EAST);
        return cabecera;
    }

    private JPanel conversion() {
        JPanel p = formulario();
        p.add(etiqueta("Cuenta (moneda de origen)"));
        p.add(cuentaConversion);
        p.add(etiqueta("Moneda de destino (ISO, 3 letras)"));
        p.add(destino);
        p.add(etiqueta("Importe"));
        p.add(importeConversion);
        JButton boton = boton("Consultar conversión", true);
        boton.addActionListener(e -> {
            Cuenta c = (Cuenta) cuentaConversion.getSelectedItem();
            BigDecimal importe = importe(importeConversion);
            if (c == null || importe == null) return;
            ejecutar(() -> cliente.convertir(token.get(), importe, c.moneda(), destino.getText()), r -> {
                resultadoConversion.setText(String.format("%s %s = %s %s", importe.setScale(2), r.path("monedaOrigen").asText(),
                        r.path("importeConvertido").decimalValue().setScale(2, java.math.RoundingMode.HALF_UP), r.path("monedaDestino").asText()));
                aviso("Tasa " + r.path("tasa").asText() + " · referencia " + r.path("fechaReferencia").asText("misma moneda") + " (Frankfurter). No mueve dinero.");
            });
        });
        p.add(boton);
        p.add(new JLabel());
        resultadoConversion.setForeground(PRIMARIO);
        resultadoConversion.setFont(new Font("Segoe UI", Font.BOLD, 20));
        p.add(resultadoConversion);
        p.add(pista("La conversión es informativa: no debita ni acredita saldo."));
        return envolver(p);
    }

    private JPanel pagosQr() {
        JPanel izquierda = formulario();
        izquierda.add(etiqueta("Contenido del código QR"));
        izquierda.add(contenidoQr);
        JPanel accionesQr = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        accionesQr.setOpaque(false);
        JButton imagen = boton("Cargar imagen del QR…", false), consultar = boton("Consultar comercio", true);
        imagen.addActionListener(e -> {
            JFileChooser selector = new JFileChooser();
            selector.setFileFilter(new FileNameExtensionFilter("Imágenes PNG/JPG", "png", "jpg", "jpeg"));
            if (selector.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
            ejecutar(() -> cliente.leerQr(token.get(), Files.readAllBytes(selector.getSelectedFile().toPath())), texto -> {
                contenidoQr.setText(texto);
                consultarQr();
            });
        });
        consultar.addActionListener(e -> consultarQr());
        accionesQr.add(imagen);
        accionesQr.add(consultar);
        izquierda.add(accionesQr);
        comercio.setForeground(TEXTO);
        comercio.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        izquierda.add(comercio);
        izquierda.add(etiqueta("Cuenta de origen"));
        izquierda.add(cuentaPago);
        izquierda.add(etiqueta("Importe"));
        izquierda.add(importePago);
        pagar.setEnabled(false);
        pagar.addActionListener(e -> pagar());
        izquierda.add(pagar);

        tablaPagos = tabla(pagos);
        JButton anular = boton("Anular seleccionado", false);
        anular.addActionListener(e -> anular());
        JPanel derecha = new JPanel(new BorderLayout(0, 10));
        derecha.setOpaque(false);
        derecha.add(titulo("Historial de pagos"), BorderLayout.NORTH);
        derecha.add(new JScrollPane(tablaPagos), BorderLayout.CENTER);
        derecha.add(anular, BorderLayout.SOUTH);

        JPanel p = new JPanel(new GridLayout(1, 2, 18, 0));
        p.setBackground(FONDO);
        p.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));
        p.add(envolver(izquierda));
        p.add(derecha);
        return p;
    }

    private JPanel panelAgencias() {
        JPanel barra = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        barra.setOpaque(false);
        barra.add(etiqueta("Su ubicación (lat, lon):"));
        barra.add(ubicacion);
        JButton ordenar = boton("Ordenar por distancia", false), ruta = boton("Ver ruta en el mapa", true);
        ordenar.addActionListener(e -> cargarAgencias());
        ruta.addActionListener(e -> abrirRuta());
        barra.add(ordenar);
        barra.add(ruta);

        tablaAgencias = tabla(agencias);
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setBackground(FONDO);
        p.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));
        p.add(barra, BorderLayout.NORTH);
        p.add(new JScrollPane(tablaAgencias), BorderLayout.CENTER);
        JLabel pie = pista("Por defecto se usa la ESPE (Sangolquí). La ruta se abre en OpenStreetMap con OSRM.");
        pie.setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));
        p.add(pie, BorderLayout.SOUTH);
        return p;
    }


    private JPanel panelAdminQr() {
        DefaultTableModel modeloComercios = modelo("ID", "Nombre", "RUC", "Dirección");
        DefaultTableModel modeloCodigos = modelo("idQr", "Comercio", "Token", "Expira");
        JTable tCom = tabla(modeloComercios);
        JTable tCod = tabla(modeloCodigos);
        JLabel imgEstado = new JLabel("Seleccione un código activo para ver la imagen.");
        JLabel qrImg = new JLabel();
        qrImg.setHorizontalAlignment(SwingConstants.CENTER);
        qrImg.setBorder(BorderFactory.createLineBorder(BORDE));

        JButton emitir = boton("Emitir QR del comercio seleccionado", true);
        JButton refrescar = boton("Refrescar", false);
        JButton ver = boton("Ver imagen del QR seleccionado", false);

        Runnable cargar = () -> ejecutar(() -> {
            var c = cliente.comercios(token.get());
            var q = cliente.codigosQr(token.get());
            return new Object[]{c, q};
        }, r -> {
            Object[] arr = (Object[]) r;
            com.fasterxml.jackson.databind.JsonNode comercios = (com.fasterxml.jackson.databind.JsonNode) arr[0];
            com.fasterxml.jackson.databind.JsonNode codigos = (com.fasterxml.jackson.databind.JsonNode) arr[1];
            modeloComercios.setRowCount(0);
            for (com.fasterxml.jackson.databind.JsonNode c : comercios)
                modeloComercios.addRow(new Object[]{c.path("idEstablecimiento").asLong(), c.path("nombre").asText(), c.path("ruc").asText(), c.path("direccion").asText()});
            modeloCodigos.setRowCount(0);
            for (com.fasterxml.jackson.databind.JsonNode q : codigos)
                modeloCodigos.addRow(new Object[]{q.path("idQr").asLong(), q.path("comercio").path("nombre").asText(), q.path("token").asText(), q.path("fechaExpiracion").asText()});
            aviso("Comercios y códigos QR actualizados.");
        });

        emitir.addActionListener(e -> {
            int fila = tCom.getSelectedRow();
            if (fila < 0) { aviso("Seleccione un comercio."); return; }
            long id = ((Number) modeloComercios.getValueAt(tCom.convertRowIndexToModel(fila), 0)).longValue();
            ejecutar(() -> {
                long idQr = cliente.emitirCodigoQr(token.get(), id);
                byte[] png = cliente.imagenQr(token.get(), idQr);
                return new Object[]{idQr, png};
            }, r -> {
                Object[] arr = (Object[]) r;
                byte[] png = (byte[]) arr[1];
                qrImg.setIcon(new javax.swing.ImageIcon(java.awt.Toolkit.getDefaultToolkit().createImage(png).getScaledInstance(220,220,java.awt.Image.SCALE_SMOOTH)));
                imgEstado.setText("QR emitido. idQr=" + arr[0]);
                cargar.run();
            });
        });
        refrescar.addActionListener(e -> cargar.run());
        ver.addActionListener(e -> {
            int fila = tCod.getSelectedRow();
            if (fila < 0) { aviso("Seleccione un código QR activo."); return; }
            long idQr = ((Number) modeloCodigos.getValueAt(tCod.convertRowIndexToModel(fila), 0)).longValue();
            ejecutar(() -> cliente.imagenQr(token.get(), idQr), png -> {
                byte[] b = (byte[]) png;
                qrImg.setIcon(new javax.swing.ImageIcon(java.awt.Toolkit.getDefaultToolkit().createImage(b).getScaledInstance(220,220,java.awt.Image.SCALE_SMOOTH)));
                imgEstado.setText("Mostrando QR id=" + idQr);
            });
        });

        JPanel p = new JPanel(new BorderLayout(10,10));
        p.setBackground(FONDO);
        p.setBorder(BorderFactory.createEmptyBorder(18,18,18,18));
        JPanel top = new JPanel(new GridLayout(1,2,10,0)); top.setOpaque(false);
        JPanel iz = new JPanel(new BorderLayout(0,6)); iz.setOpaque(false);
        iz.add(titulo("Comercios activos"), BorderLayout.NORTH);
        iz.add(new JScrollPane(tCom), BorderLayout.CENTER);
        JPanel izBtns = new JPanel(new FlowLayout(FlowLayout.LEFT,8,0)); izBtns.setOpaque(false); izBtns.add(emitir); izBtns.add(refrescar);
        iz.add(izBtns, BorderLayout.SOUTH);
        JPanel der = new JPanel(new BorderLayout(0,6)); der.setOpaque(false);
        der.add(titulo("Códigos QR activos"), BorderLayout.NORTH);
        der.add(new JScrollPane(tCod), BorderLayout.CENTER);
        der.add(ver, BorderLayout.SOUTH);
        top.add(iz); top.add(der);
        p.add(top, BorderLayout.CENTER);
        JPanel abajo = new JPanel(new BorderLayout()); abajo.setOpaque(false);
        abajo.add(imgEstado, BorderLayout.NORTH);
        abajo.add(new JScrollPane(qrImg), BorderLayout.CENTER);
        p.add(abajo, BorderLayout.SOUTH);
        cargar.run();
        return p;
    }
    private void consultarQr() {
        String contenido = contenidoQr.getText();
        ejecutar(() -> cliente.consultarPagoQr(token.get(), contenido), r -> {
            pendiente = r;
            contenidoPendiente = contenido;
            JsonNode c = r.path("comercio");
            comercio.setText("<html><b>" + escapar(c.path("nombre").asText()) + "</b><br>RUC " + escapar(c.path("ruc").asText())
                    + " · " + escapar(c.path("direccion").asText()) + "</html>");
            pagar.setEnabled(true);
            aviso("Revise el comercio, elija la cuenta y el importe, y confirme.");
        });
    }

    private void pagar() {
        Cuenta c = (Cuenta) cuentaPago.getSelectedItem();
        BigDecimal importe = importe(importePago);
        if (pendiente == null || c == null || importe == null) return;
        if (JOptionPane.showConfirmDialog(this, "¿Pagar " + importe + " a " + pendiente.path("comercio").path("nombre").asText()
                + " desde " + c.numero() + "?", "Confirmar pago", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        String clave = pendiente.path("claveIdempotencia").asText();
        ejecutar(() -> cliente.pagarQr(token.get(), c.numero(), contenidoPendiente, importe, clave), referencia -> {
            pendiente = null;
            pagar.setEnabled(false);
            aviso("Pago confirmado. Comprobante: " + referencia);
            cargarPagos();
            alCambiarSaldo.run();
        });
    }

    private void anular() {
        int fila = tablaPagos.getSelectedRow();
        if (fila < 0) { aviso("Seleccione un pago del historial."); return; }
        JsonNode pago = filasPagos.get(tablaPagos.convertRowIndexToModel(fila));
        if (!"CONFIRMADO".equals(pago.path("estado").asText())) { aviso("El pago ya está anulado."); return; }
        if (JOptionPane.showConfirmDialog(this, "¿Anular el pago de " + pago.path("importe").asText() + "?", "Anular pago",
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        ejecutar(() -> { cliente.anularPago(token.get(), pago.path("referencia").asText()); return true; }, ok -> {
            aviso("Pago anulado.");
            cargarPagos();
            alCambiarSaldo.run();
        });
    }

    private void cargarPagos() {
        ejecutar(() -> cliente.pagos(token.get()), lista -> {
            pagos.setRowCount(0);
            filasPagos.clear();
            for (JsonNode p : lista) {
                filasPagos.add(p);
                pagos.addRow(new Object[]{p.path("fechaPago").asText().replace('T', ' ').substring(0, Math.min(16, p.path("fechaPago").asText().length())),
                        p.path("comercio").path("nombre").asText(), p.path("numeroCuenta").asText(),
                        p.path("importe").decimalValue().setScale(2, java.math.RoundingMode.HALF_UP) + " " + p.path("moneda").asText(),
                        p.path("estado").asText()});
            }
        });
    }

    private void cargarAgencias() {
        double[] yo = ubicacion();
        ejecutar(() -> cliente.agencias(token.get()), lista -> {
            filasAgencias.clear();
            lista.forEach(filasAgencias::add);
            filasAgencias.sort(Comparator.comparingDouble(a -> km(yo, a)));
            agencias.setRowCount(0);
            for (JsonNode a : filasAgencias)
                agencias.addRow(new Object[]{String.format(Locale.ROOT, "%.1f", km(yo, a)), a.path("nombre").asText(),
                        a.path("direccion").asText(), a.path("ciudad").asText()});
        });
    }

    private void abrirRuta() {
        if (filasAgencias.isEmpty()) return;
        int fila = Math.max(tablaAgencias.getSelectedRow(), 0);
        JsonNode a = filasAgencias.get(tablaAgencias.convertRowIndexToModel(fila));
        double[] yo = ubicacion();
        try {
            Desktop.getDesktop().browse(URI.create(String.format(Locale.ROOT,
                    "https://www.openstreetmap.org/directions?engine=fossgis_osrm_car&route=%s,%s;%s,%s",
                    yo[0], yo[1], a.path("latitud").asDouble(), a.path("longitud").asDouble())));
        } catch (Exception e) {
            aviso("No se pudo abrir el navegador: " + e.getMessage());
        }
    }

    private double[] ubicacion() {
        String[] partes = ubicacion.getText().split(",");
        try {
            double lat = Double.parseDouble(partes[0].strip()), lon = Double.parseDouble(partes[1].strip());
            if (Math.abs(lat) <= 90 && Math.abs(lon) <= 180) return new double[]{lat, lon};
        } catch (RuntimeException ignorada) {
            // Valor inválido: se vuelve a la ESPE.
        }
        ubicacion.setText(LAT_ESPE + ", " + LON_ESPE);
        return new double[]{LAT_ESPE, LON_ESPE};
    }

    private static double km(double[] yo, JsonNode a) {
        return ClienteEurekaRest.distanciaKm(yo[0], yo[1], a.path("latitud").asDouble(), a.path("longitud").asDouble());
    }

    private BigDecimal importe(JTextField campo) {
        try {
            BigDecimal v = new BigDecimal(campo.getText().strip().replace(',', '.'));
            if (v.signum() > 0 && v.scale() <= 2) return v;
        } catch (NumberFormatException ignorada) {
            // Se informa abajo.
        }
        aviso("Ingrese un importe positivo con hasta 2 decimales.");
        return null;
    }

    private void aviso(String mensaje) { estado.setText(mensaje); }

    private interface Llamada<T> { T ejecutar() throws Exception; }

    private <T> void ejecutar(Llamada<T> llamada, Consumer<T> respuesta) {
        new SwingWorker<T, Void>() {
            @Override protected T doInBackground() throws Exception { return llamada.ejecutar(); }
            @Override protected void done() {
                try { respuesta.accept(get()); }
                catch (InterruptedException e) { Thread.currentThread().interrupt(); aviso("Solicitud interrumpida."); }
                catch (ExecutionException e) { aviso("No se pudo completar la operación: " + e.getCause().getMessage()); }
            }
        }.execute();
    }

    private static JPanel formulario() {
        JPanel p = new JPanel(new GridLayout(0, 1, 0, 6));
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDE, 1, true),
                BorderFactory.createEmptyBorder(18, 18, 18, 18)));
        return p;
    }

    private static JPanel envolver(JPanel contenido) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(FONDO);
        p.add(contenido, BorderLayout.NORTH);
        return p;
    }

    private static JLabel titulo(String texto) {
        JLabel l = new JLabel(texto);
        l.setForeground(PRIMARIO);
        l.setFont(new Font("Segoe UI", Font.BOLD, 17));
        return l;
    }

    private static JLabel etiqueta(String texto) {
        JLabel l = new JLabel(texto);
        l.setForeground(TEXTO);
        l.setFont(new Font("Segoe UI", Font.BOLD, 12));
        return l;
    }

    private static JLabel pista(String texto) {
        JLabel l = new JLabel("<html>" + texto + "</html>");
        l.setForeground(MUTED);
        l.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        return l;
    }

    private static JButton boton(String texto, boolean primario) {
        JButton b = new JButton(texto);
        b.setFont(new Font("Segoe UI", Font.BOLD, 12));
        b.setFocusPainted(false);
        b.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        if (primario) {
            b.setBackground(PRIMARIO);
            b.setForeground(Color.WHITE);
            b.setOpaque(true);
            b.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(PRIMARIO_OSCURO, 1, true),
                    BorderFactory.createEmptyBorder(8, 14, 8, 14)));
        } else {
            b.setBackground(Color.WHITE);
            b.setForeground(PRIMARIO);
            b.setOpaque(true);
            b.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(BORDE, 1, true),
                    BorderFactory.createEmptyBorder(8, 14, 8, 14)));
        }
        return b;
    }

    private static JTable tabla(DefaultTableModel modelo) {
        JTable tabla = new JTable(modelo);
        tabla.setRowHeight(30);
        tabla.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        tabla.setForeground(TEXTO);
        tabla.setGridColor(BORDE);
        tabla.setShowVerticalLines(false);
        tabla.setShowHorizontalLines(true);
        tabla.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        tabla.getTableHeader().setBackground(new Color(250, 248, 253));
        tabla.getTableHeader().setForeground(MUTED);
        return tabla;
    }

    private static DefaultTableModel modelo(String... columnas) {
        return new DefaultTableModel(columnas, 0) {
            @Override public boolean isCellEditable(int fila, int columna) { return false; }
        };
    }

    private static String escapar(String texto) {
        return texto.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
