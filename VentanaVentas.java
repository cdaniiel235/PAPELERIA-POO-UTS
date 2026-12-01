package edu.uts.inventario;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.sql.SQLException;
import java.text.ParseException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

public class VentanaVentas extends JDialog {
    private final Usuario usuario;
    private final VentaDAO ventas = new VentaDAO();
    private final ProductoDAO productos = new ProductoDAO();
    private List<Producto> catalogo = List.of();
    private List<Venta> historial = List.of();
    private final Map<Integer, DetalleVenta> carrito = new LinkedHashMap<>();
    private final DefaultTableModel modeloCatalogo = modelo("Producto", "Disponible", "Precio COP");
    private final DefaultTableModel modeloCarrito = modelo("Producto", "Cantidad", "Precio COP", "Subtotal");
    private final DefaultTableModel modeloHistorial = modelo("Venta", "Fecha local", "Cliente", "Vendedor", "Medio", "Total COP", "Estado");
    private final DefaultTableModel modeloDetalle = modelo("Producto", "Cantidad", "Precio registrado", "Subtotal");
    private final JTable tablaCatalogo = tabla(modeloCatalogo);
    private final JTable tablaCarrito = tabla(modeloCarrito);
    private final JTable tablaHistorial = tabla(modeloHistorial);
    private final JTextField buscar = new JTextField(18);
    private final JSpinner cantidad = new JSpinner(new SpinnerNumberModel(1, 1, Integer.MAX_VALUE, 1));
    private final JLabel total = new JLabel("Total: $ 0");
    private final JButton confirmar = new JButton("Continuar al cobro");
    private final JTextField buscarVenta = new JTextField(18);
    private final JLabel resumenCobro = new JLabel(" ");
    private final JTabbedPane pestanas = new JTabbedPane();

    public VentanaVentas(JFrame padre, Usuario usuario) throws SQLException {
        super(padre, "Ventas de mostrador", true);
        this.usuario = usuario;
        tablaCatalogo.getColumnModel().getColumn(0).setPreferredWidth(190);
        tablaCarrito.getColumnModel().getColumn(0).setPreferredWidth(195);
        tablaHistorial.getColumnModel().getColumn(1).setPreferredWidth(160);
        tablaHistorial.getColumnModel().getColumn(2).setPreferredWidth(165);
        if (usuario.puedeEditar()) {
            pestanas.addTab("Nueva venta", crearCarrito());
            cargarCatalogo();
        }
        pestanas.addTab("Historial", crearHistorial());
        PanelResumenVentas resumenVentas = new PanelResumenVentas();
        pestanas.addTab("Resumen de ventas", resumenVentas);
        cargarHistorial(null);
        pestanas.addChangeListener(e -> {
            int seleccion = pestanas.getSelectedIndex();
            if (seleccion < 0) return;
            if (pestanas.getComponentAt(seleccion) == resumenVentas) {
                resumenVentas.actualizar();
            } else if ("Historial".equals(pestanas.getTitleAt(seleccion))) {
                try { cargarHistorial(null); }
                catch (SQLException error) { avisar("No se pudo consultar el historial."); }
            }
        });
        add(pestanas);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) {
                if (carrito.isEmpty() || JOptionPane.showConfirmDialog(VentanaVentas.this,
                        "¿Cerrar y descartar el carrito?", "Ventas", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION)
                    dispose();
            }
        });
        setSize(1000, 540);
        setLocationRelativeTo(padre);
    }

    private JPanel crearCarrito() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        JPanel catalogoPanel = new JPanel(new BorderLayout(0, 6));
        catalogoPanel.setMinimumSize(new Dimension(330, 150));
        JPanel filtro = new JPanel(new FlowLayout(FlowLayout.LEFT));
        filtro.add(new JLabel("Buscar producto"));
        filtro.add(buscar);
        catalogoPanel.add(filtro, BorderLayout.NORTH);
        catalogoPanel.add(new JScrollPane(tablaCatalogo), BorderLayout.CENTER);
        JPanel agregar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        ((JSpinner.DefaultEditor) cantidad.getEditor()).getTextField().setColumns(5);
        agregar.add(new JLabel("Unidades"));
        agregar.add(cantidad);
        agregar.add(boton("Agregar al carrito", this::agregar));
        catalogoPanel.add(agregar, BorderLayout.SOUTH);

        TableRowSorter<DefaultTableModel> ordenador = new TableRowSorter<>(modeloCatalogo);
        tablaCatalogo.setRowSorter(ordenador);
        buscar.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { filtrar(); }
            @Override public void removeUpdate(DocumentEvent e) { filtrar(); }
            @Override public void changedUpdate(DocumentEvent e) { filtrar(); }
            private void filtrar() {
                ordenador.setRowFilter(RowFilter.regexFilter("(?iu)" + Pattern.quote(buscar.getText().strip()), 0));
            }
        });

        JPanel cesta = new JPanel(new BorderLayout(0, 6));
        cesta.setMinimumSize(new Dimension(390, 150));
        cesta.setBorder(BorderFactory.createTitledBorder("Carrito"));
        cesta.add(new JScrollPane(tablaCarrito), BorderLayout.CENTER);
        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.LEFT));
        acciones.add(boton("Cambiar cantidad", this::cambiarCantidad));
        acciones.add(boton("Quitar", this::quitar));
        cesta.add(acciones, BorderLayout.SOUTH);
        JSplitPane dividir = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, catalogoPanel, cesta);
        dividir.setResizeWeight(0.45);
        panel.add(dividir, BorderLayout.CENTER);

        JPanel pie = new JPanel(new FlowLayout(FlowLayout.RIGHT, 16, 4));
        total.setFont(total.getFont().deriveFont(java.awt.Font.BOLD, 16f));
        confirmar.setEnabled(false);
        confirmar.addActionListener(e -> confirmar());
        pie.add(total);
        pie.add(confirmar);
        panel.add(pie, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel crearHistorial() {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        JPanel cabecera = new JPanel(new FlowLayout(FlowLayout.LEFT));
        cabecera.add(new JLabel("Buscar por número o cliente"));
        cabecera.add(buscarVenta);
        JButton comprobante = boton("Ver comprobante", this::verComprobante);
        comprobante.setEnabled(false);
        cabecera.add(comprobante);
        JButton verCliente = boton("Datos del cliente", this::verCliente);
        verCliente.setEnabled(false);
        if (usuario.puedeEditar()) cabecera.add(verCliente);
        JButton anular = boton("Anular venta", this::anular);
        anular.setEnabled(false);
        if (usuario.puedeEditar()) cabecera.add(anular);
        panel.add(cabecera, BorderLayout.NORTH);
        JTable tablaDetalle = tabla(modeloDetalle);
        tablaDetalle.getColumnModel().getColumn(0).setPreferredWidth(220);
        JSplitPane dividir = new JSplitPane(JSplitPane.VERTICAL_SPLIT, new JScrollPane(tablaHistorial),
                new JScrollPane(tablaDetalle));
        dividir.setResizeWeight(0.55);
        panel.add(dividir, BorderLayout.CENTER);
        panel.add(resumenCobro, BorderLayout.SOUTH);
        TableRowSorter<DefaultTableModel> ordenador = new TableRowSorter<>(modeloHistorial);
        tablaHistorial.setRowSorter(ordenador);
        buscarVenta.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { filtrar(); }
            @Override public void removeUpdate(DocumentEvent e) { filtrar(); }
            @Override public void changedUpdate(DocumentEvent e) { filtrar(); }
            private void filtrar() {
                ordenador.setRowFilter(RowFilter.regexFilter("(?iu)" + Pattern.quote(buscarVenta.getText().strip()), 0, 2));
            }
        });
        tablaHistorial.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) return;
            modeloDetalle.setRowCount(0);
            Venta venta = ventaSeleccionada();
            comprobante.setEnabled(venta != null);
            verCliente.setEnabled(venta != null && venta.cobro() != null && !venta.cobro().cliente().nombre().isEmpty());
            anular.setEnabled(venta != null && venta.anulacion() == null);
            resumenCobro.setText(" ");
            resumenCobro.setToolTipText(null);
            if (venta == null) return;
            try {
                for (DetalleVenta detalle : ventas.detalles(venta.id()))
                    agregarFila(modeloDetalle, detalle);
                CobroVenta cobro = venta.cobro();
                if (venta.anulacion() != null) {
                    AnulacionVenta anulacion = venta.anulacion();
                    String texto = "Anulada por " + anulacion.usuario() + " el " + anulacion.fecha() + " · " + anulacion.motivo();
                    resumenCobro.setText(texto.length() > 105 ? texto.substring(0, 102) + "…" : texto);
                    resumenCobro.setToolTipText(texto);
                } else if (cobro != null) resumenCobro.setText("Subtotal: " + Venta.formatoCop(cobro.subtotalCentavos())
                        + "    Descuento (" + cobro.porcentaje() + "): " + Venta.formatoCop(cobro.descuentoCentavos())
                        + "    Total: " + Venta.formatoCop(venta.totalCentavos())
                        + (cobro.medio() == MedioPago.EFECTIVO ? "    Cambio: " + Venta.formatoCop(cobro.cambioCentavos()) : ""));
            } catch (SQLException error) { avisar("No se pudo consultar el detalle de la venta."); }
        });
        return panel;
    }

    private void anular() {
        Venta venta = ventaSeleccionada();
        if (venta == null || venta.anulacion() != null) return;
        String motivo = JOptionPane.showInputDialog(this, "Motivo de anulación de la venta #" + venta.id());
        if (motivo == null) return;
        int respuesta = JOptionPane.showConfirmDialog(this,
                "¿Anular la venta #" + venta.id() + " y devolver sus unidades al inventario?\n"
                        + "El dinero se devuelve por el medio de pago original, fuera del programa.",
                "Anular venta", JOptionPane.YES_NO_OPTION);
        if (respuesta != JOptionPane.YES_OPTION) return;
        try {
            ventas.anular(venta.id(), usuario, motivo);
        } catch (IllegalArgumentException error) {
            avisar(error.getMessage());
            return;
        } catch (SQLException error) {
            avisar("No se pudo anular la venta. El inventario conserva su estado anterior.");
            return;
        }
        try {
            cargarCatalogo();
            cargarHistorial(venta.id());
        } catch (SQLException error) {
            avisar("La venta quedó anulada. Vuelve a abrir Ventas para actualizar la lista.");
        }
    }

    private void verCliente() {
        Venta venta = ventaSeleccionada();
        if (!usuario.puedeEditar() || venta == null || venta.cobro() == null) return;
        ClienteVenta cliente = venta.cobro().cliente();
        JTextArea datos = new JTextArea("Nombre: " + cliente.nombreVisible() + "\nDocumento: " + cliente.documento()
                + "\nTeléfono: " + cliente.telefono() + "\nCorreo: " + cliente.correo(), 5, 42);
        datos.setEditable(false);
        JOptionPane.showMessageDialog(this, new JScrollPane(datos), "Datos del cliente", JOptionPane.PLAIN_MESSAGE);
    }

    private Venta ventaSeleccionada() {
        int visible = tablaHistorial.getSelectedRow();
        if (visible < 0) return null;
        int fila = tablaHistorial.convertRowIndexToModel(visible);
        return fila < historial.size() ? historial.get(fila) : null;
    }

    private void verComprobante() {
        Venta venta = ventaSeleccionada();
        if (venta == null) return;
        try {
            String texto = ComprobanteVenta.generar(venta, ventas.detalles(venta.id()));
            JTextArea vista = new JTextArea(texto, 18, 55);
            vista.setEditable(false);
            vista.setCaretPosition(0);
            int opcion = JOptionPane.showOptionDialog(this, new JScrollPane(vista), "Comprobante de venta",
                    JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null,
                    new String[]{"Cerrar", "Guardar TXT"}, "Cerrar");
            if (opcion != 1) return;
            JFileChooser selector = new JFileChooser();
            selector.setSelectedFile(new java.io.File("venta-" + venta.id() + ".txt"));
            if (selector.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
            Path destino = selector.getSelectedFile().toPath();
            if (Files.exists(destino) && JOptionPane.showConfirmDialog(this, "¿Reemplazar el archivo?",
                    "Guardar comprobante", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
            Files.writeString(destino, texto);
        } catch (SQLException | IOException error) {
            avisar("No se pudo consultar o guardar el comprobante.");
        }
    }

    private void cargarCatalogo() throws SQLException {
        catalogo = productos.listar();
        tablaCatalogo.clearSelection();
        modeloCatalogo.setRowCount(0);
        for (Producto p : catalogo)
            modeloCatalogo.addRow(new Object[]{p.getNombre(), p.getCantidad(),
                    Venta.formatoCop(DetalleVenta.aCentavos(p.getPrecio()))});
    }

    private void agregar() {
        try {
            int fila = tablaCatalogo.getSelectedRow();
            if (fila == -1) throw new IllegalArgumentException("Selecciona un producto del catálogo.");
            cantidad.commitEdit();
            Producto p = catalogo.get(tablaCatalogo.convertRowIndexToModel(fila));
            DetalleVenta anterior = carrito.get(p.getId());
            long solicitadas = (long) (Integer) cantidad.getValue() + (anterior == null ? 0 : anterior.cantidad());
            if (solicitadas > p.getCantidad()) throw new IllegalArgumentException("Solo quedan " + p.getCantidad() + " unidades.");
            if (anterior != null && (anterior.precioCentavos() != DetalleVenta.aCentavos(p.getPrecio())
                    || !anterior.producto().equals(p.getNombre())))
                throw new IllegalArgumentException("El catálogo cambió. Quita ese producto y agrégalo de nuevo.");
            poner(DetalleVenta.delProducto(p, (int) solicitadas));
            cantidad.setValue(1);
        } catch (ParseException error) { avisar("Escribe una cantidad entera positiva."); }
        catch (IllegalArgumentException error) { avisar(error.getMessage()); }
    }

    private void cambiarCantidad() {
        DetalleVenta linea = lineaSeleccionada();
        if (linea == null) return;
        String respuesta = JOptionPane.showInputDialog(this, "Nueva cantidad", linea.cantidad());
        if (respuesta == null) return;
        try {
            int unidades = Integer.parseInt(respuesta.strip());
            if (unidades < 1) throw new NumberFormatException();
            Producto p = catalogo.stream().filter(producto -> producto.getId() == linea.productoId())
                    .findFirst().orElseThrow(() -> new IllegalArgumentException("El producto ya no está disponible."));
            if (unidades > p.getCantidad()) throw new IllegalArgumentException("Solo quedan " + p.getCantidad() + " unidades.");
            poner(new DetalleVenta(linea.productoId(), linea.producto(), unidades, linea.precioCentavos()));
        } catch (NumberFormatException error) { avisar("Escribe una cantidad entera positiva."); }
        catch (IllegalArgumentException error) { avisar(error.getMessage()); }
    }

    private void poner(DetalleVenta linea) {
        Map<Integer, DetalleVenta> nuevo = new LinkedHashMap<>(carrito);
        nuevo.put(linea.productoId(), linea);
        DetalleVenta.total(nuevo.values()); // Verifica que el nuevo total quepa antes de modificar el carrito.
        carrito.put(linea.productoId(), linea);
        mostrarCarrito();
    }

    private DetalleVenta lineaSeleccionada() {
        int fila = tablaCarrito.getSelectedRow();
        if (fila >= 0) return new ArrayList<>(carrito.values()).get(fila);
        avisar("Selecciona una fila del carrito.");
        return null;
    }

    private void quitar() {
        DetalleVenta linea = lineaSeleccionada();
        if (linea == null) return;
        carrito.remove(linea.productoId());
        mostrarCarrito();
    }

    private void mostrarCarrito() {
        modeloCarrito.setRowCount(0);
        for (DetalleVenta detalle : carrito.values()) agregarFila(modeloCarrito, detalle);
        total.setText("Total: " + Venta.formatoCop(DetalleVenta.total(carrito.values())));
        confirmar.setEnabled(!carrito.isEmpty());
    }

    private void confirmar() {
        CobroVenta cobro = new DialogoCobro(this, DetalleVenta.total(carrito.values())).solicitar();
        if (cobro == null) return;
        String importe = Venta.formatoCop(cobro.totalCentavos());

        long id;
        try {
            id = ventas.registrar(usuario, List.copyOf(carrito.values()), cobro);
        } catch (IllegalArgumentException error) {
            avisar(error.getMessage());
            try { cargarCatalogo(); }
            catch (SQLException e) { avisar("No se pudo actualizar el catálogo."); }
            return;
        } catch (SQLException error) {
            avisar("SQLite no pudo guardar la venta. El carrito sigue disponible.");
            return;
        }
        carrito.clear();
        mostrarCarrito();
        JOptionPane.showMessageDialog(this, "Venta #" + id + " guardada por " + importe + ".");
        try {
            cargarCatalogo();
            buscarVenta.setText("");
            pestanas.setSelectedIndex(pestanas.indexOfTab("Historial"));
            cargarHistorial(id);
        } catch (SQLException error) { avisar("La venta está guardada. Vuelve a abrir Ventas para consultar el historial."); }
    }

    private void cargarHistorial(Long seleccionar) throws SQLException {
        List<Venta> registros = ventas.listar();
        tablaHistorial.clearSelection();
        tablaHistorial.getSelectionModel().setAnchorSelectionIndex(-1);
        tablaHistorial.getSelectionModel().setLeadSelectionIndex(-1);
        modeloHistorial.setRowCount(0);
        modeloDetalle.setRowCount(0);
        resumenCobro.setText(" ");
        resumenCobro.setToolTipText(null);
        historial = registros;
        int filaSeleccionada = -1;
        for (int i = 0; i < historial.size(); i++) {
            Venta v = historial.get(i);
            modeloHistorial.addRow(new Object[]{v.id(), v.fecha(), v.nombreCliente(), v.vendedor(),
                    v.medioPago(), Venta.formatoCop(v.totalCentavos()), v.estado()});
            if (seleccionar != null && v.id() == seleccionar) filaSeleccionada = i;
        }
        if (filaSeleccionada >= 0) {
            int visible = tablaHistorial.convertRowIndexToView(filaSeleccionada);
            if (visible >= 0) tablaHistorial.setRowSelectionInterval(visible, visible);
        }
    }

    private void avisar(String mensaje) {
        JOptionPane.showMessageDialog(this, mensaje, "Ventas", JOptionPane.WARNING_MESSAGE);
    }
    private static void agregarFila(DefaultTableModel modelo, DetalleVenta detalle) {
        modelo.addRow(new Object[]{detalle.producto(), detalle.cantidad(), Venta.formatoCop(detalle.precioCentavos()),
                Venta.formatoCop(detalle.subtotalCentavos())});
    }
    private static JButton boton(String texto, Runnable accion) {
        JButton boton = new JButton(texto);
        boton.addActionListener(e -> accion.run());
        return boton;
    }
    private static JTable tabla(DefaultTableModel modelo) {
        JTable tabla = new JTable(modelo);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setRowHeight(23);
        return tabla;
    }
    private static DefaultTableModel modelo(String... columnas) {
        return new DefaultTableModel(columnas, 0) {
            @Override public boolean isCellEditable(int fila, int columna) { return false; }
        };
    }
}
