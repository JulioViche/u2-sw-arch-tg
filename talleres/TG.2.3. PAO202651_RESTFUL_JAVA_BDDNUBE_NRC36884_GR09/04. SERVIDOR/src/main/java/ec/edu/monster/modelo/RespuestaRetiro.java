package ec.edu.monster.modelo;

public class RespuestaRetiro {
    private boolean registrado;

    public RespuestaRetiro() { }
    public RespuestaRetiro(boolean registrado) { this.registrado = registrado; }
    public boolean isRegistrado() { return registrado; }
    public void setRegistrado(boolean registrado) { this.registrado = registrado; }
}
