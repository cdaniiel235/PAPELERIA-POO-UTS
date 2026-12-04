package edu.uts.inventario;

public class SalidaStock extends MovimientoStock {
    public SalidaStock(Producto producto, int cantidad, String nota) { super(producto, cantidad, nota); }
    @Override public int cambio() { return -cantidad(); }
    @Override public String tipo() { return "Salida"; }
}
