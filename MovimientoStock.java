package edu.uts.inventario;

/** Una entrada y una salida siguen el mismo flujo. Cada una cambia el saldo a su manera. */
public abstract class MovimientoStock {
    private final Producto producto;
    private final int cantidad;
    private final String nota;

    protected MovimientoStock(Producto producto, int cantidad, String nota) {
        if (producto == null || producto.getId() <= 0) throw new IllegalArgumentException("Selecciona un producto.");
        if (cantidad < 1) throw new IllegalArgumentException("Ingresa al menos una unidad.");
        if (nota.length() > 200) throw new IllegalArgumentException("La nota admite hasta 200 caracteres.");
        this.producto = producto;
        this.cantidad = cantidad;
        this.nota = nota.strip();
    }

    public Producto producto() { return producto; }
    public int cantidad() { return cantidad; }
    public String nota() { return nota; }
    public abstract int cambio();
    public abstract String tipo();
}
