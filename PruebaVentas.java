package edu.uts.inventario;

import java.nio.file.*;
import java.util.List;

public class PruebaVentas {
    private static void comprobar(boolean correcto, String mensaje) {
        if (!correcto) throw new AssertionError(mensaje);
        System.out.println("OK - " + mensaje);
    }

    private static void exigirRechazo(VentaDAO dao, Usuario usuario, List<DetalleVenta> carrito) throws Exception {
        try {
            dao.registrar(usuario, carrito);
            throw new AssertionError("Se aceptó una venta inválida");
        } catch (IllegalArgumentException esperado) {
            // El llamador comprueba los datos que deben conservarse.
        }
    }

    public static void main(String[] args) throws Exception {
        Path carpeta = Files.createTempDirectory("papeleria-ventas-");
        Path base = carpeta.resolve("ensayo.db");
        System.setProperty("inventario.db", base.toString());
        try {
            Conexion.iniciarBaseDatos();
            Usuario admin = new Usuario("admin", Usuario.Rol.ADMIN);
            Usuario consulta = new Usuario("consulta", Usuario.Rol.CONSULTA);
            ProductoDAO productos = new ProductoDAO();
            Producto cuaderno = productos.listar().get(0);
            Producto lapiz = productos.listar().get(1);
            VentaDAO ventas = new VentaDAO();
            MovimientoDAO movimientos = new MovimientoDAO();
            DetalleVenta dosCuadernos = DetalleVenta.delProducto(cuaderno, 2);
            DetalleVenta tresLapices = DetalleVenta.delProducto(lapiz, 3);
            List<DetalleVenta> carrito = List.of(dosCuadernos, tresLapices);

            exigirRechazo(ventas, consulta, carrito);
            exigirRechazo(ventas, admin, List.of());
            exigirRechazo(ventas, admin, List.of(dosCuadernos, dosCuadernos));
            comprobar(ventas.listar().isEmpty(), "Rechaza cuenta de consulta, carrito vacío y líneas repetidas");
            exigirRechazo(ventas, admin, List.of(dosCuadernos, DetalleVenta.delProducto(lapiz, 61)));
            comprobar(ventas.listar().isEmpty() && movimientos.listar().isEmpty()
                    && productos.listar().get(0).getCantidad() == 25, "Falta de stock en la segunda línea revierte toda la venta");

            long id = ventas.registrar(admin, carrito);
            Venta guardada = new VentaDAO().listar().get(0);
            comprobar(guardada.id() == id && guardada.totalCentavos() == 1_660_000L && "admin".equals(guardada.vendedor()),
                    "Guarda encabezado con el vendedor y el total de $16.600");
            comprobar(ventas.detalles(id).equals(carrito), "Guarda los dos detalles al precio confirmado");
            comprobar(productos.listar().get(0).getCantidad() == 23 && productos.listar().get(1).getCantidad() == 57,
                    "Descuenta ambos productos");
            comprobar(movimientos.listar().size() == 2 && movimientos.listar().stream().allMatch(
                    r -> r.tipo().equals("Salida") && r.nota().equals("Venta #" + id)), "Registra las salidas enlazadas por número de venta");

            productos.actualizar(new Producto(lapiz.getId(), lapiz.getNombre(), 1300.10, 57, lapiz.getCategoriaId()));
            exigirRechazo(ventas, admin, carrito);
            comprobar(ventas.listar().size() == 1 && movimientos.listar().size() == 2
                    && productos.listar().get(0).getCantidad() == 23, "Un cambio posterior de precio exige volver a agregar el producto");
            Producto lapizActual = productos.listar().get(1);
            long ventaDecimal = ventas.registrar(admin, List.of(DetalleVenta.delProducto(lapizActual, 3)));
            comprobar(ventas.listar().get(0).id() == ventaDecimal && ventas.listar().get(0).totalCentavos() == 390_030,
                    "Calcula con centavos exactos al vender tres unidades de $1.300,10");

            productos.eliminar(cuaderno.getId());
            DetalleVenta anterior = new VentaDAO().detalles(id).get(0);
            comprobar(anterior.productoId() == null && anterior.producto().equals(cuaderno.getNombre())
                    && anterior.precioCentavos() == 650_000, "Conserva nombre y precio histórico después de eliminar el producto");
            ClienteVenta cliente = new ClienteVenta("Cliente Demo", "DEMO-01", "3000000000", "demo@example.test");
            var dosLapices = DetalleVenta.delProducto(lapizActual, 2);
            CobroVenta efectivo = new CobroVenta(cliente, MedioPago.EFECTIVO, 260_020L, 1_000, 300_000L, "");
            comprobar(efectivo.descuentoCentavos() == 26_002 && efectivo.totalCentavos() == 234_018
                    && efectivo.cambioCentavos() == 65_982, "Descuento del 10% y cambio exactos en centavos");
            long idEfectivo = ventas.registrar(admin, List.of(dosLapices), efectivo);
            Venta pagada = new VentaDAO().listar().get(0);
            comprobar(pagada.id() == idEfectivo && pagada.cobro().equals(efectivo)
                    && pagada.totalCentavos() == efectivo.totalCentavos(), "Guarda y recupera cliente, medio, descuento y efectivo");
            String comprobante = ComprobanteVenta.generar(pagada, ventas.detalles(idEfectivo));
            comprobar(comprobante.contains("Cliente Demo") && comprobante.contains("Descuento (10%)")
                    && comprobante.contains("Cambio:") && !comprobante.contains("demo@example.test"),
                    "El comprobante incluye los importes y evita exponer el correo");

            var unLapiz = DetalleVenta.delProducto(lapizActual, 1);
            CobroVenta nequi = new CobroVenta(ClienteVenta.consumidorFinal(), MedioPago.NEQUI, 130_010, 0, 130_010, "REF-DEMO");
            ventas.registrar(admin, List.of(unLapiz), nequi);
            comprobar(ventas.listar().get(0).cobro().equals(nequi), "Venta a consumidor final por Nequi con referencia");
            probarValidaciones(cliente);

            try (var c = Conexion.conectar(); var s = c.createStatement()) {
                s.executeUpdate("INSERT INTO ventas(vendedor,total_centavos) VALUES ('admin',1234)");
            }
            Venta anteriorSinCobro = ventas.listar().get(0);
            comprobar(anteriorSinCobro.cobro() == null && anteriorSinCobro.totalCentavos() == 1234
                    && anteriorSinCobro.medioPago().equals("Sin registrar"), "Ventas anteriores siguen visibles sin inventar medios de pago");
        } finally {
            Files.deleteIfExists(base);
            Files.deleteIfExists(carpeta);
        }
    }

    private static void probarValidaciones(ClienteVenta cliente) {
        try {
            new CobroVenta(cliente, MedioPago.EFECTIVO, 100, 0, 99, "");
            throw new AssertionError("Se aceptó efectivo insuficiente");
        } catch (IllegalArgumentException esperado) {
            System.out.println("OK - Rechaza efectivo insuficiente");
        }
        try {
            CobroVenta.calcularDescuento(100, 10_001);
            throw new AssertionError("Se aceptó descuento superior al 100%");
        } catch (IllegalArgumentException esperado) {
            System.out.println("OK - Rechaza descuento superior al 100%");
        }
        try {
            new ClienteVenta("", "DEMO-01", "", "");
            throw new AssertionError("Se aceptaron datos personales sin nombre");
        } catch (IllegalArgumentException esperado) {
            System.out.println("OK - Valida el nombre si se ingresan datos del cliente");
        }
    }
}
