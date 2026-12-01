package edu.uts.inventario;

/** Datos del comprador guardados como parte de esa venta. */
public record ClienteVenta(String nombre, String documento, String telefono, String correo) {
    public ClienteVenta {
        nombre = limpiar(nombre, 100);
        documento = limpiar(documento, 24);
        telefono = limpiar(telefono, 24);
        correo = limpiar(correo, 120);
        if (nombre.isEmpty() && !(documento.isEmpty() && telefono.isEmpty() && correo.isEmpty()))
            throw new IllegalArgumentException("Escribe el nombre del cliente o deja todos sus datos en blanco.");
        if (!correo.isEmpty() && !correo.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+"))
            throw new IllegalArgumentException("Revisa el correo del cliente.");
    }

    static ClienteVenta consumidorFinal() { return new ClienteVenta("", "", "", ""); }

    public String nombreVisible() { return nombre.isEmpty() ? "Consumidor final" : nombre; }

    private static String limpiar(String texto, int maximo) {
        String valor = texto.strip();
        if (valor.length() > maximo || valor.codePoints().anyMatch(Character::isISOControl))
            throw new IllegalArgumentException("Revisa el largo y los caracteres de los datos del cliente.");
        return valor;
    }
}
