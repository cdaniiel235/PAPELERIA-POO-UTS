package edu.uts.inventario;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

public class VentanaProveedores extends JDialog {
    private final ProveedorDAO dao = new ProveedorDAO();
    private final JTextField codigo = new JTextField(10);
    private final JTextField nombre = new JTextField(18);
    private final JTextField contacto = new JTextField(18);
    private final DefaultTableModel modelo = new DefaultTableModel(new String[]{"Código", "Nombre", "Contacto"}, 0) {
        @Override public boolean isCellEditable(int fila, int columna) { return false; }
    };
    private final JTable tabla = new JTable(modelo);
    private String seleccionado;

    public VentanaProveedores(JFrame padre, Usuario usuario) {
        super(padre, "Proveedores · JPA", true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        JPanel campos = new JPanel(new GridLayout(2, 3, 8, 4));
        for (String etiqueta : new String[]{"Código", "Nombre", "Contacto"}) campos.add(new JLabel(etiqueta));
        campos.add(codigo); campos.add(nombre); campos.add(contacto);
        JPanel acciones = new JPanel();
        JButton nuevo = new JButton("Limpiar");
        nuevo.addActionListener(e -> limpiar());
        if (usuario.puedeEditar()) {
            agregar(acciones, "Guardar", () -> dao.guardar(formulario()));
            agregar(acciones, "Actualizar", () -> {
                exigirSeleccion(); dao.actualizar(formulario());
            });
            agregar(acciones, "Eliminar", () -> {
                exigirSeleccion();
                if (JOptionPane.showConfirmDialog(this, "¿Eliminar el proveedor?", "Confirmar",
                        JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) dao.eliminar(seleccionado);
            });
            acciones.add(nuevo);
        } else {
            codigo.setEditable(false); nombre.setEditable(false); contacto.setEditable(false);
        }
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.getSelectionModel().addListSelectionListener(e -> {
            int fila = tabla.getSelectedRow();
            if (e.getValueIsAdjusting() || fila < 0) return;
            seleccionado = (String) modelo.getValueAt(fila, 0);
            codigo.setText(seleccionado); codigo.setEditable(false);
            nombre.setText((String) modelo.getValueAt(fila, 1));
            contacto.setText((String) modelo.getValueAt(fila, 2));
        });
        JPanel cuerpo = new JPanel(new BorderLayout(0, 10));
        cuerpo.setBorder(BorderFactory.createEmptyBorder(14, 14, 10, 14));
        cuerpo.add(campos, BorderLayout.NORTH);
        cuerpo.add(new JScrollPane(tabla), BorderLayout.CENTER);
        cuerpo.add(acciones, BorderLayout.SOUTH);
        add(cuerpo);
        try { cargar(); } catch (RuntimeException e) { dao.close(); throw e; }
        setSize(640, 370);
        setLocationRelativeTo(padre);
    }

    @Override public void dispose() {
        try { dao.close(); } finally { super.dispose(); }
    }

    private Proveedor formulario() { return new Proveedor(codigo.getText(), nombre.getText(), contacto.getText()); }
    private void exigirSeleccion() {
        if (seleccionado == null || tabla.getSelectedRow() < 0) throw new IllegalArgumentException("Selecciona un proveedor.");
    }
    private void limpiar() {
        seleccionado = null; tabla.clearSelection(); codigo.setEditable(true);
        codigo.setText(""); nombre.setText(""); contacto.setText("");
    }
    private void cargar() {
        var proveedores = dao.listar();
        modelo.setRowCount(0);
        for (Proveedor p : proveedores)
            modelo.addRow(new Object[]{p.getCodigo(), p.getNombre(), p.getContacto()});
    }
    private void agregar(JPanel panel, String etiqueta, Runnable operacion) {
        JButton boton = new JButton(etiqueta);
        boton.addActionListener(e -> {
            try { operacion.run(); limpiar(); cargar(); }
            catch (IllegalArgumentException error) {
                JOptionPane.showMessageDialog(this, error.getMessage(), "Proveedor", JOptionPane.WARNING_MESSAGE);
            }
            catch (jakarta.persistence.PersistenceException error) {
                JOptionPane.showMessageDialog(this, "No se pudo guardar o consultar el proveedor.", "Proveedor", JOptionPane.ERROR_MESSAGE);
            }
        });
        panel.add(boton);
    }
}
