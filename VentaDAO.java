package edu.uts.inventario;

import java.sql.*;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class VentaDAO {
    private final MovimientoDAO movimientos = new MovimientoDAO();

    public long registrar(Usuario vendedor, List<DetalleVenta> carrito) throws SQLException {
        List<DetalleVenta> lineas = List.copyOf(carrito);
        long subtotal = DetalleVenta.total(lineas);
        return registrar(vendedor, lineas, new CobroVenta(ClienteVenta.consumidorFinal(),
                MedioPago.EFECTIVO, subtotal, 0, subtotal, ""));
    }

    public void anular(long id, Usuario usuario, String motivo) throws SQLException {
        if (!usuario.puedeEditar()) throw new IllegalArgumentException("La cuenta de consulta no puede anular ventas.");
        String razon = motivo.strip();
        if (razon.isEmpty() || razon.length() > 200 || razon.codePoints().anyMatch(Character::isISOControl))
            throw new IllegalArgumentException("Escribe un motivo de 1 a 200 caracteres.");
        try (Connection c = Conexion.conectar()) {
            c.setAutoCommit(false);
            try {
                // Inserta una sola anulación por venta, dentro de la misma transacción que devuelve el stock.
                try (PreparedStatement ps = c.prepareStatement("""
                    INSERT INTO venta_anulacion(venta_id,usuario,motivo)
                    SELECT id,?,? FROM ventas WHERE id=? ON CONFLICT(venta_id) DO NOTHING
                    """)) {
                    ps.setString(1, usuario.nombre());
                    ps.setString(2, razon);
                    ps.setLong(3, id);
                    if (ps.executeUpdate() != 1) throw new IllegalArgumentException("La venta no existe o ya está anulada.");
                }
                List<DetalleVenta> lineas = detalles(c, id);
                if (lineas.isEmpty()) throw new IllegalArgumentException("La venta no tiene líneas para devolver al inventario.");
                for (DetalleVenta linea : lineas) {
                    if (linea.productoId() == null)
                        throw new IllegalArgumentException("No se puede anular porque se eliminó del catálogo: " + linea.producto() + ".");
                    Producto producto = consultarProducto(c, linea.productoId());
                    movimientos.registrar(c, new EntradaStock(producto, linea.cantidad(), "Anulación venta #" + id), usuario);
                }
                c.commit();
            } catch (SQLException | RuntimeException error) {
                try { c.rollback(); } catch (SQLException rollback) { error.addSuppressed(rollback); }
                throw error;
            }
        }
    }

    public long registrar(Usuario vendedor, List<DetalleVenta> carrito, CobroVenta cobro) throws SQLException {
        if (!vendedor.puedeEditar()) throw new IllegalArgumentException("La cuenta de consulta no puede registrar ventas.");
        List<DetalleVenta> lineas = List.copyOf(carrito);
        if (lineas.isEmpty()) throw new IllegalArgumentException("Agrega al menos un producto.");
        Set<Integer> ids = new HashSet<>();
        for (DetalleVenta d : lineas) {
            if (d.productoId() == null || !ids.add(d.productoId()))
                throw new IllegalArgumentException("Cada producto debe aparecer una sola vez en el carrito.");
        }
        if (DetalleVenta.total(lineas) != cobro.subtotalCentavos())
            throw new IllegalArgumentException("El carrito cambió. Revisa el cobro de nuevo.");
        try (Connection c = Conexion.conectar()) {
            c.setAutoCommit(false);
            try {
                // La primera escritura reserva la transacción antes de leer stock y precios.
                long id = crearVenta(c, vendedor, cobro.totalCentavos());
                guardarCobro(c, id, cobro);
                for (DetalleVenta linea : lineas) {
                    Producto producto = consultarProducto(c, linea.productoId());
                    DetalleVenta actual = DetalleVenta.delProducto(producto, linea.cantidad());
                    if (actual.precioCentavos() != linea.precioCentavos() || !actual.producto().equals(linea.producto()))
                        throw new IllegalArgumentException("El catálogo cambió para " + linea.producto()
                                + ". Quita ese producto y agrégalo de nuevo.");
                    movimientos.registrar(c, new SalidaStock(producto, actual.cantidad(), "Venta #" + id), vendedor);
                    guardarDetalle(c, id, actual);
                }
                c.commit();
                return id;
            } catch (SQLException | RuntimeException error) {
                try { c.rollback(); } catch (SQLException rollback) { error.addSuppressed(rollback); }
                throw error;
            }
        }
    }

    private void guardarCobro(Connection c, long id, CobroVenta cobro) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("""
            INSERT INTO venta_cobro(venta_id, cliente_nombre, cliente_documento, cliente_telefono,
                                    cliente_correo, medio, subtotal_centavos, descuento_puntos,
                                    recibido_centavos, referencia)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """)) {
            ps.setLong(1, id);
            ps.setString(2, cobro.cliente().nombre());
            ps.setString(3, cobro.cliente().documento());
            ps.setString(4, cobro.cliente().telefono());
            ps.setString(5, cobro.cliente().correo());
            ps.setString(6, cobro.medio().name());
            ps.setLong(7, cobro.subtotalCentavos());
            ps.setInt(8, cobro.descuentoPuntos());
            ps.setLong(9, cobro.recibidoCentavos());
            ps.setString(10, cobro.referencia());
            ps.executeUpdate();
        }
    }

    private long crearVenta(Connection c, Usuario vendedor, long total) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO ventas(vendedor,total_centavos) VALUES (?,?) RETURNING id")) {
            ps.setString(1, vendedor.nombre());
            ps.setLong(2, total);
            try (ResultSet r = ps.executeQuery()) {
                if (!r.next()) throw new SQLException("La venta no recibió un identificador.");
                return r.getLong(1);
            }
        }
    }

    private Producto consultarProducto(Connection c, int id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT nombre, precio, cantidad, categoria_id FROM productos WHERE id=?")) {
            ps.setInt(1, id);
            try (ResultSet r = ps.executeQuery()) {
                if (!r.next()) throw new IllegalArgumentException("Un producto del carrito ya no existe.");
                return new Producto(id, r.getString(1), r.getDouble(2), r.getInt(3), r.getInt(4));
            }
        }
    }

    private void guardarDetalle(Connection c, long id, DetalleVenta detalle) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("""
            INSERT INTO detalle_venta(venta_id, producto_id, producto, cantidad, precio_centavos) VALUES (?, ?, ?, ?, ?)
            """)) {
            ps.setLong(1, id);
            ps.setInt(2, detalle.productoId());
            ps.setString(3, detalle.producto());
            ps.setInt(4, detalle.cantidad());
            ps.setLong(5, detalle.precioCentavos());
            ps.executeUpdate();
        }
    }

    public List<Venta> listar() throws SQLException {
        List<Venta> ventas = new ArrayList<>();
        try (Connection c = Conexion.conectar(); Statement consulta = c.createStatement();
             ResultSet r = consulta.executeQuery("""
                 SELECT v.id, datetime(v.fecha, 'localtime'), v.vendedor, v.total_centavos, c.*,
                        datetime(a.fecha, 'localtime') AS fecha_anulacion, a.usuario, a.motivo
                 FROM ventas v LEFT JOIN venta_cobro c ON c.venta_id = v.id
                 LEFT JOIN venta_anulacion a ON a.venta_id = v.id ORDER BY v.id DESC
                 """)) {
            while (r.next()) {
                String medio = r.getString("medio");
                CobroVenta cobro = medio == null ? null : new CobroVenta(new ClienteVenta(
                        r.getString("cliente_nombre"), r.getString("cliente_documento"),
                        r.getString("cliente_telefono"), r.getString("cliente_correo")), MedioPago.valueOf(medio),
                        r.getLong("subtotal_centavos"), r.getInt("descuento_puntos"),
                        r.getLong("recibido_centavos"), r.getString("referencia"));
                String fechaAnulacion = r.getString("fecha_anulacion");
                AnulacionVenta anulacion = fechaAnulacion == null ? null
                        : new AnulacionVenta(fechaAnulacion, r.getString("usuario"), r.getString("motivo"));
                ventas.add(new Venta(r.getLong(1), r.getString(2), r.getString(3), r.getLong(4), cobro, anulacion));
            }
        }
        return ventas;
    }

    public List<DetalleVenta> detalles(long ventaId) throws SQLException {
        try (Connection c = Conexion.conectar()) {
            return detalles(c, ventaId);
        }
    }

    private List<DetalleVenta> detalles(Connection c, long ventaId) throws SQLException {
        List<DetalleVenta> detalles = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement("""
            SELECT producto_id, producto, cantidad, precio_centavos FROM detalle_venta WHERE venta_id=? ORDER BY id
            """)) {
            ps.setLong(1, ventaId);
            try (ResultSet r = ps.executeQuery()) {
                while (r.next()) {
                    int id = r.getInt(1);
                    Integer productoId = r.wasNull() ? null : id;
                    detalles.add(new DetalleVenta(productoId, r.getString(2), r.getInt(3), r.getLong(4)));
                }
            }
        }
        return detalles;
    }
}
