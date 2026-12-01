package edu.uts.inventario;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

class PanelResumenVentas extends JPanel {
    private final ReporteVentas reporte = new ReporteVentas();
    private final JTextField desde = new JTextField(LocalDate.now().toString(), 10);
    private final JTextField hasta = new JTextField(LocalDate.now().toString(), 10);
    private final JLabel estado = new JLabel(" ");
    private final DefaultTableModel modelo = new DefaultTableModel(
            new String[]{"Medio de pago", "Ventas vigentes", "Ventas anuladas", "Total vigente COP"}, 0) {
        @Override public boolean isCellEditable(int fila, int columna) { return false; }
    };

    PanelResumenVentas() {
        super(new BorderLayout(0, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        JPanel filtro = new JPanel(new FlowLayout(FlowLayout.LEFT));
        filtro.add(new JLabel("Desde (AAAA-MM-DD)"));
        filtro.add(desde);
        filtro.add(new JLabel("Hasta"));
        filtro.add(hasta);
        JButton consultar = new JButton("Consultar");
        consultar.addActionListener(e -> actualizar());
        filtro.add(consultar);
        JButton hoy = new JButton("Hoy");
        hoy.addActionListener(e -> {
            String fecha = LocalDate.now().toString();
            desde.setText(fecha);
            hasta.setText(fecha);
            actualizar();
        });
        filtro.add(hoy);
        add(filtro, BorderLayout.NORTH);
        JTable tabla = new JTable(modelo);
        tabla.setRowHeight(24);
        add(new JScrollPane(tabla), BorderLayout.CENTER);
        add(estado, BorderLayout.SOUTH);
    }

    void actualizar() {
        modelo.setRowCount(0);
        try {
            var filas = reporte.consultar(LocalDate.parse(desde.getText().strip()), LocalDate.parse(hasta.getText().strip()));
            if (filas.isEmpty()) {
                estado.setText("No hay ventas en el periodo indicado.");
                return;
            }
            long vigentes = 0;
            long anuladas = 0;
            long total = 0;
            for (ReporteVentas.Fila fila : filas) {
                modelo.addRow(new Object[]{fila.medio(), fila.vigentes(), fila.anuladas(), Venta.formatoCop(fila.totalCentavos())});
                vigentes += fila.vigentes();
                anuladas += fila.anuladas();
                total = Math.addExact(total, fila.totalCentavos());
            }
            estado.setText("Total vigente: " + Venta.formatoCop(total) + "    |    Vigentes: " + vigentes + "    |    Anuladas: " + anuladas);
        } catch (DateTimeParseException error) {
            estado.setText("Escribe fechas válidas con el formato AAAA-MM-DD.");
        } catch (IllegalArgumentException error) {
            estado.setText(error.getMessage());
        } catch (SQLException error) {
            estado.setText("No se pudo generar el resumen de ventas.");
        } catch (ArithmeticException error) {
            modelo.setRowCount(0);
            estado.setText("El total del periodo supera el máximo. Consulta un rango más corto.");
        }
    }
}
