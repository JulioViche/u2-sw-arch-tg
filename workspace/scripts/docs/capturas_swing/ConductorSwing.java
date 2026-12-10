import java.awt.Component;
import java.awt.Container;
import java.awt.EventQueue;
import java.awt.Window;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import javax.imageio.ImageIO;
import javax.swing.AbstractButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPasswordField;
import javax.swing.SwingUtilities;
import javax.swing.text.JTextComponent;

/**
 * Conduce un cliente Swing dentro de la misma JVM (sin teclado ni ratón) y captura su ventana con Robot.
 * Uso: java -cp <clases de la app>;<este directorio> ConductorSwing <clase main> <pasos.txt> <carpeta de salida>
 * Pasos (uno por línea): fill <n> <texto> | click <texto visible> | select <n> <índice> | scroll <texto> | size <ancho> <alto> | wait <ms> | shot <nombre> | dump
 * <n> es el orden del campo de texto (o combo) visible en la ventana activa, contando desde 0.
 */
public final class ConductorSwing {
    public static void main(String[] args) throws Exception {
        Class.forName(args[0]).getMethod("main", String[].class).invoke(null, (Object) new String[0]);
        Path salida = Path.of(args[2]);
        Files.createDirectories(salida);
        Thread.sleep(2500);
        for (String linea : Files.readAllLines(Path.of(args[1]), StandardCharsets.UTF_8)) {
            linea = linea.strip();
            if (linea.isEmpty() || linea.startsWith("#")) continue;
            String[] p = linea.split(" ", 3);
            System.out.println("> " + linea);
            switch (p[0]) {
                case "wait" -> Thread.sleep(Long.parseLong(p[1]));
                case "size" -> enEdt(() -> {
                    Window w = principal();
                    w.setSize(Integer.parseInt(p[1]), Integer.parseInt(p[2]));
                    w.setLocationRelativeTo(null);
                    w.validate();
                });
                case "fill" -> enEdt(() -> {
                    JTextComponent campo = (JTextComponent) buscar(activa(), JTextComponent.class).get(Integer.parseInt(p[1]));
                    campo.setText(p.length > 2 ? p[2] : "");
                });
                case "select" -> enEdt(() -> ((JComboBox<?>) buscar(activa(), JComboBox.class).get(Integer.parseInt(p[1])))
                        .setSelectedIndex(Integer.parseInt(p[2])));
                case "click" -> {
                    String texto = linea.substring(6);
                    SwingUtilities.invokeLater(() -> pulsar(activa(), texto)); // sin esperar: el clic puede abrir un diálogo modal
                    Thread.sleep(1500);
                }
                case "shot" -> {
                    // Captura real de pantalla del marco principal: incluye barra de título y cualquier diálogo encima.
                    AtomicReference<java.awt.Rectangle> zona = new AtomicReference<>();
                    enEdt(() -> {
                        Window w = principal();
                        w.toFront();
                        java.awt.Rectangle r = w.getBounds(); // Windows 11 deja 7 px de borde invisible a los lados y abajo.
                        zona.set(new java.awt.Rectangle(r.x + 7, r.y, r.width - 14, r.height - 7));
                    });
                    Thread.sleep(900);
                    ImageIO.write(new java.awt.Robot().createScreenCapture(zona.get()), "png", salida.resolve(p[1] + ".png").toFile());
                }
                case "scroll" -> {
                    String buscado = linea.substring(7);
                    enEdt(() -> {
                    for (Component c : todos(principal())) {
                        String t = texto(c);
                        if (t != null && t.contains(buscado) && c instanceof javax.swing.JComponent j) {
                            j.scrollRectToVisible(new java.awt.Rectangle(0, 0, j.getWidth(), 600));
                            return;
                        }
                    }
                    throw new IllegalArgumentException("No se encontró: " + buscado);
                    });
                }
                case "dump" -> enEdt(() -> volcar(activa(), 0));
                default -> throw new IllegalArgumentException("Paso desconocido: " + linea);
            }
        }
        System.exit(0);
    }

    private static Window activa() {
        Window ultima = null;
        for (Window w : Window.getWindows()) if (w.isShowing()) ultima = w;
        if (ultima == null) throw new IllegalStateException("No hay ventanas visibles");
        return ultima;
    }

    private static Window principal() {
        Window mayor = null;
        for (Window w : Window.getWindows())
            if (w.isShowing() && (mayor == null || w.getWidth() * w.getHeight() > mayor.getWidth() * mayor.getHeight())) mayor = w;
        return mayor;
    }

    private static <T> List<Component> buscar(Container raiz, Class<T> tipo) {
        List<Component> out = new ArrayList<>();
        for (Component c : raiz.getComponents()) {
            if (!c.isShowing()) continue;
            if (tipo.isInstance(c) && (!(c instanceof JTextComponent t) || t.isEditable() || c instanceof JPasswordField)) out.add(c);
            if (c instanceof Container k) out.addAll(buscar(k, tipo));
        }
        return out;
    }

    private static String texto(Component c) {
        if (c instanceof AbstractButton b) return b.getText();
        if (c instanceof JLabel l) return l.getText();
        return null;
    }

    private static void pulsar(Container raiz, String buscado) {
        for (Component c : todos(raiz)) {
            String t = texto(c);
            if (t == null || !t.replaceAll("<[^>]*>", "").contains(buscado)) continue;
            if (c instanceof AbstractButton b) { b.doClick(); return; }
            // Tarjetas o etiquetas clicables: el primer ancestro con oyentes de ratón recibe el clic.
            for (Component x = c; x != null; x = x.getParent()) {
                if (x.getMouseListeners().length > 0) {
                    long ahora = System.currentTimeMillis();
                    for (int id : new int[] {MouseEvent.MOUSE_PRESSED, MouseEvent.MOUSE_RELEASED, MouseEvent.MOUSE_CLICKED})
                        x.dispatchEvent(new MouseEvent(x, id, ahora, 0, 5, 5, 1, false, MouseEvent.BUTTON1));
                    return;
                }
            }
        }
        throw new IllegalArgumentException("No se encontró un control con el texto: " + buscado);
    }

    private static List<Component> todos(Container raiz) {
        List<Component> out = new ArrayList<>();
        for (Component c : raiz.getComponents()) {
            if (!c.isShowing()) continue;
            out.add(c);
            if (c instanceof Container k) out.addAll(todos(k));
        }
        return out;
    }

    private static void volcar(Container raiz, int nivel) {
        for (Component c : raiz.getComponents()) {
            if (!c.isShowing()) continue;
            String t = texto(c);
            if (t != null || c instanceof JTextComponent || c instanceof JComboBox)
                System.out.println("  ".repeat(nivel) + c.getClass().getSimpleName() + " [" + (t == null ? "" : t.replaceAll("<[^>]*>", "")) + "]"
                        + (c.getMouseListeners().length > 0 ? " (clic)" : ""));
            if (c instanceof Container k) volcar(k, nivel + 1);
        }
    }

    private static void enEdt(Runnable r) throws Exception {
        SwingUtilities.invokeAndWait(r);
    }
}
