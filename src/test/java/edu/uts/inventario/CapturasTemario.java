package edu.uts.inventario;

import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.Window;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import javax.imageio.ImageIO;
import javax.swing.*;

/** Capturas de los formularios reales en una base de demostración temporal. */
public class CapturasTemario {
    private static void guardar(Window ventana, String nombre) throws Exception {
        ventana.validate();
        BufferedImage imagen = new BufferedImage(ventana.getWidth(), ventana.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D grafico = imagen.createGraphics();
        ventana.printAll(grafico);
        grafico.dispose();
        ImageIO.write(imagen, "png", Path.of("capturas", nombre + ".png").toFile());
    }

    private static <T extends Component> T encontrar(Container origen, Class<T> tipo) {
        for (Component c : origen.getComponents()) {
            if (tipo.isInstance(c)) return tipo.cast(c);
            if (c instanceof Container interior) {
                T resultado = encontrar(interior, tipo);
                if (resultado != null) return resultado;
            }
        }
        return null;
    }

    private static void capturarDialogo(JDialog dialogo, String nombre) throws Exception {
        dialogo.setModal(false);
        dialogo.setVisible(true);
        try { guardar(dialogo, nombre); } finally { dialogo.dispose(); }
    }

    public static void main(String[] args) throws Exception {
        Path carpeta = Files.createTempDirectory("papeleria-capturas-");
        Path base = carpeta.resolve("capturas.db");
        System.setProperty("inventario.db", base.toString());
        try {
            Conexion.iniciarBaseDatos();
            try (ProveedorDAO dao = new ProveedorDAO()) {
                dao.guardar(new Proveedor("PR-01", "Papeles Andinos", "Demostración"));
                dao.guardar(new Proveedor("PR-02", "Arte Escolar", "Demostración"));
            }
            Usuario admin = new Usuario("admin", Usuario.Rol.ADMIN);
            Producto p = new ProductoDAO().listar().get(0);
            new MovimientoDAO().registrar(new EntradaStock(p, 7, "Compra de demostración"), admin);
            new MovimientoDAO().registrar(new SalidaStock(p, 7, "Salida de demostración"), admin);
            SwingUtilities.invokeAndWait(() -> {
                try {
                    UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
                    new ControladorSesion().abrir();
                    VistaInicioSesion login = null;
                    for (Window w : Window.getWindows()) if (w instanceof VistaInicioSesion v && v.isShowing()) login = v;
                    if (login == null) throw new AssertionError("No se abrió el login");
                    guardar(login, "Pantalla_Login");
                    encontrar(login, JTextField.class).setText("admin");
                    JPasswordField clave = encontrar(login, JPasswordField.class);
                    clave.setText("no-corresponde");
                    login.getRootPane().getDefaultButton().doClick();
                    if (!login.isShowing()) throw new AssertionError("Se aceptó un login inválido");
                    clave.setText("Papeleria2026");
                    login.getRootPane().getDefaultButton().doClick();
                    VentanaPrincipal principal = null;
                    for (Window w : Window.getWindows()) if (w instanceof VentanaPrincipal v && v.isShowing()) principal = v;
                    if (principal == null || login.isShowing()) throw new AssertionError("El login no abrió el inventario");
                    try {
                        guardar(principal, "Pantalla_Inicial");
                        principal.getJMenuBar().getMenu(1).getItem(0).doClick();
                        guardar(principal, "Pantalla_Productos");
                        capturarDialogo(new VentanaMovimientos(principal, admin), "Pantalla_Movimientos");
                        VentanaReportes reporte = new VentanaReportes(principal, new ProductoDAO().listar());
                        encontrar(reporte, JList.class).setSelectedIndex(2);
                        encontrar(reporte, JCheckBox.class).doClick();
                        for (Component c : encontrar(reporte, JToolBar.class).getComponents()) {
                            if (c instanceof JToggleButton b && "Solo stock bajo".equals(b.getText())) b.doClick();
                        }
                        capturarDialogo(reporte, "Pantalla_Reportes");
                        capturarDialogo(new VentanaProveedores(principal, admin), "Pantalla_Proveedores");
                        probarUsuarios(principal);
                    } finally { principal.dispose(); }
                    System.out.println("OK - Swing: login, alta de cuenta, perfil propio y menú limitado para Consulta.");
                } catch (Exception error) { throw new RuntimeException(error); }
                finally { for (Window w : Window.getWindows()) if (w.isDisplayable()) w.dispose(); }
            });
        } finally {
            Files.deleteIfExists(base);
            Files.deleteIfExists(carpeta);
        }
    }

    private static void probarUsuarios(VentanaPrincipal principal) throws Exception {
        JMenu cuenta = menuCuenta(principal);
        JMenuItem gestionar = buscarOpcion(cuenta, "Administrar usuarios");
        if (gestionar == null) throw new AssertionError("Falta la administración de usuarios para el admin");
        var error = new java.util.concurrent.atomic.AtomicReference<Throwable>();
        SwingUtilities.invokeLater(() -> {
            try {
                VentanaUsuarios usuarios = null;
                for (Window w : principal.getOwnedWindows()) {
                    if (w instanceof VentanaUsuarios v && v.isShowing()) usuarios = v;
                }
                if (usuarios == null) throw new AssertionError("El menú no abrió el formulario de usuarios");
                campo(usuarios, "Usuario", JTextField.class).setText("lectura.demo");
                campo(usuarios, "Nombre visible", JTextField.class).setText("Cuenta de demostración");
                campo(usuarios, "Contraseña", JPasswordField.class).setText("LecturaDemo2026");
                campo(usuarios, "Repite la contraseña", JPasswordField.class).setText("LecturaDemo2026");
                boton(usuarios, "Crear usuario").doClick();
                if (encontrar(usuarios, JTable.class).getRowCount() != 3)
                    throw new AssertionError("La cuenta nueva no aparece en la tabla");
                guardar(usuarios, "Pantalla_Usuarios");
            } catch (Throwable fallo) {
                error.set(fallo);
            } finally {
                for (Window w : principal.getOwnedWindows()) if (w.isShowing()) w.dispose();
            }
        });
        gestionar.doClick();
        if (error.get() != null) throw new AssertionError(error.get());

        new ControladorSesion().abrir();
        VistaInicioSesion login = null;
        for (Window w : Window.getWindows()) if (w instanceof VistaInicioSesion v && v.isShowing()) login = v;
        if (login == null) throw new AssertionError("No se abrió el login para la cuenta nueva");
        encontrar(login, JTextField.class).setText("lectura.demo");
        encontrar(login, JPasswordField.class).setText("LecturaDemo2026");
        login.getRootPane().getDefaultButton().doClick();
        VentanaPrincipal limitada = null;
        for (Window w : Window.getWindows()) if (w instanceof VentanaPrincipal v && v.isShowing() && w != principal) limitada = v;
        if (limitada == null || login.isShowing()) throw new AssertionError("La cuenta nueva no pudo iniciar sesión");
        VentanaPrincipal sesionConsulta = limitada;
        try {
            JMenu menu = menuCuenta(sesionConsulta);
            if (buscarOpcion(menu, "Administrar usuarios") != null)
                throw new AssertionError("Consulta ve opciones administrativas");
            SwingUtilities.invokeLater(() -> {
                try {
                    JDialog perfil = null;
                    for (Window w : sesionConsulta.getOwnedWindows())
                        if (w instanceof JDialog d && d.isShowing() && d.getTitle().equals("Mi perfil")) perfil = d;
                    if (perfil == null || !"Cuenta de demostración".equals(campo(perfil, "Nombre", JTextField.class).getText()))
                        throw new AssertionError("Mi perfil no muestra el nombre de la cuenta nueva");
                    guardar(perfil, "Pantalla_Mi_Perfil");
                } catch (Throwable fallo) {
                    error.set(fallo);
                } finally {
                    for (Window w : sesionConsulta.getOwnedWindows()) if (w.isShowing()) w.dispose();
                }
            });
            buscarOpcion(menu, "Mi perfil").doClick();
            if (error.get() != null) throw new AssertionError(error.get());
        } finally { sesionConsulta.dispose(); }
    }

    private static JMenu menuCuenta(VentanaPrincipal inicio) {
        for (int i = 0; i < inicio.getJMenuBar().getMenuCount(); i++) {
            JMenu menu = inicio.getJMenuBar().getMenu(i);
            if ("Cuenta".equals(menu.getText())) return menu;
        }
        throw new AssertionError("No aparece el menú Cuenta");
    }

    private static JMenuItem buscarOpcion(JMenu menu, String texto) {
        for (int i = 0; i < menu.getItemCount(); i++) {
            JMenuItem item = menu.getItem(i);
            if (item != null && texto.equals(item.getText())) return item;
        }
        return null;
    }

    private static <T extends JComponent> T campo(Container origen, String etiqueta, Class<T> tipo) {
        for (Component c : origen.getComponents()) {
            if (c instanceof JLabel rotulo && etiqueta.equals(rotulo.getText()) && tipo.isInstance(rotulo.getLabelFor()))
                return tipo.cast(rotulo.getLabelFor());
            if (c instanceof Container interior) {
                T valor = campo(interior, etiqueta, tipo);
                if (valor != null) return valor;
            }
        }
        return null;
    }

    private static JButton boton(Container origen, String texto) {
        for (Component c : origen.getComponents()) {
            if (c instanceof JButton b && texto.equals(b.getText())) return b;
            if (c instanceof Container interior) {
                JButton encontrado = boton(interior, texto);
                if (encontrado != null) return encontrado;
            }
        }
        return null;
    }
}
