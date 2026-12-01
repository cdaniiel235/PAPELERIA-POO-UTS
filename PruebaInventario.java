package edu.uts.inventario;

import java.nio.file.*;
import java.sql.*;
import java.util.*;

/** Prueba de integracion sencilla, sin frameworks y con una base temporal. */
public class PruebaInventario {
    private static int comprobaciones;
    private static void verificar(boolean condicion, String mensaje) {
        if (!condicion) throw new AssertionError(mensaje);
        comprobaciones++;
        System.out.println("OK " + comprobaciones + " - " + mensaje);
    }
    private static void invalido(String nombre, double precio, int cantidad, int categoria) {
        try { new Producto(0, nombre, precio, cantidad, categoria); }
        catch (IllegalArgumentException e) { verificar(true, "Validacion: " + e.getMessage()); return; }
        throw new AssertionError("Se acepto un producto invalido");
    }
    public static void main(String[] args) throws Exception {
        Path base = Files.createTempDirectory("prueba-inventario-").resolve("prueba.db");
        System.setProperty("inventario.db", base.toString());
        try {
            Conexion.iniciarBaseDatos();
            ProductoDAO dao = new ProductoDAO();
            verificar(dao.listar().size() == 12, "Carga inicial de 12 productos");
            Conexion.iniciarBaseDatos();
            verificar(dao.listar().size() == 12, "Inicio repetido sin duplicados");
            verificar(dao.listar().stream().mapToInt(Producto::getCantidad).sum() == 220, "220 unidades de ejemplo");
            verificar(dao.listar().stream().mapToDouble(Producto::calcularValorTotal).sum() == 841500, "Valor inicial 841500 COP");
            verificar(dao.listar().stream().filter(Producto::tieneStockBajo).count() == 4, "Cuatro productos con stock bajo");
            dao.guardar(new Producto(0,"Prueba ' especial %",5500,20,1));
            Producto p = dao.listar().get(12);
            verificar(p.getNombre().equals("Prueba ' especial %"), "Crear y consultar nombre con comilla");
            dao.actualizar(new Producto(p.getId(),"Cuaderno de prueba",6000,15,2));
            p = dao.listar().get(12);
            verificar(p.getPrecio() == 6000 && p.getCantidad() == 15 && p.getCategoriaId() == 2, "Actualizar todos los datos");
            Conexion.iniciarBaseDatos();
            verificar(dao.listar().get(12).getCantidad() == 15, "Persistencia al reconectar");
            dao.eliminar(p.getId());
            verificar(dao.listar().size() == 12, "Eliminar producto");
            try { dao.eliminar(p.getId()); throw new AssertionError("Eliminar inexistente"); }
            catch (SQLException e) { verificar(true,"Detectar eliminacion de registro inexistente"); }
            invalido(" ",100,1,1); invalido("x",-1,1,1); invalido("x",Double.NaN,1,1);
            invalido("x",Double.POSITIVE_INFINITY,1,1); invalido("x",100,-1,1); invalido("x",100,1,4);
            invalido("x".repeat(101),100,1,1); invalido("x",1000000001,1,1);
            try (Connection c=Conexion.conectar(); Statement st=c.createStatement()) {
                try { st.executeUpdate("INSERT INTO productos(nombre,precio,cantidad,categoria_id) VALUES('Invalido',1,1,99)");
                    throw new AssertionError("Clave foranea no comprobada");
                } catch (SQLException e) { verificar(true,"Clave foranea impide categoria inexistente"); }
                st.executeUpdate("DELETE FROM productos");
            }
            Conexion.iniciarBaseDatos();
            verificar(dao.listar().isEmpty(), "Los ejemplos no reaparecen al vaciar el inventario");
            System.out.println("RESULTADO: " + comprobaciones + " comprobaciones correctas.");
        } finally { Files.deleteIfExists(base); Files.deleteIfExists(base.getParent()); }
    }
}
