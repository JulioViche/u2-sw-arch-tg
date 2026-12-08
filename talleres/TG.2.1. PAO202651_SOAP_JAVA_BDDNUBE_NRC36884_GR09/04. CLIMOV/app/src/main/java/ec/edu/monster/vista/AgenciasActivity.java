package ec.edu.monster.vista;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import ec.edu.monster.controlador.EurekaControlador;
import ec.edu.monster.modelo.Agencia;

public final class AgenciasActivity extends VistaBaseActivity {
    private final EurekaControlador controlador = new EurekaControlador();
    private String token;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        token = getIntent().getStringExtra(MenuActivity.TOKEN);

        encabezado("Agencias EurekaBank", "Toque una agencia para abrir la ruta en mapas.");
        botonSecundario("Volver al menú", this::finish);

        controlador.listarAgencias(token, agencias -> {
            for (Agencia a : agencias) {
                accion(a.nombre() + " (" + a.ciudad() + ")\n" + a.direccion() + " · " + a.horario(), () -> {
                    Uri uri = Uri.parse("https://www.openstreetmap.org/directions?to="
                            + a.latitud() + "%2C" + a.longitud());
                    startActivity(new Intent(Intent.ACTION_VIEW, uri));
                });
            }
        }, this::mensaje);
    }
}
