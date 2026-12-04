package edu.uts.inventario;

import java.util.List;

class ComprobanteVenta {
    static String generar(Venta venta, List<DetalleVenta> detalles) {
        StringBuilder texto = new StringBuilder("PAPELERÍA\nComprobante interno de venta #")
                .append(venta.id()).append("\nFecha: ").append(venta.fecha())
                .append("\nVendedor: ").append(venta.vendedor())
                .append("\nCliente: ").append(venta.nombreCliente()).append('\n');
        CobroVenta cobro = venta.cobro();
        if (venta.anulacion() != null) {
            AnulacionVenta anulacion = venta.anulacion();
            texto.append("Estado: ANULADA\nFecha de anulación: ").append(anulacion.fecha())
                    .append("\nAnulada por: ").append(anulacion.usuario()).append("\nMotivo: ")
                    .append(anulacion.motivo()).append('\n');
        }
        texto.append("\nPRODUCTOS\n");
        for (DetalleVenta d : detalles) {
            texto.append(d.cantidad()).append(" × ").append(d.producto()).append(" · ")
                    .append(Venta.formatoCop(d.precioCentavos())).append(" c/u · ")
                    .append(Venta.formatoCop(d.subtotalCentavos())).append('\n');
        }
        long subtotal = cobro == null ? DetalleVenta.total(detalles) : cobro.subtotalCentavos();
        texto.append("\nSubtotal: ").append(Venta.formatoCop(subtotal));
        if (cobro != null) texto.append("\nDescuento (").append(cobro.porcentaje()).append("): ")
                .append(Venta.formatoCop(cobro.descuentoCentavos()));
        texto.append(venta.anulacion() == null ? "\nTotal: " : "\nTotal original: ")
                .append(Venta.formatoCop(venta.totalCentavos())).append(" COP")
                .append("\nMedio de pago: ").append(venta.medioPago());
        if (cobro != null && cobro.medio() == MedioPago.EFECTIVO) {
            texto.append("\nRecibido: ").append(Venta.formatoCop(cobro.recibidoCentavos()))
                    .append("\nCambio: ").append(Venta.formatoCop(cobro.cambioCentavos()));
        } else if (cobro != null && !cobro.referencia().isEmpty()) {
            texto.append("\nReferencia: ").append(cobro.referencia());
        }
        return texto.append("\n").toString();
    }
}
