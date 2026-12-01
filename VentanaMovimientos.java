package edu.uts.inventario;

import java.awt.BorderLayout;
import java.sql.SQLException;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

public class VentanaMovimientos extends JDialog {
    private final MovimientoDAO dao = new MovimientoDAO();
    private final ProductoDAO productos = new ProductoDAO();
    private final JComboBox<Producto> elegir = new JComboBox<>();
    private final JRadioButton entrada = new JRadioButton("Entrada", true);
    private final JSpinner unidades = new JSpinner(new SpinnerNumberModel(1, 1, Integer.MAX_VALUE, 1));
    private final JTextArea nota = new JTextArea(3, 22);
    private final DefaultTableModel historial = new DefaultTableModel(
            new String[]{"Fecha local", "Producto", "Tipo", "Unidades", "Saldo", "Usuario", "Nota"}, 0) {
        @Override public boolean isCellEditable(int fila, int columna) { return false; }
    };

    public VentanaMovimientos(JFrame padre, Usuario usuario) throws SQLException {
        super(padre, "Movimientos de inventario", true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        JPanel campos = new JPanel();
        JRadioButton salida = new JRadioButton("Salida");
        ButtonGroup grupo = new ButtonGroup();
        grupo.add(entrada); grupo.add(salida);
        nota.setLineWrap(true); nota.setWrapStyleWord(true);
        campos.add(elegir); campos.add(entrada); campos.add(salida);
        campos.add(new JLabel("Unidades")); campos.add(unidades);
        campos.add(new JLabel("Nota")); campos.add(new JScrollPane(nota));
        JButton guardar = new JButton("Registrar");
        guardar.addActionListener(e -> registrar(usuario));
        campos.add(guardar);
        if (usuario.puedeEditar()) add(campos, BorderLayout.NORTH);
        else add(new JLabel("  Historial de movimientos · modo consulta"), BorderLayout.NORTH);
        JScrollPane tabla = new JScrollPane(new JTable(historial));
        add(tabla, BorderLayout.CENTER);
        actualizarVista();
        setSize(980, 470);
        setLocationRelativeTo(padre);
    }

    private void registrar(Usuario usuario) {
        try {
            unidades.commitEdit();
            Producto producto = (Producto) elegir.getSelectedItem();
            int cantidad = (Integer) unidades.getValue();
            MovimientoStock movimiento = entrada.isSelected()
                    ? new EntradaStock(producto, cantidad, nota.getText())
                    : new SalidaStock(producto, cantidad, nota.getText());
            int saldo = dao.registrar(movimiento, usuario);
            nota.setText(""); unidades.setValue(1);
            actualizarVista();
            JOptionPane.showMessageDialog(this, "Movimiento guardado. Saldo: " + saldo);
        } catch (java.text.ParseException error) {
            JOptionPane.showMessageDialog(this, "Escribe una cantidad entera positiva.");
        } catch (SQLException | IllegalArgumentException error) {
            JOptionPane.showMessageDialog(this, error.getMessage(), "Movimiento", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void actualizarVista() throws SQLException {
        Producto anterior = (Producto) elegir.getSelectedItem();
        var opciones = productos.listar();
        var registros = dao.listar();
        elegir.removeAllItems();
        for (Producto p : opciones) {
            elegir.addItem(p);
            if (anterior != null && p.getId() == anterior.getId()) elegir.setSelectedItem(p);
        }
        historial.setRowCount(0);
        for (MovimientoDAO.Registro r : registros)
            historial.addRow(new Object[]{r.fecha(), r.producto(), r.tipo(), r.cantidad(), r.saldo(), r.usuario(), r.nota()});
    }
}
