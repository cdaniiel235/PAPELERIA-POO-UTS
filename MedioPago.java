package edu.uts.inventario;

public enum MedioPago {
    EFECTIVO("Efectivo"), TARJETA("Tarjeta"), TRANSFERENCIA("Transferencia"),
    NEQUI("Nequi"), DAVIPLATA("DaviPlata");

    private final String etiqueta;

    MedioPago(String etiqueta) { this.etiqueta = etiqueta; }
    @Override public String toString() { return etiqueta; }
}
