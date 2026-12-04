package edu.uts.inventario;

import java.awt.GridLayout;
import javax.swing.*;

public class VistaInicioSesion extends JFrame {
    private final JTextField usuario = new JTextField(16);
    private final JPasswordField clave = new JPasswordField(16);
    private final JButton entrar = new JButton("Ingresar");
    private final JLabel mensaje = new JLabel("Ingresa con una cuenta de práctica.");

    public VistaInicioSesion() {
        super("Papelería · Inicio de sesión");
        JPanel panel = new JPanel(new GridLayout(0, 1, 0, 7));
        panel.setBorder(BorderFactory.createEmptyBorder(16, 24, 16, 24));
        panel.add(new JLabel("Usuario"));
        panel.add(usuario);
        panel.add(new JLabel("Contraseña"));
        panel.add(clave);
        panel.add(entrar);
        panel.add(mensaje);
        add(panel);
        getRootPane().setDefaultButton(entrar);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        pack();
        setLocationRelativeTo(null);
    }

    void alIngresar(Runnable accion) { entrar.addActionListener(e -> accion.run()); }
    String usuario() { return usuario.getText(); }
    char[] clave() { return clave.getPassword(); }
    void mostrarError(String texto) { mensaje.setText(texto); clave.setText(""); clave.requestFocusInWindow(); }
}
