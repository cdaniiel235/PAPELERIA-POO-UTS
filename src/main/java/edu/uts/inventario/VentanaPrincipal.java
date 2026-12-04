package edu.uts.inventario;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;

/** Ventana Swing con un menu y el CRUD basico de productos. */
public class VentanaPrincipal extends JFrame {
    private final Usuario usuario;

    private final ProductoDAO productoDAO = new ProductoDAO();
    private final CardLayout tarjetas = new CardLayout();
    private final JPanel contenido = new JPanel(tarjetas);

    private final JTextField campoNombre = new JTextField();
    private final JTextField campoPrecio = new JTextField();
    private final JTextField campoCantidad = new JTextField();
    private final JComboBox<String> campoCategoria =
            new JComboBox<>(new String[]{"Escolar", "Oficina", "Arte"});

    private final DefaultTableModel modeloTabla = new DefaultTableModel(
            new Object[]{"ID", "Nombre", "Precio", "Cantidad", "Categoria"}, 0) {
        @Override
        public boolean isCellEditable(int fila, int columna) { return false; }
        @Override
        public Class<?> getColumnClass(int columna) {
            return switch (columna) {
                case 0, 3 -> Integer.class;
                case 2 -> Double.class;
                default -> String.class;
            };
        }
    };
    private final JTable tabla = new JTable(modeloTabla);
    private int idSeleccionado = -1;
    private final JTextField campoBuscar = new JTextField(22);
    private final JLabel resumen = new JLabel();
    private final JLabel resumenInicio = new JLabel();
    private final javax.swing.table.TableRowSorter<DefaultTableModel> ordenador =
            new javax.swing.table.TableRowSorter<>(modeloTabla);

    VentanaPrincipal() { this(new Usuario("admin", Usuario.Rol.ADMIN)); }

    public VentanaPrincipal(Usuario usuario) {
        this.usuario = usuario;
        setTitle("Inventario de Papeleria - Proyecto POO");
        setIconImage(crearLogo());
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1050, 740);
        setMinimumSize(new java.awt.Dimension(1000, 700));
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        JLabel titulo = new JLabel("PAPELERIA | INVENTARIO", SwingConstants.CENTER);
        titulo.setIcon(new javax.swing.ImageIcon(crearLogo()));
        titulo.setIconTextGap(12);
        titulo.setFont(new Font("SansSerif", Font.BOLD, 22));
        titulo.setForeground(new Color(25, 63, 100));
        titulo.setBorder(BorderFactory.createEmptyBorder(20, 5, 16, 5));
        add(titulo, BorderLayout.NORTH);

        crearMenu();
        contenido.add(crearInicio(), "inicio");
        contenido.add(crearProductos(), "productos");
        add(contenido, BorderLayout.CENTER);

        JLabel pie = new JLabel("Sesión: " + usuario.nombre() + " (" + usuario.rol() + ") · Proyecto POO - UTS", SwingConstants.CENTER);
        pie.setBorder(BorderFactory.createEmptyBorder(10, 0, 12, 0));
        add(pie, BorderLayout.SOUTH);
        cargarProductos();
        tarjetas.show(contenido, "inicio");
    }

    /** Logo sencillo de la papeleria, dibujado sin archivos externos. */
    private java.awt.image.BufferedImage crearLogo() {
        java.awt.image.BufferedImage logo = new java.awt.image.BufferedImage(
                34, 34, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D g = logo.createGraphics();
        g.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING,
                java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(25, 63, 100));
        g.fillRoundRect(0, 0, 34, 34, 8, 8);
        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.BOLD, 25));
        g.drawString("P", 9, 26);
        g.dispose();
        return logo;
    }

    private void crearMenu() {
        JMenuBar barra = new JMenuBar();
        JMenu inicio = new JMenu("Inicio");
        JMenuItem irInicio = new JMenuItem("Ver inicio");
        irInicio.addActionListener(e -> { cargarProductos(); tarjetas.show(contenido, "inicio"); });
        inicio.add(irInicio);

        JMenu productos = new JMenu("Productos");
        JMenuItem verProductos = new JMenuItem("Gestionar productos");
        verProductos.addActionListener(e -> {
            cargarProductos();
            tarjetas.show(contenido, "productos");
        });
        productos.add(verProductos);
        JMenuItem buscar = new JMenuItem("Buscar producto…");
        buscar.addActionListener(e -> {
            cargarProductos();
            tarjetas.show(contenido, "productos");
            String texto = JOptionPane.showInputDialog(this, "Escribe un nombre o una categoría:", campoBuscar.getText());
            if (texto != null) campoBuscar.setText(texto);
        });
        productos.add(buscar);

        JMenu herramientas = new JMenu("Inventario");
        JMenuItem movimientos = new JMenuItem("Movimientos de stock");
        movimientos.addActionListener(e -> {
            try {
                new VentanaMovimientos(this, usuario).setVisible(true);
                cargarProductos();
            } catch (SQLException error) { mostrarError(error.getMessage()); }
        });
        JMenuItem proveedores = new JMenuItem("Proveedores (JPA)");
        proveedores.addActionListener(e -> {
            try { new VentanaProveedores(this, usuario).setVisible(true); }
            catch (jakarta.persistence.PersistenceException error) { mostrarError("No se pudo abrir el catálogo JPA."); }
        });
        JMenuItem reportes = new JMenuItem("Reporte por categoría");
        reportes.addActionListener(e -> {
            try { new VentanaReportes(this, productoDAO.listar()).setVisible(true); }
            catch (SQLException error) { mostrarError(error.getMessage()); }
        });
        herramientas.add(movimientos); herramientas.add(proveedores); herramientas.add(reportes);

        JMenu ventas = new JMenu("Ventas");
        JMenuItem abrirVentas = new JMenuItem(usuario.puedeEditar() ? "Carrito e historial" : "Historial");
        abrirVentas.addActionListener(e -> {
            try {
                new VentanaVentas(this, usuario).setVisible(true);
                cargarProductos();
            } catch (SQLException error) { mostrarError("No se pudo abrir Ventas: " + error.getMessage()); }
        });
        ventas.add(abrirVentas);

        JMenu ayuda = new JMenu("Ayuda");
        JMenuItem acerca = new JMenuItem("Acerca de");
        acerca.addActionListener(e -> JOptionPane.showMessageDialog(this,
                "Sistema de Inventario de Papeleria\n" +
                "Proyecto sencillo en Java Swing y SQLite\n" +
                "Asignatura: Programacion Orientada a Objetos - UTS",
                "Acerca del proyecto", JOptionPane.INFORMATION_MESSAGE));
        ayuda.add(acerca);

        JMenu salir = new JMenu("Salir");
        JMenuItem cerrar = new JMenuItem("Cerrar programa");
        cerrar.addActionListener(e -> {
            int opcion = JOptionPane.showConfirmDialog(this,
                    "¿Deseas salir del programa?", "Salir", JOptionPane.YES_NO_OPTION);
            if (opcion == JOptionPane.YES_OPTION) {
                JOptionPane.showMessageDialog(this, "Sesion finalizada. Los cambios quedaron guardados.");
                dispose();
            }
        });
        salir.add(cerrar);
        JMenuItem cerrarSesion = new JMenuItem("Cerrar sesión");
        cerrarSesion.addActionListener(e -> {
            dispose();
            new ControladorSesion().abrir();
        });
        salir.add(cerrarSesion);

        JMenu cuenta = new JMenu("Cuenta");
        JMenuItem miPerfil = new JMenuItem("Mi perfil");
        miPerfil.addActionListener(e -> PerfilUsuario.mostrar(this, "Mi perfil", usuario));
        cuenta.add(miPerfil);
        if (usuario.puedeEditar()) {
            JMenuItem usuarios = new JMenuItem("Administrar usuarios");
            usuarios.addActionListener(e -> {
                try { new VentanaUsuarios(this, usuario).setVisible(true); }
                catch (SQLException | IllegalArgumentException error) { mostrarError("No se pudo abrir la lista de usuarios."); }
            });
            cuenta.add(usuarios);
        }

        barra.add(inicio);
        barra.add(productos);
        barra.add(herramientas);
        barra.add(ventas);
        barra.add(cuenta);
        barra.add(ayuda);
        barra.add(salir);
        setJMenuBar(barra);
    }

    private JPanel crearInicio() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(65, 50, 40, 50));
        JLabel saludo = new JLabel("Bienvenido al sistema de inventario");
        saludo.setFont(new Font("SansSerif", Font.BOLD, 25));
        saludo.setAlignmentX(CENTER_ALIGNMENT);
        JLabel explicacion = new JLabel("Aqui puedes registrar, consultar, modificar y eliminar productos.");
        explicacion.setFont(new Font("SansSerif", Font.PLAIN, 16));
        explicacion.setAlignmentX(CENTER_ALIGNMENT);
        JButton entrar = new JButton("Ir a productos");
        entrar.setAlignmentX(CENTER_ALIGNMENT);
        entrar.addActionListener(e -> {
            cargarProductos();
            tarjetas.show(contenido, "productos");
        });
        panel.add(saludo);
        panel.add(Box.createVerticalStrut(22));
        panel.add(explicacion);
        panel.add(Box.createVerticalStrut(32));
        panel.add(entrar);
        panel.add(Box.createVerticalStrut(28));
        resumenInicio.setAlignmentX(CENTER_ALIGNMENT);
        panel.add(resumenInicio);
        JLabel aviso = new JLabel("Precios en pesos colombianos. Stock bajo: 5 unidades o menos.");
        aviso.setAlignmentX(CENTER_ALIGNMENT);
        panel.add(Box.createVerticalStrut(16));
        panel.add(aviso);
        return panel;
    }

    private JPanel crearProductos() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 24, 16, 24));

        JPanel datos = new JPanel(new GridLayout(2, 4, 10, 6));
        datos.setBorder(BorderFactory.createTitledBorder("Datos del producto"));
        datos.add(new JLabel("Nombre"));
        datos.add(new JLabel("Precio unitario COP"));
        datos.add(new JLabel("Cantidad"));
        datos.add(new JLabel("Categoria"));
        datos.add(campoNombre);
        datos.add(campoPrecio);
        datos.add(campoCantidad);
        datos.add(campoCategoria);

        JPanel botones = new JPanel();
        JButton guardar = new JButton("Guardar");
        JButton actualizar = new JButton("Actualizar");
        JButton eliminar = new JButton("Eliminar");
        JButton limpiar = new JButton("Limpiar");
        guardar.addActionListener(e -> guardar());
        actualizar.addActionListener(e -> actualizar());
        eliminar.addActionListener(e -> eliminar());
        boolean edita = usuario.puedeEditar();
        guardar.setEnabled(edita); actualizar.setEnabled(edita); eliminar.setEnabled(edita);
        campoNombre.setEditable(edita); campoPrecio.setEditable(edita); campoCantidad.setEditable(edita);
        campoCategoria.setEnabled(edita);
        limpiar.addActionListener(e -> {
            limpiar();
            campoNombre.requestFocusInWindow();
        });
        botones.add(guardar);
        botones.add(actualizar);
        botones.add(eliminar);
        botones.add(limpiar);

        JPanel superior = new JPanel(new BorderLayout(0, 10));
        superior.add(datos, BorderLayout.CENTER);
        superior.add(botones, BorderLayout.SOUTH);
        JPanel busqueda = new JPanel();
        busqueda.add(new JLabel("Buscar nombre o categoria:"));
        busqueda.add(campoBuscar);
        JButton mostrarTodos = new JButton("Mostrar todos");
        mostrarTodos.addActionListener(e -> {
            campoBuscar.setText("");
            cargarProductos();
        });
        busqueda.add(mostrarTodos);
        JPanel cabecera = new JPanel(new BorderLayout());
        cabecera.add(superior, BorderLayout.NORTH);
        cabecera.add(busqueda, BorderLayout.SOUTH);
        panel.add(cabecera, BorderLayout.NORTH);
        tabla.setRowSorter(ordenador);
        javax.swing.JPopupMenu menuTabla = new javax.swing.JPopupMenu();
        JMenuItem actualizarLista = new JMenuItem("Actualizar lista");
        actualizarLista.addActionListener(e -> cargarProductos());
        menuTabla.add(actualizarLista);
        tabla.setComponentPopupMenu(menuTabla);
        campoBuscar.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { filtrar(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { filtrar(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { filtrar(); }
        });

        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setRowHeight(26);
        tabla.getTableHeader().setReorderingAllowed(false);
        tabla.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int filaVisible = tabla.getSelectedRow();
                if (filaVisible == -1) {
                    idSeleccionado = -1;
                    return;
                }
                int fila = tabla.convertRowIndexToModel(filaVisible);
                idSeleccionado = (int) modeloTabla.getValueAt(fila, 0);
                campoNombre.setText(modeloTabla.getValueAt(fila, 1).toString());
                campoPrecio.setText(modeloTabla.getValueAt(fila, 2).toString());
                campoCantidad.setText(modeloTabla.getValueAt(fila, 3).toString());
                campoCategoria.setSelectedItem(modeloTabla.getValueAt(fila, 4));
            }
        });
        panel.add(new JScrollPane(tabla), BorderLayout.CENTER);
        resumen.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));
        panel.add(resumen, BorderLayout.SOUTH);
        return panel;
    }

    private Producto leerFormulario() {
        String nombre = campoNombre.getText().trim();
        if (nombre.isEmpty()) throw new IllegalArgumentException("Escribe el nombre del producto.");
        if (nombre.length() > 100) throw new IllegalArgumentException("El nombre es demasiado largo.");

        double precio;
        int cantidad;
        try {
            precio = Double.parseDouble(campoPrecio.getText().trim().replace(',', '.'));
            cantidad = Integer.parseInt(campoCantidad.getText().trim());
        } catch (NumberFormatException error) {
            throw new IllegalArgumentException("Precio y cantidad deben ser numeros validos.");
        }
        if (!Double.isFinite(precio) || precio < 0 || cantidad < 0) {
            throw new IllegalArgumentException("Precio y cantidad no pueden ser negativos.");
        }
        return new Producto(idSeleccionado, nombre, precio, cantidad,
                campoCategoria.getSelectedIndex() + 1);
    }

    private void guardar() {
        try {
            Producto producto = leerFormulario();
            productoDAO.guardar(producto);
            JOptionPane.showMessageDialog(this, "Producto registrado correctamente.");
            cargarProductos();
            limpiar();
        } catch (IllegalArgumentException | SQLException error) {
            mostrarError(error.getMessage());
        }
    }

    private void actualizar() {
        if (idSeleccionado == -1) {
            mostrarError("Selecciona un producto de la tabla.");
            return;
        }
        try {
            productoDAO.actualizar(leerFormulario());
            JOptionPane.showMessageDialog(this, "Producto actualizado correctamente.");
            cargarProductos();
            limpiar();
        } catch (IllegalArgumentException | SQLException error) {
            mostrarError(error.getMessage());
        }
    }

    private void eliminar() {
        if (idSeleccionado == -1) {
            mostrarError("Selecciona un producto de la tabla.");
            return;
        }
        int respuesta = JOptionPane.showConfirmDialog(this,
                "¿Eliminar el producto seleccionado?", "Confirmar", JOptionPane.YES_NO_OPTION);
        if (respuesta == JOptionPane.YES_OPTION) {
            try {
                productoDAO.eliminar(idSeleccionado);
                JOptionPane.showMessageDialog(this, "Producto eliminado correctamente.");
                cargarProductos();
                limpiar();
            } catch (SQLException error) {
                mostrarError(error.getMessage());
            }
        }
    }

    private void cargarProductos() {
        try {
            List<Producto> productos = productoDAO.listar();
            limpiar();
            modeloTabla.setRowCount(0);
            long unidades = 0;
            int bajos = 0;
            double valor = 0;
            String[] categorias = {"Escolar", "Oficina", "Arte"};
            for (Producto p : productos) {
                unidades += p.getCantidad();
                valor += p.calcularValorTotal();
                if (p.tieneStockBajo()) bajos++;
                modeloTabla.addRow(new Object[]{
                    p.getId(), p.getNombre(),
                    p.getPrecio(),
                    p.getCantidad(), categorias[p.getCategoriaId() - 1]
                });
            }
            String texto = String.format(new Locale("es", "CO"),
                "%d productos | %d unidades | Valor: $ %,.0f COP | Stock bajo: %d",
                productos.size(), unidades, valor, bajos);
            resumen.setText(texto);
            resumenInicio.setText(texto);
        } catch (SQLException error) {
            mostrarError("No se pudieron cargar los productos: " + error.getMessage());
        }
    }

    private void filtrar() {
        limpiar();
        String texto = campoBuscar.getText().trim();
        ordenador.setRowFilter(texto.isEmpty() ? null : javax.swing.RowFilter.regexFilter(
                "(?iu)" + java.util.regex.Pattern.quote(texto), 1, 4));
    }

    private void limpiar() {
        tabla.clearSelection();
        idSeleccionado = -1;
        campoNombre.setText("");
        campoPrecio.setText("");
        campoCantidad.setText("");
        campoCategoria.setSelectedIndex(0);
    }

    private void mostrarError(String mensaje) {
        JOptionPane.showMessageDialog(this, mensaje, "Aviso", JOptionPane.WARNING_MESSAGE);
    }
}
