package edu.uts.inventario;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/** Clase principal: aqui comienza la aplicacion. */
public class Main {
    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            Conexion.iniciarBaseDatos();
            SwingUtilities.invokeLater(() -> new ControladorSesion().abrir());
        } catch (Exception error) {
            JOptionPane.showMessageDialog(null,
                    "No se pudo iniciar el programa: " + error.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
