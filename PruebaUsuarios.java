package edu.uts.inventario;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.Base64;

public class PruebaUsuarios {
    public static void main(String[] args) throws Exception {
        Path carpeta = Files.createTempDirectory("papeleria-usuarios-");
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

    private static void probar() throws SQLException {
        UsuarioDAO dao = new UsuarioDAO();
        Usuario admin = dao.autenticar("admin", "Papeleria2026".toCharArray());
        Usuario consulta = dao.autenticar("consulta", "Consulta2026".toCharArray());
        comprobar(admin != null && consulta != null && dao.listar(admin).size() == 2, "Las dos cuentas iniciales son accesibles");
        rechazar(() -> dao.crear(consulta, "invitado", "Usuario de prueba", Usuario.Rol.CONSULTA, "DemoClave2026".toCharArray()));
        rechazar(() -> dao.listar(consulta));
        comprobar(dao.listar(admin).size() == 2, "El rol Consulta no puede crear ni listar cuentas");

        dao.crear(admin, "  LECTURA.01 ", "Persona de prueba", Usuario.Rol.CONSULTA, "EquipoDemo2026".toCharArray());
        Usuario nuevo = new UsuarioDAO().autenticar("LECTURA.01", "EquipoDemo2026".toCharArray());
        comprobar(nuevo != null && nuevo.nombre().equals("lectura.01") && nuevo.nombreVisible().equals("Persona de prueba")
                && !nuevo.puedeEditar(), "Usuario normalizado y perfil guardado al volver a iniciar sesión");
        comprobar(dao.autenticar("lectura.01", "otra-clave".toCharArray()) == null, "Rechaza una contraseña incorrecta");
        dao.crear(admin, "admin02", "Segundo administrador", Usuario.Rol.ADMIN, "EquipoDemo2026".toCharArray());
        comprobar(dao.autenticar("admin02", "EquipoDemo2026".toCharArray()).puedeEditar(), "La cuenta nueva puede tener rol Administrador");
        try (var c = Conexion.conectar(); var consultaSql = c.createStatement();
             var r = consultaSql.executeQuery("SELECT sal,hash FROM usuarios WHERE nombre IN ('lectura.01','admin02') ORDER BY nombre")) {
            comprobar(r.next(), "Se encuentra la primera cuenta creada");
            String sal = r.getString("sal");
            String hash = r.getString("hash");
            comprobar(r.next() && !sal.equals(r.getString("sal")) && !hash.equals(r.getString("hash"))
                    && Base64.getDecoder().decode(hash).length == 32, "La misma contraseña se guarda con sales y hashes distintos");
        }

        rechazar(() -> dao.crear(admin, "LECTURA.01", "Otro nombre", Usuario.Rol.ADMIN, "EquipoDemo2026".toCharArray()));
        rechazar(() -> dao.crear(admin, "dos espacios", "Otro nombre", Usuario.Rol.ADMIN, "EquipoDemo2026".toCharArray()));
        rechazar(() -> dao.crear(admin, "valido", " ", Usuario.Rol.CONSULTA, "EquipoDemo2026".toCharArray()));
        rechazar(() -> dao.crear(admin, "valido", "Usuario de prueba", Usuario.Rol.CONSULTA, "corta".toCharArray()));
        comprobar(dao.listar(admin).size() == 4 && dao.autenticar("lectura.01", "EquipoDemo2026".toCharArray()).equals(nuevo),
                "Usuario duplicado y datos inválidos se rechazan sin reemplazar perfiles");
        Conexion.iniciarBaseDatos();
        comprobar(dao.listar(admin).size() == 4, "Reabrir la base conserva las cuentas y no repite las cuentas de práctica");
    }

    private interface Operacion { void ejecutar() throws SQLException; }

    private static void rechazar(Operacion operacion) throws SQLException {
        try {
            operacion.ejecutar();
            throw new AssertionError("Se aceptó una operación inválida");
        } catch (IllegalArgumentException esperado) {
            // El llamador comprueba que los perfiles persistidos siguen intactos.
        }
    }

    private static void comprobar(boolean correcto, String mensaje) {
        if (!correcto) throw new AssertionError(mensaje);
        System.out.println("OK - " + mensaje);
    }
}
