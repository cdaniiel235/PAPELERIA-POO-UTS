package edu.uts.inventario;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class MovimientoDAO {
    public record Registro(String fecha, String producto, String tipo, int cantidad, int saldo, String usuario, String nota) { }

    public int registrar(MovimientoStock movimiento, Usuario usuario) throws SQLException {
        if (!usuario.puedeEditar()) throw new IllegalArgumentException("La cuenta de consulta no modifica el stock.");
        try (Connection c = Conexion.conectar()) {
            c.setAutoCommit(false);
            try {
                int saldo = registrar(c, movimiento, usuario);
                c.commit();
                return saldo;
            } catch (SQLException | RuntimeException error) {
                try { c.rollback(); } catch (SQLException rollback) { error.addSuppressed(rollback); }
                throw error;
            }
        }
    }

    /** Registra el movimiento dentro de la transacción que controla el llamador. */
    int registrar(Connection c, MovimientoStock movimiento, Usuario usuario) throws SQLException {
        int saldo;
        String nombre;
        try (PreparedStatement ps = c.prepareStatement("""
            UPDATE productos SET cantidad = cantidad + ?
            WHERE id = ? AND cantidad + ? BETWEEN 0 AND 2147483647
            RETURNING cantidad, nombre
            """)) {
            ps.setInt(1, movimiento.cambio());
            ps.setInt(2, movimiento.producto().getId());
            ps.setInt(3, movimiento.cambio());
            try (ResultSet r = ps.executeQuery()) {
                if (!r.next()) throw new IllegalArgumentException("Stock insuficiente, fuera de rango o producto no disponible: "
                        + movimiento.producto().getNombre() + ".");
                saldo = r.getInt(1);
                nombre = r.getString(2);
            }
        }
        try (PreparedStatement ps = c.prepareStatement("""
            INSERT INTO movimientos(producto_id, producto, tipo, cantidad, saldo, nota, usuario)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            """)) {
            ps.setInt(1, movimiento.producto().getId());
            ps.setString(2, nombre);
            ps.setString(3, movimiento.tipo());
            ps.setInt(4, movimiento.cantidad());
            ps.setInt(5, saldo);
            ps.setString(6, movimiento.nota());
            ps.setString(7, usuario.nombre());
            ps.executeUpdate();
        }
        return saldo;
    }

    public List<Registro> listar() throws SQLException {
        List<Registro> resultado = new ArrayList<>();
        try (Connection c = Conexion.conectar(); Statement consulta = c.createStatement();
             ResultSet r = consulta.executeQuery("""
                SELECT datetime(fecha, 'localtime'), producto, tipo, cantidad, saldo, usuario, nota
                FROM movimientos ORDER BY id DESC
                """)) {
            while (r.next()) resultado.add(new Registro(r.getString(1), r.getString(2), r.getString(3),
                    r.getInt(4), r.getInt(5), r.getString(6), r.getString(7)));
        }
        return resultado;
    }
}
