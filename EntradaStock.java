package edu.uts.inventario;

public class EntradaStock extends MovimientoStock {
    public EntradaStock(Producto producto, int cantidad, String nota) { super(producto, cantidad, nota); }
    @Override public int cambio() { return cantidad(); }
    @Override public String tipo() { return "Entrada"; }
}
