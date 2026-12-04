package edu.uts.inventario;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class ReporteVentas {
    public record Fila(String medio, int vigentes, int anuladas, long totalCentavos) { }

    public List<Fila> consultar(LocalDate desde, LocalDate hasta) throws SQLException {
        if (desde.isAfter(hasta)) throw new IllegalArgumentException("La fecha inicial debe ser igual o anterior a la final.");
        List<Fila> filas = new ArrayList<>();
        try (Connection c = Conexion.conectar(); PreparedStatement consulta = c.prepareStatement("""
            SELECT c.medio,
                   SUM(CASE WHEN a.venta_id IS NULL THEN 1 ELSE 0 END) AS vigentes,
                   COUNT(a.venta_id) AS anuladas,
                   SUM(CASE WHEN a.venta_id IS NULL THEN v.total_centavos ELSE 0 END) AS total
            FROM ventas v
            LEFT JOIN venta_cobro c ON c.venta_id = v.id
            LEFT JOIN venta_anulacion a ON a.venta_id = v.id
            WHERE date(v.fecha, 'localtime') BETWEEN ? AND ?
            GROUP BY c.medio ORDER BY c.medio
            """)) {
            consulta.setString(1, desde.toString());
            consulta.setString(2, hasta.toString());
            try (ResultSet r = consulta.executeQuery()) {
                while (r.next()) {
                    String codigo = r.getString("medio");
                    String medio = codigo == null ? "Sin registrar" : MedioPago.valueOf(codigo).toString();
                    filas.add(new Fila(medio, r.getInt("vigentes"), r.getInt("anuladas"), r.getLong("total")));
                }
            }
        }
        return filas;
    }
}
