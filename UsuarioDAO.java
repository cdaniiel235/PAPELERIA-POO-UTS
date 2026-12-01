package edu.uts.inventario;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import java.util.Locale;
import java.util.ArrayList;
import java.util.List;
import java.sql.*;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Administra perfiles y valida contraseñas sin almacenarlas en texto. */
public class UsuarioDAO {
    private static final int ITERACIONES = 120_000;

    static void crearEjemplos(Connection conexion) throws SQLException {
        try (Statement consulta = conexion.createStatement();
             ResultSet registros = consulta.executeQuery("SELECT COUNT(*) FROM usuarios")) {
            if (registros.next() && registros.getInt(1) != 0) return;
        }
        insertarEjemplo(conexion, new Usuario("admin", Usuario.Rol.ADMIN, "Administrador de práctica"), "Papeleria2026");
        insertarEjemplo(conexion, new Usuario("consulta", Usuario.Rol.CONSULTA, "Consulta de práctica"), "Consulta2026");
    }

    private static void insertarEjemplo(Connection c, Usuario usuario, String clave) throws SQLException {
        char[] caracteres = clave.toCharArray();
        try { insertar(c, usuario, caracteres); }
        finally { Arrays.fill(caracteres, '\0'); }
    }

    public void crear(Usuario administrador, String nombre, String nombreVisible, Usuario.Rol rol, char[] clave)
            throws SQLException {
        exigirAdministrador(administrador);
        String usuario = normalizar(nombre);
        String perfil = nombreVisible.strip();
        if (!usuario.matches("[a-z0-9][a-z0-9._-]{2,29}"))
            throw new IllegalArgumentException("Usa de 3 a 30 caracteres en el usuario. Admite letras, números, puntos, guiones y guion bajo.");
        if (perfil.length() < 2 || perfil.length() > 100 || perfil.codePoints().anyMatch(Character::isISOControl)
                || perfil.contains("<") || perfil.contains(">"))
            throw new IllegalArgumentException("Escribe un nombre visible válido de 2 a 100 caracteres.");
        if (rol == null) throw new IllegalArgumentException("Selecciona el rol.");
        if (clave.length < 8 || clave.length > 128 || soloEspacios(clave))
            throw new IllegalArgumentException("La contraseña debe tener entre 8 y 128 caracteres y no puede estar en blanco.");
        try (Connection c = Conexion.conectar()) {
            insertar(c, new Usuario(usuario, rol, perfil), clave);
        }
    }

    public List<Usuario> listar(Usuario administrador) throws SQLException {
        exigirAdministrador(administrador);
        List<Usuario> perfiles = new ArrayList<>();
        try (Connection c = Conexion.conectar(); Statement consulta = c.createStatement();
             ResultSet r = consulta.executeQuery("SELECT nombre, rol, nombre_visible FROM usuarios ORDER BY nombre")) {
            while (r.next()) perfiles.add(leerPerfil(r));
        }
        return perfiles;
    }

    private static void exigirAdministrador(Usuario usuario) {
        if (!usuario.puedeEditar())
            throw new IllegalArgumentException("Solo el administrador puede gestionar usuarios.");
    }

    private static boolean soloEspacios(char[] clave) {
        for (char caracter : clave) if (!Character.isWhitespace(caracter)) return false;
        return true;
    }

    private static String normalizar(String nombre) { return nombre.strip().toLowerCase(Locale.ROOT); }

    private static void insertar(Connection c, Usuario usuario, char[] clave) throws SQLException {
        byte[] sal = new byte[16];
        new SecureRandom().nextBytes(sal);
        try (PreparedStatement ps = c.prepareStatement("""
            INSERT INTO usuarios(nombre, sal, hash, rol, nombre_visible)
            VALUES (?, ?, ?, ?, ?) ON CONFLICT(nombre) DO NOTHING
            """)) {
            Base64.Encoder encoder = Base64.getEncoder();
            ps.setString(1, usuario.nombre());
            ps.setString(2, encoder.encodeToString(sal));
            ps.setString(3, encoder.encodeToString(derivar(clave, sal)));
            ps.setString(4, usuario.rol().name());
            ps.setString(5, usuario.nombreVisible());
            if (ps.executeUpdate() != 1) throw new IllegalArgumentException("Ese nombre de usuario ya existe.");
        }
    }

    public Usuario autenticar(String nombre, char[] clave) throws SQLException {
        try (Connection c = Conexion.conectar();
             PreparedStatement ps = c.prepareStatement("SELECT nombre, sal, hash, rol, nombre_visible FROM usuarios WHERE nombre=?")) {
            ps.setString(1, normalizar(nombre));
            try (ResultSet r = ps.executeQuery()) {
                if (!r.next()) return null;
                Base64.Decoder decoder = Base64.getDecoder();
                byte[] calculado = derivar(clave, decoder.decode(r.getString("sal")));
                if (!MessageDigest.isEqual(calculado, decoder.decode(r.getString("hash")))) return null;
                return leerPerfil(r);
            }
        }
    }

    private static Usuario leerPerfil(ResultSet r) throws SQLException {
        String nombre = r.getString("nombre");
        String perfil = r.getString("nombre_visible");
        return new Usuario(nombre, Usuario.Rol.valueOf(r.getString("rol")), perfil.isBlank() ? nombre : perfil);
    }

    private static byte[] derivar(char[] clave, byte[] sal) {
        PBEKeySpec spec = new PBEKeySpec(clave, sal, ITERACIONES, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (java.security.GeneralSecurityException e) {
            throw new IllegalStateException("No se pudo verificar la contraseña", e);
        } finally {
            spec.clearPassword();
        }
    }
}
