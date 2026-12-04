package edu.uts.inventario;

import java.awt.Component;
import java.awt.Container;
import java.awt.Robot;
import java.awt.Window;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.swing.*;
import javax.imageio.ImageIO;

public class ProbarSustentacion {
    private static VentanaPrincipal ventana;

    private static <T> T campo(String nombre, Class<T> tipo) {
        return campo(ventana, nombre, tipo);
    }

    private static <T> T campo(Object origen, String nombre, Class<T> tipo) {
        try {
            Field f = origen.getClass().getDeclaredField(nombre);
            f.setAccessible(true);
            return tipo.cast(f.get(origen));
        } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }

    private static void verificar(boolean resultado, String mensaje) {
        if (!resultado) throw new AssertionError(mensaje);
    }

    private static JButton boton(Container raiz, String texto) {
        for (Component c : raiz.getComponents()) {
            if (c instanceof JButton b && texto.equals(b.getText())) return b;
            if (c instanceof Container contenedor) {
                JButton encontrado = boton(contenedor, texto);
                if (encontrado != null) return encontrado;
            }
        }
        return null;
    }

    private static void pulsar(String texto, int... respuestas) {
        pulsar(ventana, texto, respuestas);
    }

    private static void pulsar(Window raiz, String texto, int... respuestas) {
        JButton accion = boton(raiz, texto);
        if (respuestas.length == 0) { accion.doClick(); return; }
        java.util.Set<Window> vistos = new java.util.HashSet<>();
        int[] indice = {0};
        int[] intentos = {0};
        Timer timer = new Timer(100, evento -> {
            intentos[0]++;
            for (Window w : Window.getWindows()) {
                if (indice[0] == respuestas.length) return;
                if (!(w instanceof JDialog dialogo) || !dialogo.isShowing() || dialogo.getOwner() != raiz) continue;
                if (intentos[0] >= 30) {
                    dialogo.dispose();
                } else if (vistos.add(w)) {
                    for (Component c : dialogo.getContentPane().getComponents()) {
                        if (c instanceof JOptionPane panel) panel.setValue(respuestas[indice[0]++]);
                    }
                }
            }
        });
        timer.start();
        try { accion.doClick(); }
        finally { timer.stop(); }
        verificar(indice[0] == respuestas.length, "Respuesta de dialogo: " + texto);
    }

    private static void abrir() {
        ventana = new VentanaPrincipal();
        ventana.setVisible(true);
        ventana.getJMenuBar().getMenu(1).getItem(0).doClick();
    }

    public static void main(String[] args) throws Exception {
        Path carpeta = Files.createTempDirectory("sustentacion-papeleria-");
        Path base = carpeta.resolve("ensayo.db");
        System.setProperty("inventario.db", base.toString());
        try {
            probar();
        } finally {
            if (ventana != null) SwingUtilities.invokeAndWait(() -> ventana.dispose());
            Files.deleteIfExists(base);
            Files.deleteIfExists(carpeta);
        }
    }

    private static void probar() throws Exception {
        Conexion.iniciarBaseDatos();
        Robot robot = new Robot();
        SwingUtilities.invokeAndWait(() -> {
            abrir();
            campo("campoBuscar", JTextField.class).requestFocusInWindow();
        });
        robot.waitForIdle();
        try {
            SwingUtilities.invokeAndWait(() -> campo("campoBuscar", JTextField.class).requestFocusInWindow());
            robot.waitForIdle();
            SwingUtilities.invokeAndWait(() -> {
                JTextField buscar = campo("campoBuscar", JTextField.class);
                verificar(buscar.hasFocus(), "Foco inicial del buscador");
                buscar.setText("Ar");
            });
            robot.waitForIdle();
            SwingUtilities.invokeAndWait(() -> {
                JTextField buscar = campo("campoBuscar", JTextField.class);
                JTable tabla = campo("tabla", JTable.class);
                verificar(buscar.hasFocus(), "La busqueda debe conservar el foco despues de escribir");
                buscar.setText("Arte");
                verificar(tabla.getRowCount() == 4, "Cuatro resultados de Arte");
                pulsar("Mostrar todos");
                campo("campoNombre", JTextField.class).setText("Cuaderno de prueba");
                campo("campoPrecio", JTextField.class).setText("5500");
                campo("campoCantidad", JTextField.class).setText("20");
                pulsar("Guardar", JOptionPane.OK_OPTION);
                verificar(campo("resumen", JLabel.class).getText().startsWith("13 productos | 240 unidades"), "Guardar desde el formulario");
                buscar.setText("Cuaderno de prueba");
                verificar(tabla.getRowCount() == 1, "Buscar desde el formulario");
                tabla.setRowSelectionInterval(0, 0);
                campo("campoCantidad", JTextField.class).setText("15");
                pulsar("Actualizar", JOptionPane.OK_OPTION);
                verificar(campo("resumen", JLabel.class).getText().startsWith("13 productos | 235 unidades"), "Actualizar desde el formulario");
                ventana.dispose();
                abrir();
                campo("campoBuscar", JTextField.class).setText("Cuaderno de prueba");
                tabla = campo("tabla", JTable.class);
                verificar(tabla.getRowCount() == 1 && tabla.getValueAt(0, 3).equals(15), "Dato conservado al abrir la ventana de nuevo");
                tabla.setRowSelectionInterval(0, 0);
                pulsar("Eliminar", JOptionPane.NO_OPTION);
                verificar(tabla.getRowCount() == 1, "Cancelar borrado");
                pulsar("Eliminar", JOptionPane.YES_OPTION, JOptionPane.OK_OPTION);
                verificar(tabla.getRowCount() == 0, "Confirmar borrado");
                verificar(campo("resumen", JLabel.class).getText().startsWith("12 productos | 220 unidades"), "Totales iniciales restaurados");
            });
            System.out.println("OK - Sustentacion en Swing: foco, filtro, guardar, actualizar, reabrir, cancelar y confirmar borrado.");
            SwingUtilities.invokeAndWait(ProbarSustentacion::probarVentas);
        } finally { SwingUtilities.invokeAndWait(() -> ventana.dispose()); }
    }

    private static void probarVentas() {
        JMenuItem abrir = null;
        for (int i = 0; i < ventana.getJMenuBar().getMenuCount(); i++) {
            JMenu menu = ventana.getJMenuBar().getMenu(i);
            if ("Ventas".equals(menu.getText())) abrir = menu.getItem(0);
        }
        verificar(abrir != null, "La ventana principal ofrece un menú de ventas");
        java.util.concurrent.atomic.AtomicReference<Throwable> error = new java.util.concurrent.atomic.AtomicReference<>();
        SwingUtilities.invokeLater(() -> {
            try {
                VentanaVentas venta = null;
                for (Window w : ventana.getOwnedWindows()) {
                    if (w instanceof VentanaVentas candidata && candidata.isShowing()) venta = candidata;
                }
                verificar(venta != null, "El menú abre la ventana de ventas");
                JTextField buscar = campo(venta, "buscar", JTextField.class);
                JTable productos = campo(venta, "tablaCatalogo", JTable.class);
                JSpinner cantidad = campo(venta, "cantidad", JSpinner.class);
                buscar.setText("Cuaderno universitario");
                verificar(productos.getRowCount() == 1, "El buscador filtra el catálogo");
                productos.setRowSelectionInterval(0, 0);
                cantidad.setValue(2);
                pulsar(venta, "Agregar al carrito");
                JTable carrito = campo(venta, "tablaCarrito", JTable.class);
                verificar(carrito.getRowCount() == 1 && carrito.getValueAt(0, 1).equals(2), "El carrito conserva las dos unidades");
                capturar(venta, "Pantalla_Ventas");
                usarCobro(venta, false);
                verificar(new VentaDAO().listar().isEmpty() && carrito.getRowCount() == 1, "Cancelar conserva el carrito");
                usarCobro(venta, true);
                JTable historial = campo(venta, "tablaHistorial", JTable.class);
                verificar(historial.getRowCount() == 1 && historial.getSelectedRow() == 0, "Historial selecciona la venta guardada");
                Venta guardada = new VentaDAO().listar().get(0);
                verificar(guardada.totalCentavos() == 1_170_000L && guardada.cobro().cambioCentavos() == 830_000L,
                        "Venta con 10% de descuento por $11.700 y $8.300 de cambio");
                verificar(new ProductoDAO().listar().get(0).getCantidad() == 23, "Quedan 23 cuadernos después de la venta");
                capturar(venta, "Pantalla_Historial_Ventas");
                probarAnulacion(venta);
                verificar("Anulada".equals(historial.getValueAt(0, 6)), "El historial muestra el estado Anulada");
                verificar(new ProductoDAO().listar().get(0).getCantidad() == 25, "La anulación devuelve las dos unidades");
                capturar(venta, "Pantalla_Anulacion");
                JTabbedPane pestañas = campo(venta, "pestanas", JTabbedPane.class);
                pestañas.setSelectedIndex(pestañas.indexOfTab("Resumen de ventas"));
                PanelResumenVentas resumen = (PanelResumenVentas) pestañas.getSelectedComponent();
                String totales = campo(resumen, "estado", JLabel.class).getText();
                verificar(totales.contains("Vigentes: 0") && totales.contains("Anuladas: 1"),
                        "Resumen excluye el valor de la venta anulada");
                capturar(venta, "Pantalla_Resumen_Ventas");
            } catch (Throwable fallo) {
                error.set(fallo);
            } finally {
                for (Window w : ventana.getOwnedWindows()) if (w.isShowing()) w.dispose();
            }
        });
        abrir.doClick();
        if (error.get() != null) throw new AssertionError(error.get());
        System.out.println("OK - Swing de ventas: carrito, cobro, historial, anulacion, devolucion de stock y resumen.");
    }

    private static void probarAnulacion(VentanaVentas venta) {
        java.util.Set<Window> respondidas = new java.util.HashSet<>();
        int[] intentos = {0};
        Timer timer = new Timer(100, e -> {
            intentos[0]++;
            for (Window w : venta.getOwnedWindows()) {
                if (!(w instanceof JDialog dialogo) || !dialogo.isShowing()) continue;
                if (intentos[0] > 30) {
                    dialogo.dispose();
                    continue;
                }
                if (!respondidas.add(w)) continue;
                for (Component c : dialogo.getContentPane().getComponents()) {
                    if (c instanceof JOptionPane panel) {
                        if (panel.getWantsInput()) panel.setInputValue("Compra duplicada de prueba");
                        panel.setValue(JOptionPane.YES_OPTION);
                    }
                }
            }
        });
        timer.start();
        try {
            pulsar(venta, "Anular venta");
        } finally {
            timer.stop();
        }
        verificar(respondidas.size() == 2, "Se registró el motivo y se confirmó la anulación");
    }

    private static void usarCobro(VentanaVentas venta, boolean confirmar) {
        java.util.concurrent.atomic.AtomicReference<Throwable> error = new java.util.concurrent.atomic.AtomicReference<>();
        SwingUtilities.invokeLater(() -> {
            for (Window w : venta.getOwnedWindows()) {
                if (!(w instanceof DialogoCobro cobro) || !cobro.isShowing()) continue;
                try {
                    if (!confirmar) {
                        pulsar(cobro, "Volver al carrito");
                        return;
                    }
                    campo(cobro, "nombre", JTextField.class).setText("Cliente Demo");
                    campo(cobro, "correo", JTextField.class).setText("demo@example.test");
                    campo(cobro, "descuento", JTextField.class).setText("10");
                    campo(cobro, "recibido", JTextField.class).setText("10000");
                    pulsar(cobro, "Guardar venta");
                    verificar(cobro.isShowing(), "El efectivo insuficiente mantiene abierto el formulario");
                    campo(cobro, "recibido", JTextField.class).setText("20000");
                    capturar(cobro, "Pantalla_Cobro");
                    pulsar(cobro, "Guardar venta");
                    verificar(!cobro.isShowing(), "El formulario acepta el cobro válido");
                } catch (Throwable fallo) {
                    error.set(fallo);
                    cobro.dispose();
                }
                return;
            }
            error.set(new AssertionError("No se abrió el formulario de cobro"));
        });
        if (confirmar) pulsar(venta, "Continuar al cobro", JOptionPane.OK_OPTION);
        else pulsar(venta, "Continuar al cobro");
        if (error.get() != null) throw new AssertionError(error.get());
    }

    private static void capturar(Window w, String nombre) throws java.io.IOException {
        if (!Boolean.getBoolean("inventario.capturas")) return;
        Path directorio = Files.createDirectories(Path.of("capturas"));
        BufferedImage imagen = new BufferedImage(w.getWidth(), w.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = imagen.createGraphics();
        w.printAll(g);
        g.dispose();
        ImageIO.write(imagen, "png", directorio.resolve(nombre + ".png").toFile());
    }
}
