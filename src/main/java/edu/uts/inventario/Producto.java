package edu.uts.inventario;

/** Representa un producto de la papeleria. */
public class Producto {
    public static final int LIMITE_STOCK_BAJO = 5;
    private int id;
    private String nombre;
    private double precio;
    private int cantidad;
    private int categoriaId;

    public Producto(int id, String nombre, double precio, int cantidad, int categoriaId) {
        if (nombre == null || nombre.trim().isEmpty() || nombre.trim().length() > 100)
            throw new IllegalArgumentException("El nombre debe tener entre 1 y 100 caracteres.");
        if (!Double.isFinite(precio) || precio < 0 || precio > 1000000000)
            throw new IllegalArgumentException("El precio debe estar entre 0 y 1000000000.");
        if (cantidad < 0) throw new IllegalArgumentException("La cantidad no puede ser negativa.");
        if (categoriaId < 1 || categoriaId > 3)
            throw new IllegalArgumentException("Selecciona una categoria valida.");
        this.id = id;
        this.nombre = nombre.trim();
        this.precio = precio;
        this.cantidad = cantidad;
        this.categoriaId = categoriaId;
    }

    public Producto(String nombre, double precio, int cantidad, int categoriaId) {
        this(0, nombre, precio, cantidad, categoriaId);
    }

    public double calcularValorTotal() { return precio * cantidad; }
    public boolean tieneStockBajo() { return tieneStockBajo(LIMITE_STOCK_BAJO); }
    public boolean tieneStockBajo(int limite) { return cantidad <= limite; }

    public int getId() { return id; }
    public String getNombre() { return nombre; }
    public double getPrecio() { return precio; }
    public int getCantidad() { return cantidad; }
    public int getCategoriaId() { return categoriaId; }
    @Override public String toString() { return nombre + " (" + cantidad + " disponibles)"; }
}
