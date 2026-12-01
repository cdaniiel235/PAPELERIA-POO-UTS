package edu.uts.inventario;

import java.nio.file.*;
import java.util.List;

/** Prueba el trabajo del tercer corte con una base SQLite temporal. */
public class PruebaTemario {
    private static void comprobar(boolean correcto, String mensaje) {
        if (!correcto) throw new AssertionError(mensaje);
        System.out.println("OK - " + mensaje);
    }

    public static void main(String[] args) throws Exception {
        Path carpeta = Files.createTempDirectory("papeleria-temario-");
        Path base = carpeta.resolve("ensayo.db");
        Path csv = carpeta.resolve("inventario.csv");
        System.setProperty("inventario.db", base.toString());
        try {
            Conexion.iniciarBaseDatos();
            UsuarioDAO usuarios = new UsuarioDAO();
            Usuario admin = usuarios.autenticar("admin", "Papeleria2026".toCharArray());
            Usuario consulta = usuarios.autenticar("consulta", "Consulta2026".toCharArray());
            comprobar(admin != null && admin.puedeEditar(), "Login del administrador");
            comprobar(consulta != null && !consulta.puedeEditar(), "Login de la cuenta de consulta");
            comprobar(usuarios.autenticar("admin", "incorrecta".toCharArray()) == null, "Rechazo de contraseña incorrecta");
            ProductoDAO productos = new ProductoDAO();
            Producto p = productos.listar().get(0);
            MovimientoDAO movimientos = new MovimientoDAO();
            int saldo = movimientos.registrar(new EntradaStock(p, 7, "Compra de prueba"), admin);
            comprobar(saldo == 32, "Entrada de 7 unidades con saldo de 32");
            saldo = movimientos.registrar(new SalidaStock(p, 7, "Salida de prueba"), admin);
            comprobar(saldo == 25, "Salida de 7 unidades con saldo de 25");
            try {
                movimientos.registrar(new SalidaStock(p, 26, "Sin saldo"), admin);
                throw new AssertionError("Se aceptó salida superior al saldo");
            } catch (IllegalArgumentException esperado) {
                comprobar(productos.listar().get(0).getCantidad() == 25 && movimientos.listar().size() == 2,
                        "Salida rechazada sin cambios en stock ni historial");
            }
            try {
                movimientos.registrar(new EntradaStock(p, 1, "Sin permiso"), consulta);
                throw new AssertionError("La cuenta de consulta modificó el stock");
            } catch (IllegalArgumentException esperado) {
                comprobar(movimientos.listar().size() == 2, "Cuenta de consulta sin permiso de escritura");
            }
            try {
                movimientos.registrar(new EntradaStock(p, 1, "Usuario inexistente"), new Usuario("inexistente", Usuario.Rol.ADMIN));
                throw new AssertionError("Se aceptó usuario inexistente");
            } catch (java.sql.SQLException esperado) {
                comprobar(productos.listar().get(0).getCantidad() == 25 && movimientos.listar().size() == 2,
                        "Rollback si falla la escritura en el historial");
            }
            var reporte = ReporteInventario.resumir(productos.listar(), List.of(), false, true, 5);
            comprobar(reporte.stream().mapToLong(ReporteInventario.Fila::unidades).sum() == 220,
                    "Reporte agrupado con 220 unidades");
            var filtrado = ReporteInventario.resumir(productos.listar(), List.of("Arte"), true, false, 5);
            comprobar(filtrado.size() == 1 && filtrado.get(0).productos() == 2 && filtrado.get(0).unidades() == 8,
                    "Reporte con categoría, umbral y exclusión de agotados");
            ReporteInventario.exportar(csv, filtrado);
            comprobar(Files.readAllLines(csv).get(1).startsWith("Arte,2,8,"), "CSV con los datos del filtro");
            try (ProveedorDAO proveedores = new ProveedorDAO()) {
                proveedores.guardar(new Proveedor("PR-01", "Papeles Demo", "Contacto ficticio"));
                comprobar(proveedores.listar().size() == 1, "JPA crea y consulta un proveedor en SQLite");
                proveedores.actualizar(new Proveedor("PR-01", "Papeles Actualizado", "Contacto ficticio"));
                comprobar(proveedores.listar().get(0).getNombre().equals("Papeles Actualizado"), "JPA actualiza el proveedor");
            }
            try (ProveedorDAO proveedores = new ProveedorDAO()) {
                comprobar(proveedores.listar().size() == 1, "JPA conserva el proveedor al reabrir");
                proveedores.eliminar("PR-01");
                comprobar(proveedores.listar().isEmpty(), "JPA elimina el proveedor");
            }
            productos.eliminar(p.getId());
            comprobar(movimientos.listar().get(0).producto().equals(p.getNombre()), "El historial conserva el nombre al eliminar el producto");
        } finally {
            Files.deleteIfExists(csv);
            Files.deleteIfExists(base);
            Files.deleteIfExists(carpeta);
        }
    }
}
