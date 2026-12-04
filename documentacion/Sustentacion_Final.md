# Guía de sustentación del Corte 3

## Cómo empezar

Este proyecto surgió porque una papelería estaba teniendo problemas con el inventario y los pagos de las ventas. Decidí desarrollar un programa que reuniera toda esa información. Usé Java, Swing y SQLite para aplicar lo que vimos en clase y facilitar el control diario del negocio.

## Recorrido

Abre `demostracion.cmd` y entra con **admin / Papeleria2026**. Para mostrar la cuenta de consulta usa **consulta / Consulta2026**. La base inicial tiene 12 productos, 220 unidades y un valor de $841.500 COP.

- Inicio de sesión: la vista recibe los datos, el controlador recibe la acción y el DAO consulta SQLite. Esto es MVC.
- Productos: muestra cómo registrar, consultar, actualizar y eliminar un producto. Producto representa cada artículo y ProductoDAO realiza las consultas SQL.
- Movimientos: EntradaStock y SalidaStock heredan de MovimientoStock. El método cambio() suma o resta según el objeto. Prueba una entrada de 7 (25 a 32), una salida de 7 (32 a 25) y una salida de 26, que debe rechazarse.
- Proveedores: con JPA se manejan objetos que representan registros. EclipseLink guarda los cambios. Muestra un registro de prueba y sus cambios.
- Reporte: filtra Arte, activa stock bajo, excluye agotados y exporta CSV; quedan dos referencias con ocho unidades.
- Muestra los diagramas y esquema.sql, que crea nueve tablas. Después entra como consulta para mostrar los permisos.

### Demostración de la venta

1. Entra como administrador y abre **Ventas → Carrito e historial**.
2. Busca **Cuaderno universitario**, selecciona la fila y agrega **2** unidades. El subtotal es **$13.000 COP**.
3. Pulsa **Continuar al cobro**. Usa un nombre ficticio como **Cliente Demo** o deja el formulario del cliente vacío. Selecciona **Efectivo**, escribe **10** en descuento y **20000** en recibido. El total es **$11.700 COP** y el cambio es **$8.300 COP**.
4. Pulsa **Guardar venta** y abre **Ver comprobante** en el historial. Al cerrar la ventana, el inventario muestra **23** cuadernos. En el historial de movimientos aparece una **Salida** con el número de esa venta. Para otro ejemplo puedes escoger **Nequi** y escribir una referencia ficticia.

Para explicar la transacción, señala en `VentaDAO` la llamada a la versión de `MovimientoDAO.registrar` que recibe la misma conexión. Si falla el descuento de cualquier línea, se revierte la compra completa.

### Anulación y resumen

1. Selecciona la venta de dos cuadernos en **Historial**, pulsa **Anular venta** y escribe **Compra duplicada de prueba**. Confirma y revisa que quede con estado **Anulada**.
2. En **Movimientos**, muestra la entrada que devuelve dos unidades. Si el inventario comenzó con 25 cuadernos, vuelve a 25.
3. En **Resumen de ventas**, pulsa **Hoy**. Si esa fue la única venta, muestra una anulada y **$0 COP** vigentes. Registra otra compra ficticia por Nequi y vuelve al resumen para mostrar cómo se separan los medios y por qué solo se suma la vigente.

La cuenta de consulta puede revisar el historial y el resumen. Para explicar la anulación, señala que se conserva el comprobante original y que el reintegro de dinero se hace en caja. Si ya se eliminó uno de los productos, el programa rechaza la anulación y no modifica las existencias.

### Preguntas para ensayar

- **¿Dónde está el encapsulamiento?** En los campos privados de `Producto` y `MovimientoStock`. Los constructores validan antes de crear el objeto.
- **¿Qué diferencia hay entre sobrecarga y sobrescritura?** `tieneStockBajo()` y `tieneStockBajo(int)` comparten nombre con distinta firma. `EntradaStock` y `SalidaStock` sobrescriben `cambio()` y Java elige la versión al ejecutar.
- **¿Para qué la transacción?** El saldo y el historial forman una sola operación. Si falla uno, se revierte todo.
- **¿Cuál es la diferencia entre JDBC y JPA?** En JDBC se escribe la consulta SQL y se lee el resultado. En JPA se trabaja con una entidad y un `EntityManager`.
- **¿Qué controles son visibles?** Paneles, etiquetas, cajas de texto, contraseña, botones, radio botones, spinner, área de nota, lista, combo, casilla, botón de alternancia, deslizador, tabla y menús. El reporte usa una barra de herramientas y un selector de archivo.
- **¿Por qué SQLite?** Está en los ejemplos de Classroom y permite ejecutar una demostración en un equipo sin levantar un servidor.

### Entrega y video

Classroom pide el enlace a un repositorio con fuentes, documento y SQL. La ficha indica video opcional si no se sustenta en el salón. El plan de clase menciona diapositivas y propone un video de 5 a 10 minutos. Si te toca grabar, utiliza el recorrido de esta guía y explica lo que haces con tu voz. Abre el esquema, el diagrama de clases y una sección del código durante la grabación.
