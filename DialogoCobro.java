package edu.uts.inventario;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.math.BigDecimal;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

public class DialogoCobro extends JDialog {
    private final long subtotal;
    private final JTextField nombre = new JTextField();
    private final JTextField documento = new JTextField();
    private final JTextField telefono = new JTextField();
    private final JTextField correo = new JTextField();
    private final JComboBox<MedioPago> medio = new JComboBox<>(MedioPago.values());
    private final JTextField descuento = new JTextField("0");
    private final JTextField recibido = new JTextField();
    private final JTextField referencia = new JTextField();
    private final JLabel importeDescuento = new JLabel();
    private final JLabel total = new JLabel();
    private final JLabel cambio = new JLabel();
    private final JLabel aviso = new JLabel(" ");
    private final JButton exacto = new JButton("Usar total");
    private CobroVenta resultado;

    public DialogoCobro(JDialog padre, long subtotal) {
        super(padre, "Datos del cliente y pago", true);
        this.subtotal = subtotal;
        JPanel contenido = new JPanel(new BorderLayout(0, 10));
        contenido.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        contenido.add(new JLabel("Deja los datos del cliente en blanco para una venta a consumidor final."), BorderLayout.NORTH);
        JPanel centro = new JPanel(new GridLayout(1, 2, 16, 0));
        JPanel cliente = campos("Cliente");
        agregar(cliente, "Nombre", nombre);
        agregar(cliente, "Documento (opcional)", documento);
        agregar(cliente, "Teléfono (opcional)", telefono);
        agregar(cliente, "Correo (opcional)", correo);
        JPanel pago = campos("Pago");
        agregar(pago, "Medio de pago", medio);
        agregar(pago, "Descuento (%)", descuento);
        JPanel efectivo = new JPanel(new BorderLayout(5, 0));
        efectivo.add(recibido, BorderLayout.CENTER);
        efectivo.add(exacto, BorderLayout.EAST);
        agregar(pago, "Efectivo recibido", efectivo);
        agregar(pago, "Referencia del pago", referencia);
        referencia.setToolTipText("Opcional. Usa el identificador de la operación.");
        centro.add(cliente);
        centro.add(pago);
        contenido.add(centro, BorderLayout.CENTER);

        JPanel pie = new JPanel(new BorderLayout());
        JPanel resumen = new JPanel(new GridLayout(2, 2, 8, 4));
        resumen.add(new JLabel("Subtotal: " + Venta.formatoCop(subtotal)));
        resumen.add(importeDescuento);
        resumen.add(total);
        resumen.add(cambio);
        aviso.setForeground(new java.awt.Color(150, 30, 30));
        JPanel cifras = new JPanel(new BorderLayout(0, 6));
        cifras.add(resumen, BorderLayout.CENTER);
        cifras.add(aviso, BorderLayout.SOUTH);
        pie.add(cifras, BorderLayout.CENTER);
        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton cancelar = new JButton("Volver al carrito");
        cancelar.addActionListener(e -> dispose());
        JButton confirmar = new JButton("Guardar venta");
        confirmar.addActionListener(e -> confirmar());
        botones.add(cancelar);
        botones.add(confirmar);
        pie.add(botones, BorderLayout.SOUTH);
        contenido.add(pie, BorderLayout.SOUTH);
        add(contenido);

        medio.addActionListener(e -> actualizar());
        exacto.addActionListener(e -> {
            try { recibido.setText(BigDecimal.valueOf(totalCalculado(), 2).stripTrailingZeros().toPlainString()); }
            catch (IllegalArgumentException error) { aviso.setText(error.getMessage()); }
        });
        escuchar(descuento);
        escuchar(recibido);
        actualizar();
        getRootPane().setDefaultButton(confirmar);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(760, 358);
        setLocationRelativeTo(padre);
    }

    CobroVenta solicitar() {
        setVisible(true);
        return resultado;
    }

    private void confirmar() {
        try {
            ClienteVenta cliente = new ClienteVenta(nombre.getText(), documento.getText(), telefono.getText(), correo.getText());
            MedioPago seleccionado = (MedioPago) medio.getSelectedItem();
            long valorRecibido = seleccionado == MedioPago.EFECTIVO
                    ? CobroVenta.leerCentavos(recibido.getText(), "el efectivo recibido") : totalCalculado();
            resultado = new CobroVenta(cliente, seleccionado, subtotal, puntos(), valorRecibido,
                    seleccionado == MedioPago.EFECTIVO ? "" : referencia.getText());
            dispose();
        } catch (IllegalArgumentException error) { aviso.setText(error.getMessage()); }
    }

    private int puntos() {
        long valor = CobroVenta.leerCentavos(descuento.getText(), "el porcentaje de descuento");
        if (valor > 10_000) throw new IllegalArgumentException("El descuento debe estar entre 0 y 100%.");
        return (int) valor;
    }

    private long totalCalculado() {
        return subtotal - CobroVenta.calcularDescuento(subtotal, puntos());
    }

    private void actualizar() {
        boolean efectivo = medio.getSelectedItem() == MedioPago.EFECTIVO;
        recibido.setEnabled(efectivo);
        exacto.setEnabled(efectivo);
        referencia.setEnabled(!efectivo);
        cambio.setText("Cambio: —");
        aviso.setText(" ");
        long aPagar;
        try {
            aPagar = totalCalculado();
        } catch (IllegalArgumentException error) {
            importeDescuento.setText("Descuento: —");
            total.setText("Total: —");
            if (!descuento.getText().isBlank()) aviso.setText(error.getMessage());
            return;
        }
        importeDescuento.setText("Descuento: " + Venta.formatoCop(subtotal - aPagar));
        total.setText("Total: " + Venta.formatoCop(aPagar));
        if (!efectivo || recibido.getText().isBlank()) return;
        try {
            long monto = CobroVenta.leerCentavos(recibido.getText(), "el efectivo recibido");
            if (monto < aPagar) aviso.setText("Faltan " + Venta.formatoCop(aPagar - monto) + ".");
            else cambio.setText("Cambio: " + Venta.formatoCop(monto - aPagar));
        } catch (IllegalArgumentException error) {
            aviso.setText(error.getMessage());
        }
    }

    private void escuchar(JTextField campo) {
        campo.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { actualizar(); }
            @Override public void removeUpdate(DocumentEvent e) { actualizar(); }
            @Override public void changedUpdate(DocumentEvent e) { actualizar(); }
        });
    }

    private static JPanel campos(String titulo) {
        JPanel panel = new JPanel(new GridLayout(4, 2, 6, 6));
        panel.setBorder(BorderFactory.createTitledBorder(titulo));
        return panel;
    }

    private static void agregar(JPanel panel, String texto, JComponent campo) {
        JLabel etiqueta = new JLabel(texto);
        etiqueta.setLabelFor(campo);
        panel.add(etiqueta);
        panel.add(campo);
    }
}
