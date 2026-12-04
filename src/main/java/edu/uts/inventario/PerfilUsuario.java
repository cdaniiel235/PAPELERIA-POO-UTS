package edu.uts.inventario;

import java.awt.Component;
import java.awt.GridLayout;
import javax.swing.*;

class PerfilUsuario {
    static void mostrar(Component padre, String titulo, Usuario usuario) {
        JPanel perfil = new JPanel(new GridLayout(0, 2, 8, 6));
        agregar(perfil, "Nombre", usuario.nombreVisible());
        agregar(perfil, "Usuario", usuario.nombre());
        agregar(perfil, "Rol", usuario.rol().toString());
        agregar(perfil, "Acceso", usuario.puedeEditar() ? "Gestiona el sistema" : "Puede consultar");
        JOptionPane.showMessageDialog(padre, perfil, titulo, JOptionPane.PLAIN_MESSAGE);
    }

    private static void agregar(JPanel panel, String etiqueta, String valor) {
        JLabel texto = new JLabel(etiqueta);
        JTextField campo = new JTextField(valor, 22);
        campo.setEditable(false);
        panel.add(texto);
        panel.add(campo);
        texto.setLabelFor(campo);
    }
}
