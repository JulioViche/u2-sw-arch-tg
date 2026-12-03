package ec.edu.monster;

import ec.edu.monster.controlador.ControladorEscritorio;
import ec.edu.monster.servicios.ClienteEurekaRest;
import ec.edu.monster.vista.VistaEureka;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

public final class AplicacionEscritorio {
    private AplicacionEscritorio() { }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            // Si falla el LookAndFeel del sistema, continúa con el predeterminado
        }
        SwingUtilities.invokeLater(() -> new VistaEureka(new ControladorEscritorio(new ClienteEurekaRest())).mostrar());
    }
}
