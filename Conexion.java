package edu.uts.inventario;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/** Se encarga de conectar el programa con la base de datos SQLite. */
public class Conexion {

    private static final String URL = "jdbc:sqlite:" + System.getProperty("inventario.db", "inventario.db");

    public static String url() { return URL; }

    public static Connection conectar() throws SQLException {
        Connection conexion = DriverManager.getConnection(URL);
        try (Statement sentencia = conexion.createStatement()) {
            sentencia.execute("PRAGMA foreign_keys = ON");
            sentencia.execute("PRAGMA busy_timeout = 5000");
        }
        return conexion;
    }

    /** Crea las tablas y las categorias la primera vez que se ejecuta. */
    public static void iniciarBaseDatos() throws SQLException {
        try (Connection conexion = conectar();
             Statement sentencia = conexion.createStatement()) {

            boolean nueva;
            try (java.sql.ResultSet tablas = sentencia.executeQuery(
                    "SELECT name FROM sqlite_master WHERE type='table' AND name='productos'")) {
                nueva = !tablas.next();
            }
            conexion.setAutoCommit(false);
            sentencia.executeUpdate("CREATE TABLE IF NOT EXISTS categorias (" +
                    "id INTEGER PRIMARY KEY, " +
                    "nombre TEXT NOT NULL UNIQUE)");

            sentencia.executeUpdate("CREATE TABLE IF NOT EXISTS productos (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "nombre TEXT NOT NULL, " +
                    "precio REAL NOT NULL CHECK (precio >= 0), " +
                    "cantidad INTEGER NOT NULL CHECK (cantidad >= 0), " +
                    "categoria_id INTEGER NOT NULL, " +
                    "FOREIGN KEY (categoria_id) REFERENCES categorias(id))");

            sentencia.executeUpdate("INSERT OR IGNORE INTO categorias (id, nombre) VALUES " +
                    "(1, 'Escolar'), (2, 'Oficina'), (3, 'Arte')");
            sentencia.executeUpdate("""
                CREATE TABLE IF NOT EXISTS usuarios (
                    nombre TEXT PRIMARY KEY, sal TEXT NOT NULL, hash TEXT NOT NULL,
                    rol TEXT NOT NULL CHECK (rol IN ('ADMIN', 'CONSULTA')),
                    nombre_visible TEXT NOT NULL DEFAULT ''
                )
                """);
            boolean tieneNombreVisible = false;
            try (var columnas = sentencia.executeQuery("PRAGMA table_info(usuarios)")) {
                while (columnas.next()) {
                    if ("nombre_visible".equals(columnas.getString("name"))) tieneNombreVisible = true;
                }
            }
            if (!tieneNombreVisible) {
                sentencia.executeUpdate("ALTER TABLE usuarios ADD COLUMN nombre_visible TEXT NOT NULL DEFAULT ''");
            }
            sentencia.executeUpdate("""
                CREATE TABLE IF NOT EXISTS movimientos (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    producto_id INTEGER REFERENCES productos(id) ON DELETE SET NULL,
                    producto TEXT NOT NULL, tipo TEXT NOT NULL CHECK (tipo IN ('Entrada','Salida')),
                    cantidad INTEGER NOT NULL CHECK (cantidad > 0),
                    saldo INTEGER NOT NULL CHECK (saldo >= 0), nota TEXT NOT NULL,
                    usuario TEXT NOT NULL REFERENCES usuarios(nombre),
                    fecha TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
                )
                """);
            sentencia.executeUpdate("""
                CREATE TABLE IF NOT EXISTS proveedores (
                    codigo TEXT PRIMARY KEY, nombre TEXT NOT NULL, contacto TEXT NOT NULL
                )
                """);
            sentencia.executeUpdate("""
                CREATE TABLE IF NOT EXISTS ventas (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    vendedor TEXT NOT NULL REFERENCES usuarios(nombre),
                    fecha TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    total_centavos INTEGER NOT NULL CHECK (total_centavos >= 0)
                )
                """);
            sentencia.executeUpdate("""
                CREATE TABLE IF NOT EXISTS detalle_venta (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    venta_id INTEGER NOT NULL REFERENCES ventas(id),
                    producto_id INTEGER REFERENCES productos(id) ON DELETE SET NULL,
                    producto TEXT NOT NULL,
                    cantidad INTEGER NOT NULL CHECK (cantidad > 0),
                    precio_centavos INTEGER NOT NULL CHECK (precio_centavos >= 0)
                )
                """);
            sentencia.executeUpdate("CREATE INDEX IF NOT EXISTS idx_detalle_venta ON detalle_venta(venta_id)");
            sentencia.executeUpdate("""
                CREATE TABLE IF NOT EXISTS venta_cobro (
                    venta_id INTEGER PRIMARY KEY REFERENCES ventas(id) ON DELETE CASCADE,
                    cliente_nombre TEXT NOT NULL, cliente_documento TEXT NOT NULL,
                    cliente_telefono TEXT NOT NULL, cliente_correo TEXT NOT NULL,
                    medio TEXT NOT NULL CHECK (medio IN ('EFECTIVO','TARJETA','TRANSFERENCIA','NEQUI','DAVIPLATA')),
                    subtotal_centavos INTEGER NOT NULL CHECK (subtotal_centavos >= 0),
                    descuento_puntos INTEGER NOT NULL CHECK (descuento_puntos BETWEEN 0 AND 10000),
                    recibido_centavos INTEGER NOT NULL CHECK (recibido_centavos >= 0),
                    referencia TEXT NOT NULL
                )
                """);
            sentencia.executeUpdate("""
                CREATE TABLE IF NOT EXISTS venta_anulacion (
                    venta_id INTEGER PRIMARY KEY REFERENCES ventas(id),
                    usuario TEXT NOT NULL REFERENCES usuarios(nombre),
                    motivo TEXT NOT NULL CHECK (length(trim(motivo)) BETWEEN 1 AND 200),
                    fecha TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
                )
                """);
            UsuarioDAO.crearEjemplos(conexion);
            // Solo se cargan ejemplos cuando se crea la tabla por primera vez.
            if (nueva) {
                sentencia.executeUpdate("INSERT INTO productos (nombre, precio, cantidad, categoria_id) VALUES " +
                    "('Cuaderno universitario',6500,25,1),('Lapiz negro',1200,60,1)," +
                    "('Borrador de nata',800,40,1),('Regla 30 cm',2000,18,1)," +
                    "('Carpeta plastica',2500,30,2),('Resma papel carta',22000,8,2)," +
                    "('Grapadora',15000,4,2),('Caja de clips',3500,15,2)," +
                    "('Colores x12',12000,12,3),('Vinilo azul',4500,5,3)," +
                    "('Pincel mediano',3000,3,3),('Cartulina blanca',1500,0,3)");
            }
            conexion.commit();
        }
    }
}
