package edu.uts.inventario;

import java.sql.SQLException;
import java.util.Arrays;

public class ControladorSesion {
    private final UsuarioDAO modelo = new UsuarioDAO();
    private final VistaInicioSesion vista = new VistaInicioSesion();

    public ControladorSesion() { vista.alIngresar(this::ingresar); }

    public void abrir() { vista.setVisible(true); }

    private void ingresar() {
        char[] clave = vista.clave();
        try {
            Usuario usuario = modelo.autenticar(vista.usuario(), clave);
            if (usuario == null) {
                vista.mostrarError("Usuario o contraseña incorrectos.");
                return;
            }
            vista.dispose();
            new VentanaPrincipal(usuario).setVisible(true);
        } catch (SQLException error) {
            vista.mostrarError("No se pudo consultar la base.");
        } finally {
            Arrays.fill(clave, '\0');
        }
    }
}
