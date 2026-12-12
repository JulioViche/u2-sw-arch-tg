package ec.edu.monster.vista;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.text.method.PasswordTransformationMethod;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import ec.edu.monster.controlador.EurekaControlador;
import ec.edu.monster.modelo.Cuenta;
import java.util.ArrayList;

public final class LoginActivity extends VistaBaseActivity {
    private final EurekaControlador controlador = new EurekaControlador();
    private EditText usuario;
    private EditText contrasena;
    private Button ingresar;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        encabezado("Banca personal", "Acceso seguro a sus cuentas");
        imagenAcceso(ec.edu.monster.R.drawable.login_hero);
        usuario = campo("Usuario", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PERSON_NAME);
        usuario.setMaxLines(1);
        contrasena = campo("Contraseña", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        CheckBox visibilidad = new CheckBox(this);
        visibilidad.setText("Mostrar contraseña");
        contenedor().addView(visibilidad);
        visibilidad.setOnCheckedChangeListener((boton, mostrar) -> {
            contrasena.setTransformationMethod(mostrar ? null : PasswordTransformationMethod.getInstance());
            contrasena.setSelection(contrasena.length());
        });

        ingresar = accion("Ingresar", this::iniciar);
    }

    private void iniciar() {
        esperar(ingresar);
        controlador.iniciarSesion(usuario.getText().toString(), contrasena.getText().toString(), token -> {
            controlador.traerCuentas(token, cuentas -> {
                listo(ingresar, "Ingresar");
                String[] numeros = cuentas.stream().map(Cuenta::numero).toArray(String[]::new);
                String[] etiquetas = cuentas.stream().map(Cuenta::toString).toArray(String[]::new);
                startActivity(new Intent(this, MenuActivity.class)
                        .putExtra(MenuActivity.USUARIO, usuario.getText().toString().strip())
                        .putExtra(MenuActivity.TOKEN, token)
                        .putExtra(MenuActivity.CUENTAS, numeros)
                        .putExtra(MenuActivity.ETIQUETAS_CUENTAS, etiquetas)
                        .putExtra("listaCuentas", new ArrayList<>(cuentas)));
                finish();
            }, error -> {
                listo(ingresar, "Ingresar");
                mensaje(error);
            });
        }, error -> {
            listo(ingresar, "Ingresar");
            mensaje(error);
            contrasena.setText("");
        });
    }
}
