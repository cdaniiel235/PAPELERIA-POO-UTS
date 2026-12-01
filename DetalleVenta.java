package edu.uts.inventario;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Conserva el nombre y el precio de la venta, incluso si cambia el catálogo. */
public record DetalleVenta(Integer productoId, String producto, int cantidad, long precioCentavos) {
    public DetalleVenta {
        if (cantidad < 1 || precioCentavos < 0) throw new IllegalArgumentException("Cantidad o precio inválidos.");
    }

    static DetalleVenta delProducto(Producto producto, int cantidad) {
        return new DetalleVenta(producto.getId(), producto.getNombre(), cantidad, aCentavos(producto.getPrecio()));
    }

    static long aCentavos(double precio) {
        return BigDecimal.valueOf(precio).setScale(2, RoundingMode.HALF_UP).movePointRight(2).longValueExact();
    }

    public long subtotalCentavos() {
        return Math.multiplyExact(cantidad, precioCentavos);
    }

    static long total(Iterable<DetalleVenta> lineas) {
        try {
            long total = 0;
            for (DetalleVenta linea : lineas) total = Math.addExact(total, linea.subtotalCentavos());
            return total;
        } catch (ArithmeticException error) {
            throw new IllegalArgumentException("El importe de la venta supera el máximo permitido.", error);
        }
    }
}
