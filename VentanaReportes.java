package edu.uts.inventario;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.nio.file.Path;
import java.nio.file.Files;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

public class VentanaReportes extends JDialog {
    private final List<Producto> productos;
    private final JList<String> categorias = new JList<>(new String[]{"Escolar", "Oficina", "Arte"});
    private final JToggleButton soloBajo = new JToggleButton("Solo stock bajo");
    private final JCheckBox agotados = new JCheckBox("Incluir agotados", true);
    private final JSlider maximo = new JSlider(0, 30, Producto.LIMITE_STOCK_BAJO);
    private final DefaultTableModel celdas = new DefaultTableModel(
            new String[]{"Categoría", "Productos", "Unidades", "Valor COP"}, 0) {
        @Override public boolean isCellEditable(int fila, int columna) { return false; }
    };
    private List<ReporteInventario.Fila> resultado;

    public VentanaReportes(JFrame padre, List<Producto> productos) {
        super(padre, "Reporte por categoría", true);
        this.productos = List.copyOf(productos);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        JToolBar opciones = new JToolBar();
        opciones.setFloatable(false);
        JButton todos = new JButton("Todas las categorías");
        JButton exportar = new JButton("Exportar CSV");
        JButton limite = new JButton("Escribir límite…");
        todos.addActionListener(e -> categorias.clearSelection());
        exportar.addActionListener(e -> exportar());
        limite.addActionListener(e -> pedirLimite());
        opciones.add(todos); opciones.add(exportar); opciones.add(limite);
        opciones.addSeparator(); opciones.add(soloBajo); opciones.add(agotados);
        soloBajo.addActionListener(e -> mostrar()); agotados.addActionListener(e -> mostrar());
        categorias.addListSelectionListener(e -> { if (!e.getValueIsAdjusting()) mostrar(); });
        maximo.setMajorTickSpacing(10); maximo.setMinorTickSpacing(5);
        maximo.setPaintLabels(true); maximo.setPaintTicks(true);
        maximo.addChangeListener(e -> mostrar());
        JPanel etiquetas = new JPanel(new BorderLayout());
        etiquetas.setPreferredSize(new Dimension(130, 100));
        etiquetas.add(new JLabel("  Categorías"), BorderLayout.NORTH);
        etiquetas.add(new JScrollPane(categorias), BorderLayout.CENTER);
        JPanel control = new JPanel(new BorderLayout());
        control.add(new JLabel("  Límite para stock bajo"), BorderLayout.WEST);
        control.add(maximo, BorderLayout.CENTER);
        add(opciones, BorderLayout.NORTH);
        add(etiquetas, BorderLayout.WEST);
        add(new JScrollPane(new JTable(celdas)), BorderLayout.CENTER);
        add(control, BorderLayout.SOUTH);
        mostrar();
        setSize(740, 350);
        setLocationRelativeTo(padre);
    }

    private void mostrar() {
        maximo.setEnabled(soloBajo.isSelected());
        resultado = ReporteInventario.resumir(productos, categorias.getSelectedValuesList(),
                soloBajo.isSelected(), agotados.isSelected(), maximo.getValue());
        NumberFormat cop = NumberFormat.getNumberInstance(Locale.forLanguageTag("es-CO"));
        celdas.setRowCount(0);
        for (ReporteInventario.Fila fila : resultado)
            celdas.addRow(new Object[]{fila.categoria(), fila.productos(), fila.unidades(), cop.format(fila.valor())});
    }

    private void exportar() {
        JFileChooser seleccionar = new JFileChooser();
        seleccionar.setSelectedFile(new java.io.File("inventario.csv"));
        if (seleccionar.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        Path archivo = seleccionar.getSelectedFile().toPath();
        if (!archivo.toString().toLowerCase(Locale.ROOT).endsWith(".csv")) archivo = Path.of(archivo + ".csv");
        if (Files.exists(archivo) && JOptionPane.showConfirmDialog(this, "¿Reemplazar el archivo?",
                "Exportar CSV", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        try {
            ReporteInventario.exportar(archivo, resultado);
            JOptionPane.showMessageDialog(this, "Archivo guardado en " + archivo);
        } catch (java.io.IOException error) {
            JOptionPane.showMessageDialog(this, "No se pudo escribir el archivo.", "Exportar CSV", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void pedirLimite() {
        String texto;
        do {
            texto = JOptionPane.showInputDialog(this, "Límite de stock bajo (0 a 30)", maximo.getValue());
            if (texto == null) return;
            try {
                int valor = Integer.parseInt(texto.strip());
                if (valor >= maximo.getMinimum() && valor <= maximo.getMaximum()) {
                    soloBajo.setSelected(true);
                    maximo.setValue(valor);
                    mostrar();
                    return;
                }
            } catch (NumberFormatException error) {
                // Se vuelve a pedir el dato con el mismo rango indicado.
            }
            JOptionPane.showMessageDialog(this, "Escribe un número entero entre 0 y 30.");
        } while (true);
    }
}
