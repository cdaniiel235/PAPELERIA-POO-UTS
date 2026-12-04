package edu.uts.inventario;

public record Usuario(String nombre, Rol rol, String nombreVisible) {
    public enum Rol {
        ADMIN("Administrador"), CONSULTA("Consulta");
        private final String etiqueta;

        Rol(String etiqueta) { this.etiqueta = etiqueta; }
        @Override public String toString() { return etiqueta; }
    }

    public Usuario(String nombre, Rol rol) { this(nombre, rol, nombre); }
    public boolean puedeEditar() { return rol == Rol.ADMIN; }
}
