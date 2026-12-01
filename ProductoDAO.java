package edu.uts.inventario;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Consultas SQL necesarias para guardar y consultar productos. */
public class ProductoDAO {

    public List<Producto> listar() throws SQLException {
        List<Producto> productos = new ArrayList<>();
        String sql = "SELECT id, nombre, precio, cantidad, categoria_id " +
                     "FROM productos ORDER BY id";
        try (Connection conexion = Conexion.conectar();
             PreparedStatement consulta = conexion.prepareStatement(sql);
             ResultSet resultado = consulta.executeQuery()) {
            while (resultado.next()) {
                productos.add(new Producto(
                    resultado.getInt("id"), resultado.getString("nombre"),
                    resultado.getDouble("precio"), resultado.getInt("cantidad"),
                    resultado.getInt("categoria_id")));
            }
        }
        return productos;
    }

    public void guardar(Producto producto) throws SQLException {
        String sql = "INSERT INTO productos (nombre, precio, cantidad, categoria_id) VALUES (?, ?, ?, ?)";
        try (Connection conexion = Conexion.conectar();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setString(1, producto.getNombre());
            consulta.setDouble(2, producto.getPrecio());
            consulta.setInt(3, producto.getCantidad());
            consulta.setInt(4, producto.getCategoriaId());
            consulta.executeUpdate();
        }
    }

    public void actualizar(Producto producto) throws SQLException {
        String sql = "UPDATE productos SET nombre=?, precio=?, cantidad=?, categoria_id=? WHERE id=?";
        try (Connection conexion = Conexion.conectar();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setString(1, producto.getNombre());
            consulta.setDouble(2, producto.getPrecio());
            consulta.setInt(3, producto.getCantidad());
            consulta.setInt(4, producto.getCategoriaId());
            consulta.setInt(5, producto.getId());
            if (consulta.executeUpdate() != 1) throw new SQLException("El producto ya no existe.");
        }
    }

    public void eliminar(int id) throws SQLException {
        String sql = "DELETE FROM productos WHERE id=?";
        try (Connection conexion = Conexion.conectar();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setInt(1, id);
            if (consulta.executeUpdate() != 1) throw new SQLException("El producto ya no existe.");
        }
    }
}
