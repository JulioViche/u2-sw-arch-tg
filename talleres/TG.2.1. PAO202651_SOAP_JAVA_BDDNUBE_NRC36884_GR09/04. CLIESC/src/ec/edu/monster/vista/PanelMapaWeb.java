package ec.edu.monster.vista;

import java.awt.BorderLayout;
import java.awt.Desktop;
import java.net.URI;
import java.util.concurrent.CompletableFuture;
import javafx.application.Platform;
import javafx.concurrent.Worker;
import javafx.embed.swing.JFXPanel;
import javafx.scene.Scene;
import javafx.scene.web.WebEngine;
import javafx.scene.web.WebView;
import javax.swing.JPanel;
import netscape.javascript.JSObject;

/** Navegador embebido (WebView de JavaFX) donde corre la página del mapa, igual que el WebView del móvil. */
final class PanelMapaWeb extends JPanel {
    private final JFXPanel fx;
    // JavaFX solo guarda una referencia débil al objeto expuesto a la página: este campo lo mantiene vivo.
    private final Enlaces enlaces = new Enlaces();
    private WebEngine motor;

    PanelMapaWeb() {
        super(new BorderLayout());
        fx = new JFXPanel(); // arranca JavaFX
        Platform.setImplicitExit(false); // ocultar la tarjeta del mapa no debe apagar JavaFX
        add(fx, BorderLayout.CENTER);
        Platform.runLater(() -> {
            WebView web = new WebView();
            motor = web.getEngine();
            motor.setCreatePopupHandler(configuracion -> null); // nada abre ventanas sobre el mapa
            motor.getLoadWorker().stateProperty().addListener((propiedad, antes, estado) -> {
                if (estado == Worker.State.SUCCEEDED) {
                    ((JSObject) motor.executeScript("window")).setMember("escritorio", enlaces);
                }
            });
            fx.setScene(new Scene(web));
        });
    }

    /** Muestra la página; se puede llamar desde cualquier hilo. */
    void cargar(String html) {
        Platform.runLater(() -> motor.loadContent(html));
    }

    /** Lo llama la página para abrir un enlace externo en el navegador del sistema. */
    public static final class Enlaces {
        public void abrir(String url) {
            URI uri = URI.create(url);
            if (!"https".equalsIgnoreCase(uri.getScheme()) && !"http".equalsIgnoreCase(uri.getScheme())) return;
            CompletableFuture.runAsync(() -> {
                try {
                    Desktop.getDesktop().browse(uri);
                } catch (Exception ignorada) {
                    // Sin navegador predeterminado: el enlace no hace nada, igual que en el móvil.
                }
            });
        }
    }
}
