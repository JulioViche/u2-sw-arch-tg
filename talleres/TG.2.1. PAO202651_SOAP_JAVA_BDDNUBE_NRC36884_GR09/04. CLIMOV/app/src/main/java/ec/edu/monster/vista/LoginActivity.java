package ec.edu.monster.vista;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.text.method.PasswordTransformationMethod;
import android.widget.Button;
import android.widget.EditText;
import ec.edu.monster.controlador.EurekaControlador;
import ec.edu.monster.modelo.Cuenta;
import java.util.ArrayList;

public final class LoginActivity extends VistaBaseActivity {
    private final EurekaControlador controlador = new EurekaControlador();
    private EditText usuario;
    private EditText contrasena;
    private Button ingresar;
    private Button visibilidad;
    private android.widget.TextView aviso;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        encabezado("Banca Móvil", "Inicie sesión para continuar");
        abrirTarjeta();
        imagenAcceso(ec.edu.monster.R.drawable.login_hero);
        usuario = campo("Usuario", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PERSON_NAME);
        usuario.setHint("Ingrese su usuario");
        contrasena = campo("Contraseña", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        contrasena.setHint("Ingrese su contraseña");
        visibilidad = botonSecundario("Mostrar contraseña", () -> cambiarVisibilidad(
                contrasena.getTransformationMethod() instanceof PasswordTransformationMethod));
        ingresar = accion("Iniciar sesión", this::iniciar);
        aviso = salida();
        cerrarTarjeta();
    }

    private void cambiarVisibilidad(boolean mostrar) {
        contrasena.setTransformationMethod(mostrar ? null : PasswordTransformationMethod.getInstance());
        contrasena.setSelection(contrasena.length());
        visibilidad.setText(mostrar ? "Ocultar contraseña" : "Mostrar contraseña");
    }

    private void iniciar() {
        if (usuario.getText().toString().isBlank()) { error(aviso, "Ingrese su usuario."); return; }
        if (contrasena.getText().toString().isEmpty()) { error(aviso, "Ingrese su contraseña."); return; }
        info(aviso, "Verificando conexión con el servidor…");
        esperar(ingresar);
        controlador.iniciarSesion(usuario.getText().toString(), contrasena.getText().toString(), token -> {
            controlador.traerCuentas(token, cuentas -> {
                listo(ingresar, "Iniciar sesión");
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
                listo(ingresar, "Iniciar sesión");
                error(aviso, error);
            });
        }, error -> {
            listo(ingresar, "Iniciar sesión");
            error(aviso, error);
            contrasena.setText("");
            cambiarVisibilidad(false);
        });
    }
}
