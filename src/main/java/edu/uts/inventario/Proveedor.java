package edu.uts.inventario;

import jakarta.persistence.*;
import java.util.Locale;

@Entity
@Table(name = "proveedores")
public class Proveedor {
    @Id private String codigo;
    @Column(nullable = false) private String nombre;
    @Column(nullable = false) private String contacto;

    protected Proveedor() { } // EclipseLink crea la entidad al leer la tabla.

    public Proveedor(String codigo, String nombre, String contacto) {
        this.codigo = codigo.strip().toUpperCase(Locale.ROOT);
        this.nombre = nombre.strip();
        this.contacto = contacto.strip();
        if (!this.codigo.matches("[A-Z0-9-]{1,15}"))
            throw new IllegalArgumentException("Usa de 1 a 15 letras, números o guiones en el código.");
        if (this.nombre.isEmpty() || this.nombre.length() > 100 || this.contacto.length() > 100)
            throw new IllegalArgumentException("Escribe un nombre y usa hasta 100 caracteres por campo.");
    }
    public String getCodigo() { return codigo; }
    public String getNombre() { return nombre; }
    public String getContacto() { return contacto; }
}
