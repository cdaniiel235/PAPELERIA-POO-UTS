# Temas del semestre aplicados al proyecto

| Material o tema | Dónde se puede mostrar |
|---|---|
| Corte 1. Tipos, variables, `final`, control y excepciones | `Producto` valida con `if`. `VentanaPrincipal.getColumnClass()` usa `switch`. `ReporteInventario` recorre con `for`, `MovimientoDAO.listar()` lee con `while` y `VentanaReportes.pedirLimite()` repite el diálogo con `do while`. |
| Arreglos unidimensionales y matrices, `ArrayList`, miembros `static` | `ReporteInventario.resumir()` usa el arreglo de categorías, la matriz de conteos y una lista de filas. `Producto.LIMITE_STOCK_BAJO` es `static final`. |
| Clases, objetos, constructores, encapsulamiento y métodos de instancia | `Producto` y `MovimientoStock` validan datos en sus constructores y exponen métodos para consultar los atributos. |
| Asociación, agregación y composición | La ventana conserva el `Usuario` que recibió como dato de sesión. `MovimientoStock` contiene una referencia a un `Producto` creado por separado. `ControladorSesion` crea y administra su propia vista y DAO. |
| Herencia, tipos abstractos e interfaces | `EntradaStock` y `SalidaStock` extienden la clase abstracta `MovimientoStock`. `ProveedorDAO` implementa `AutoCloseable`; Swing usa, entre otras interfaces, `DocumentListener`. |
| Sobrecarga, sobrescritura y enlace dinámico | `Producto.tieneStockBajo()` y su variante con límite tienen firmas distintas. En `MovimientoDAO`, `movimiento.cambio()` ejecuta la versión de `EntradaStock` o `SalidaStock`. |
| Corte 2. SQL, base relacional, clave primaria y foránea, SQLite y JDBC | `basedatos/esquema.sql`, `datos_ejemplo.sql`, `consultas_reportes.sql`, `Conexion`, `ProductoDAO`, `MovimientoDAO` y el diagrama ER. |
| CRUD con JPA y EclipseLink | `Proveedor` lleva `@Entity` y `@Id`. `ProveedorDAO` usa JPQL, `persist`, `merge`, `remove` y transacciones. `persistence.xml` configura el proveedor. |
| Corte 3. Login MVC con JDBC | `VistaInicioSesion`, `ControladorSesion`, `UsuarioDAO` y `Usuario`. Las dos cuentas ficticias muestran la diferencia entre los modos. |
| Swing. Panel, layouts, labels, cajas, botones y eventos | `VistaInicioSesion`, `VentanaPrincipal` y los tres diálogos. La navegación usa `CardLayout` y las vistas usan también `GridLayout` y `BorderLayout`. |
| Swing. Radio botones, combo, área de texto, spinner y scroll | Formulario de Movimientos. |
| Swing. Lista, tabla, casilla, botón de alternancia, deslizador y modelos | Reporte por categoría. La tabla de Productos tiene un modelo no editable con orden y filtro. |
| Swing. Barra de menús, barra de herramientas, menú emergente, diálogos y selector de archivo | Menú principal, barra del reporte, clic derecho en la tabla, confirmaciones, diálogo de búsqueda y exportación de CSV. |
| Evidencias del plan de clase | Informe, diagramas ER y UML, capturas de formularios, pruebas, consultas SQL y guía de sustentación. |
| Ampliación de mostrador | `VentanaVentas` arma el carrito. `DialogoCobro` captura al cliente y el pago. `CobroVenta` calcula subtotal, descuento y cambio. `VentaDAO` comparte la transacción JDBC con `MovimientoDAO`. |
| Ampliación de reportes y consistencia | `ReporteVentas` agrupa por medio, filtra fechas y distingue ventas anuladas. `VentaDAO.anular` conserva la venta, registra el motivo y devuelve existencias con `EntradaStock`, usando una sola transacción. |

Materiales consultados: [Trabajo en clase](https://classroom.google.com/w/ODY5MTAyNTIzNzgx/t/all), [plan de clase E192](https://drive.google.com/file/d/179vcYJcUjC9rrd-cLAygC4M6lYhf6BLc/view), [login MVC JDBC](https://classroom.google.com/c/ODY5MTAyNTIzNzgx/m/ODY5MTAyNTIzODAw/details), [CRUD con JPA](https://classroom.google.com/c/ODY5MTAyNTIzNzgx/m/ODcwMTk0MjA5Njk3/details) e [Informe Final](https://classroom.google.com/c/ODY5MTAyNTIzNzgx/a/ODY5MTAyNTIzODQ2/details).

El plan menciona MySQL como recurso y el curso ofrece ejemplos específicos con SQLite. El proyecto usa SQLite tanto en el código como en los scripts. Los ejemplos de otros dominios, como personas y nómina, se aplican en el inventario mediante sus conceptos de POO y persistencia.

Para el cobro se consultaron el [repaso del Corte 1](https://classroom.google.com/c/ODY5MTAyNTIzNzgx/a/ODY5MTAyNTIzODI3/details), que separa subtotal, descuento y total, y el [ejercicio Swing de nivelación 3](https://classroom.google.com/c/ODY5MTAyNTIzNzgx/a/ODY5Mjc1ODExNjI3/details), que adapta el cálculo a la forma de pago. El [taller inicial](https://classroom.google.com/c/ODY5MTAyNTIzNzgx/a/ODY5MTAyNTIzODE0/details) también sirve como ejemplo para separar los datos del cliente.
