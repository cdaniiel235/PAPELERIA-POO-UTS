package edu.uts.inventario;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;

public record Venta(long id, String fecha, String vendedor, long totalCentavos, CobroVenta cobro,
                    AnulacionVenta anulacion) {
    public String nombreCliente() { return cobro == null ? "Venta anterior" : cobro.cliente().nombreVisible(); }
    public String medioPago() { return cobro == null ? "Sin registrar" : cobro.medio().toString(); }
    public String estado() { return anulacion == null ? "Vigente" : "Anulada"; }
    static String formatoCop(long centavos) {
        NumberFormat formato = NumberFormat.getNumberInstance(Locale.forLanguageTag("es-CO"));
        formato.setMaximumFractionDigits(2);
        return "$ " + formato.format(BigDecimal.valueOf(centavos, 2));
    }
}
