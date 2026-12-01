package edu.uts.inventario;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

public class PruebaAnulacionVentas {
    public static void main(String[] args) throws Exception {
        Path carpeta = Files.createTempDirectory("papeleria-anulacion-");
        Path base = carpeta.resolve("ensayo.db");
        System.setProperty("inventario.db", base.toString());
        try {
            Conexion.iniciarBaseDatos();
            probar();
        } finally {
            Files.deleteIfExists(base);
            Files.deleteIfExists(carpeta);
        }
    }

    private static void probar() throws Exception {
        Usuario admin = new Usuario("admin", Usuario.Rol.ADMIN);
        Usuario consulta = new Usuario("consulta", Usuario.Rol.CONSULTA);
        ProductoDAO productos = new ProductoDAO();
        VentaDAO ventas = new VentaDAO();
        MovimientoDAO movimientos = new MovimientoDAO();
        DetalleVenta cuadernos = DetalleVenta.delProducto(productos.listar().get(0), 2);
        DetalleVenta lapices = DetalleVenta.delProducto(productos.listar().get(1), 3);
        long id = ventas.registrar(admin, List.of(cuadernos, lapices));
        long idNequi = ventas.registrar(admin, List.of(lapices), new CobroVenta(ClienteVenta.consumidorFinal(),
                MedioPago.NEQUI, 360_000, 0, 360_000, "DEMO"));
        rechazar(ventas, id, consulta, "Sin permiso");
        rechazar(ventas, id, admin, " ");
        comprobar(ventas.listar().stream().allMatch(v -> v.anulacion() == null), "Rechaza anulación sin permisos o sin motivo");
        ventas.anular(id, admin, "Venta duplicada");
        Venta anulada = new VentaDAO().listar().stream().filter(v -> v.id() == id).findFirst().orElseThrow();
        comprobar(anulada.anulacion().motivo().equals("Venta duplicada") && anulada.anulacion().usuario().equals("admin")
                && anulada.totalCentavos() == 1_660_000 && ventas.detalles(id).size() == 2,
                "La anulación conserva el motivo, el usuario, el importe original y las líneas");
        comprobar(productos.listar().get(0).getCantidad() == 25 && productos.listar().get(1).getCantidad() == 57
                && movimientos.listar().stream().filter(r -> r.tipo().equals("Entrada")
                        && r.nota().equals("Anulación venta #" + id)).count() == 2,
                "Restituye solo los productos de la venta anulada y registra dos entradas");
        rechazar(ventas, id, admin, "Intento duplicado");
        comprobar(productos.listar().get(0).getCantidad() == 25 && movimientos.listar().size() == 5,
                "Impide devolver las unidades dos veces");
        comprobar(ComprobanteVenta.generar(anulada, ventas.detalles(id)).contains("Estado: ANULADA"),
                "El comprobante identifica la anulación");

        ReporteVentas reporte = new ReporteVentas();
        LocalDate hoy = LocalDate.now();
        var filas = reporte.consultar(hoy, hoy);
        comprobar(filas.contains(new ReporteVentas.Fila("Efectivo", 0, 1, 0))
                && filas.contains(new ReporteVentas.Fila("Nequi", 1, 0, 360_000)),
                "Agrupa por medio y excluye del total los importes anulados");
        try (var c = Conexion.conectar(); var ps = c.prepareStatement(
                "UPDATE ventas SET fecha = datetime('2000-01-01 12:00:00', 'utc') WHERE id = ?")) {
            ps.setLong(1, idNequi);
            ps.executeUpdate();
        }
        comprobar(reporte.consultar(hoy, hoy).size() == 1
                && reporte.consultar(LocalDate.of(2000, 1, 1), LocalDate.of(2000, 1, 1))
                        .equals(List.of(new ReporteVentas.Fila("Nequi", 1, 0, 360_000))),
                "El rango incluye las fechas indicadas y separa periodos");

        long conProductoEliminado = ventas.registrar(admin, List.of(lapices, cuadernos));
        productos.eliminar(cuadernos.productoId());
        rechazar(ventas, conProductoEliminado, admin, "Producto eliminado");
        comprobar(productos.listar().get(0).getCantidad() == 54
                && ventas.listar().get(0).anulacion() == null && movimientos.listar().size() == 7,
                "Si falta un producto en el catálogo, la anulación revierte las entradas parciales");
    }

    private static void rechazar(VentaDAO ventas, long id, Usuario usuario, String motivo) throws Exception {
        try {
            ventas.anular(id, usuario, motivo);
            throw new AssertionError("La anulación inválida fue aceptada");
        } catch (IllegalArgumentException esperado) {
            // Se comprueba el resultado persistido después de cada caso.
        }
    }

    private static void comprobar(boolean correcto, String mensaje) {
        if (!correcto) throw new AssertionError(mensaje);
        System.out.println("OK - " + mensaje);
    }
}
