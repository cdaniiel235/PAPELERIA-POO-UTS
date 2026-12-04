package edu.uts.inventario;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class ReporteInventario {
    private static final String[] CATEGORIAS = {"Escolar", "Oficina", "Arte"};

    public record Fila(String categoria, int productos, long unidades, double valor) { }

    public static List<Fila> resumir(List<Producto> productos, List<String> categorias,
                                    boolean soloBajo, boolean incluirAgotados, int limite) {
        // Cada fila de la matriz pertenece a una categoría. Las columnas cuentan referencias y unidades.
        long[][] cantidades = new long[CATEGORIAS.length][2];
        double[] valores = new double[CATEGORIAS.length];
        for (Producto p : productos) {
            if ((soloBajo && !p.tieneStockBajo(limite)) || (!incluirAgotados && p.getCantidad() == 0)) continue;
            int indice = p.getCategoriaId() - 1;
            cantidades[indice][0]++;
            cantidades[indice][1] += p.getCantidad();
            valores[indice] += p.calcularValorTotal();
        }
        List<Fila> filas = new ArrayList<>();
        for (int i = 0; i < CATEGORIAS.length; i++) {
            if (categorias.isEmpty() || categorias.contains(CATEGORIAS[i])) {
                filas.add(new Fila(CATEGORIAS[i], (int) cantidades[i][0], cantidades[i][1], valores[i]));
            }
        }
        return filas;
    }

    public static void exportar(Path archivo, List<Fila> filas) throws IOException {
        try (BufferedWriter escritor = Files.newBufferedWriter(archivo)) {
            escritor.write("Categoria,Productos,Unidades,Valor_COP");
            for (Fila fila : filas) {
                escritor.newLine();
                escritor.write(fila.categoria() + "," + fila.productos() + "," + fila.unidades() + "," + fila.valor());
            }
        }
    }
}
