package edu.uts.inventario;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import javax.imageio.ImageIO;
import javax.swing.*;
import java.lang.reflect.Field;

/** Renderiza los componentes reales de Swing y verifica busqueda y seleccion. */
public class CapturarPantallas {
    private static Object campo(Object ventana, String nombre) throws Exception {
        Field f = VentanaPrincipal.class.getDeclaredField(nombre); f.setAccessible(true); return f.get(ventana);
    }
    private static void captura(VentanaPrincipal v, String nombre) throws Exception {
        BufferedImage imagen = new BufferedImage(v.getWidth(),v.getHeight(),BufferedImage.TYPE_INT_RGB);
        Graphics2D g=imagen.createGraphics(); v.printAll(g); g.dispose();
        ImageIO.write(imagen,"png",Path.of("capturas",nombre+".png").toFile());
    }
    public static void main(String[] args) throws Exception {
        Conexion.iniciarBaseDatos();
        SwingUtilities.invokeAndWait(() -> {
            VentanaPrincipal v=null;
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
                v=new VentanaPrincipal(); v.setVisible(true); v.validate();
                captura(v,"Pantalla_Inicial");
                v.getJMenuBar().getMenu(1).getItem(0).doClick();
                captura(v,"Pantalla_Productos");
                JTextField buscar=(JTextField)campo(v,"campoBuscar");
                JTable tabla=(JTable)campo(v,"tabla");
                buscar.setText("Arte");
                if(tabla.getRowCount()!=4) throw new AssertionError("Filtro categoria");
                tabla.setRowSelectionInterval(0,0);
                if(!((JTextField)campo(v,"campoNombre")).getText().equals("Colores x12"))
                    throw new AssertionError("Seleccion de fila filtrada");
                captura(v,"Pantalla_Busqueda");
                buscar.setText("[sin resultado]");
                if(tabla.getRowCount()!=0) throw new AssertionError("Busqueda literal sin resultados");
                buscar.setText(""); tabla.getRowSorter().toggleSortOrder(1);
                tabla.setRowSelectionInterval(0,0);
                if(!((JTextField)campo(v,"campoNombre")).getText().equals("Borrador de nata"))
                    throw new AssertionError("Seleccion ordenada");
                System.out.println("OK - Interfaz: filtro categoria, seleccion filtrada, busqueda literal y seleccion ordenada.");
                System.out.println("OK - Tres capturas renderizadas de la ventana real de Swing.");
            } catch(Exception e) { throw new RuntimeException(e); }
            finally { if(v!=null) v.dispose(); }
        });
    }
}
