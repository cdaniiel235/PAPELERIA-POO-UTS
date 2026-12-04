package edu.uts.inventario;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

class VentanaUsuarios extends JDialog {
    private final Usuario administrador;
    private final UsuarioDAO dao = new UsuarioDAO();
    private final JTextField usuario = new JTextField(16);
    private final JTextField nombreVisible = new JTextField(20);
    private final JComboBox<Usuario.Rol> rol = new JComboBox<>(Usuario.Rol.values());
    private final JPasswordField clave = new JPasswordField(16);
    private final JPasswordField repetir = new JPasswordField(16);
    private final JLabel estado = new JLabel(" ");
    private final DefaultTableModel modelo = new DefaultTableModel(new String[]{"Usuario", "Nombre visible", "Rol"}, 0) {
        @Override public boolean isCellEditable(int fila, int columna) { return false; }
    };
    private final JTable tabla = new JTable(modelo);
    private List<Usuario> perfiles = List.of();

    VentanaUsuarios(JFrame padre, Usuario administrador) throws SQLException {
        super(padre, "Administrar usuarios", true);
        this.administrador = administrador;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        JPanel cuerpo = new JPanel(new BorderLayout(0, 10));
        cuerpo.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));

        JPanel formulario = new JPanel(new GridLayout(0, 2, 8, 6));
        formulario.setBorder(BorderFactory.createTitledBorder("Crear una cuenta"));
        agregar(formulario, "Usuario", usuario);
        agregar(formulario, "Nombre visible", nombreVisible);
        agregar(formulario, "Rol", rol);
        agregar(formulario, "Contraseña", clave);
        agregar(formulario, "Repite la contraseña", repetir);
        rol.setSelectedItem(Usuario.Rol.CONSULTA);
        JButton crear = new JButton("Crear usuario");
        crear.addActionListener(e -> crear());
        formulario.add(new JLabel());
        formulario.add(crear);
        cuerpo.add(formulario, BorderLayout.NORTH);

        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setAutoCreateRowSorter(true);
        tabla.setRowHeight(24);
        tabla.getColumnModel().getColumn(1).setPreferredWidth(240);
        cuerpo.add(new JScrollPane(tabla), BorderLayout.CENTER);
        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton perfil = new JButton("Ver perfil");
        perfil.setEnabled(false);
        tabla.getSelectionModel().addListSelectionListener(e -> perfil.setEnabled(tabla.getSelectedRow() >= 0));
        perfil.addActionListener(e -> {
            int fila = tabla.getSelectedRow();
            if (fila >= 0) PerfilUsuario.mostrar(this, "Perfil de usuario", perfiles.get(tabla.convertRowIndexToModel(fila)));
        });
        acciones.add(perfil);
        acciones.add(estado);
        cuerpo.add(acciones, BorderLayout.SOUTH);
        add(cuerpo);
        cargar();
        setSize(690, 474);
        setLocationRelativeTo(padre);
    }

    private void cargar() throws SQLException {
        perfiles = dao.listar(administrador);
        tabla.clearSelection();
        tabla.getSelectionModel().setAnchorSelectionIndex(-1);
        tabla.getSelectionModel().setLeadSelectionIndex(-1);
        modelo.setRowCount(0);
        for (Usuario cuenta : perfiles)
            modelo.addRow(new Object[]{cuenta.nombre(), cuenta.nombreVisible(), cuenta.rol().toString()});
    }

    private void crear() {
        char[] original = clave.getPassword();
        char[] confirmacion = repetir.getPassword();
        try {
            if (!Arrays.equals(original, confirmacion))
                throw new IllegalArgumentException("Las contraseñas no coinciden.");
            dao.crear(administrador, usuario.getText(), nombreVisible.getText(),
                    (Usuario.Rol) rol.getSelectedItem(), original);
        } catch (IllegalArgumentException error) {
            JOptionPane.showMessageDialog(this, error.getMessage(), "Usuarios", JOptionPane.WARNING_MESSAGE);
            return;
        } catch (SQLException error) {
            JOptionPane.showMessageDialog(this, "No se pudo guardar la cuenta.", "Usuarios", JOptionPane.ERROR_MESSAGE);
            return;
        } finally {
            Arrays.fill(original, '\0');
            Arrays.fill(confirmacion, '\0');
            clave.setText("");
            repetir.setText("");
        }
        usuario.setText("");
        nombreVisible.setText("");
        rol.setSelectedItem(Usuario.Rol.CONSULTA);
        estado.setText("Cuenta creada.");
        try { cargar(); }
        catch (SQLException error) { estado.setText("Cuenta creada. Vuelve a abrir la ventana para actualizar la lista."); }
    }

    private static void agregar(JPanel panel, String texto, JComponent campo) {
        JLabel etiqueta = new JLabel(texto);
        etiqueta.setLabelFor(campo);
        panel.add(etiqueta);
        panel.add(campo);
    }
}
