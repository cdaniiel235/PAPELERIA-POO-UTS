# Sistema de inventario de papelería

**Informe final · Corte 3**  
Cristian Daniel Duarte López  
Unidades Tecnológicas de Santander · POO E192 · 2026

## 1. Origen del proyecto y objetivo

Este proyecto surgió porque una papelería estaba teniendo problemas para controlar su inventario y los pagos de las ventas. Se necesitaba una forma más organizada de saber qué productos había disponibles, cuáles se vendían y cómo se recibía el dinero. A partir de esa necesidad decidí desarrollar una aplicación que reuniera esta información en un mismo lugar.

El objetivo fue facilitar el manejo diario de la papelería y aplicar los conceptos de programación orientada a objetos que vimos durante el semestre. Utilicé Java para desarrollar el programa, Swing para las ventanas y SQLite para guardar los datos. La idea no era crear un sistema demasiado complejo, sino uno que cumpliera con las necesidades planteadas y fuera fácil de utilizar.

### ¿Qué permite hacer el sistema?

Registrar y consultar productos, controlar entradas y salidas, administrar proveedores, registrar ventas y sus medios de pago, anular ventas y consultar reportes. Además, el acceso por usuario permite diferenciar quién puede modificar información y quién solo puede consultarla.

![Pantalla principal del sistema.](../capturas/Pantalla_Inicial.png)

## 2. Manejo de productos e inventario

### CRUD de productos

El CRUD permite crear, consultar, actualizar y eliminar productos. En el formulario se ingresan datos como el nombre, el precio, la cantidad y la categoría. La información se muestra en una JTable, donde también se puede buscar y seleccionar el producto que se quiere modificar.

### Movimientos de inventario

Cuando llegan productos, se registra una entrada; cuando salen, se registra una salida. El programa calcula el nuevo saldo y guarda el movimiento con la fecha, el usuario y una nota. Si se intenta sacar una cantidad superior a la disponible, el sistema rechaza la operación.

También se puede ajustar la cantidad directamente desde el CRUD. El historial de movimientos registra las operaciones realizadas desde Movimientos y Ventas, no todos los ajustes directos del formulario.

![Formulario de productos y tabla de registros.](../capturas/Pantalla_Productos.png)

![Registro de entradas y salidas.](../capturas/Pantalla_Movimientos.png)

## 3. Conceptos de POO aplicados

### Clases, objetos y encapsulamiento

La clase Producto representa cada artículo de la papelería. Sus atributos son privados y se consultan por medio de métodos. El constructor permite crear el objeto y validar los datos antes de utilizarlo. Con esto se organiza mejor la información.

### Herencia, abstracción y polimorfismo

MovimientoStock es una clase abstracta que reúne los datos comunes de los movimientos. EntradaStock y SalidaStock heredan de ella y sobrescriben el método cambio(). Cuando se llama ese método, Java ejecuta la versión correspondiente: sumar o restar unidades. Esto es polimorfismo.

### Sobrecarga y otros conceptos

En Producto, tieneStockBajo() y tieneStockBajo(int) tienen el mismo nombre, pero reciben parámetros diferentes. También se utilizan arreglos, matrices, ArrayList, ciclos, condicionales y constantes static final. En ProveedorDAO se aplica la interfaz AutoCloseable para cerrar recursos.

![Diagrama de clases del proyecto.](Diagrama_Clases.png)

## 4. Inicio de sesión y conexión con la base

### Modelo, vista y controlador (MVC)

En el inicio de sesión, VistaInicioSesion recibe el usuario y la contraseña. ControladorSesion recibe la acción del botón y solicita a UsuarioDAO que valide los datos en SQLite. La vista se encarga de mostrar la información y el DAO de consultarla. El administrador puede gestionar datos y la cuenta de consulta puede revisar y exportar información.

### JDBC y DAO

JDBC es lo que permite que Java se comunique con SQLite. Conexion abre la base de datos y las clases DAO realizan las consultas SQL. Las consultas preparadas permiten pasar los valores como parámetros. Las cuentas guardan una sal y un hash de la contraseña, en lugar de guardarla directamente como texto.

### JPA y EclipseLink

Para proveedores se utilizó JPA, que permite trabajar con objetos Java relacionados con una tabla. Proveedor es una entidad marcada con @Entity y su clave con @Id. EclipseLink realiza la comunicación con la base; persist guarda, merge actualiza y remove elimina. Para consultar se usa JPQL. Es otra forma de manejar los datos, diferente de escribir las consultas SQL con JDBC.

![Acceso por usuario.](../capturas/Pantalla_Login.png)

![CRUD de proveedores con JPA.](../capturas/Pantalla_Proveedores.png)

## 5. Estructura de la base de datos

SQLite guarda la información de manera local, por lo que no es necesario instalar un servidor de base de datos. El diseño tiene nueve tablas: categorías, productos, usuarios, movimientos, proveedores, ventas, detalle_venta, venta_cobro y venta_anulacion.

### Relaciones y consistencia

Una categoría puede tener varios productos; una venta tiene varios detalles. Las claves primarias identifican cada registro y las claves foráneas relacionan las tablas. Los movimientos conservan el nombre del producto para que el historial no se pierda si se elimina del catálogo.

### Transacciones

Una transacción reúne varias operaciones que deben quedar guardadas juntas. Por ejemplo, al registrar un movimiento se actualiza el saldo y se guarda el historial. Si alguna parte falla, se deshacen los cambios (rollback), evitando que el inventario quede con información incorrecta.

![Diagrama entidad-relación de SQLite.](Diagrama_ER.png)

## 6. Ventas, cobro y medios de pago

En Ventas se agregan los productos a un carrito, se seleccionan las cantidades y se continúa al cobro. Se puede vender a consumidor final o registrar los datos del cliente. El formulario calcula el subtotal, el descuento, el total y el cambio cuando se paga en efectivo.

### Ejemplo de una venta

Si se venden dos cuadernos de $6.500, el subtotal es $13.000. Con un descuento del 10%, el cliente paga $11.700. Si entrega $20.000, el cambio es $8.300. El stock de cuadernos pasa de 25 a 23.

VentaDAO guarda la venta, los detalles, el cobro y la salida de inventario en una sola transacción. Los valores de las ventas se almacenan en centavos para evitar errores de redondeo. Se registra efectivo, tarjeta, transferencia, Nequi o Daviplata; el sistema no procesa directamente los pagos electrónicos. El comprobante interno se puede guardar como TXT. Las ventas anteriores sin un medio de pago guardado aparecen como «Sin registrar».

![Carrito de ventas.](../capturas/Pantalla_Ventas.png)

![Formulario de cobro y descuento.](../capturas/Pantalla_Cobro.png)

## 7. Anulaciones y reportes

### Anulación de una venta

Si el administrador registra una venta por error, puede anularla indicando el motivo. El sistema conserva el registro original, identifica al usuario que hizo la corrección y devuelve las unidades al inventario. No permite anular dos veces la misma venta. Si falta un producto del catálogo, se revierte toda la operación para no devolver solo una parte. La devolución de dinero se realiza en caja.

### Reportes

El reporte de inventario permite filtrar por categoría, revisar stock bajo y exportar los resultados en CSV. El resumen de ventas permite seleccionar un rango de fechas, revisar cuántas ventas están vigentes o anuladas y consultar cuánto se registró por cada medio de pago. Los importes de las ventas anuladas no se suman al total vigente.

![Reporte de inventario por categoría.](../capturas/Pantalla_Reportes.png)

![Resumen de ventas por medio de pago.](../capturas/Pantalla_Resumen_Ventas.png)

## 8. Ejecución, pruebas y conclusiones

### Cómo ejecutar el proyecto

Descomprimir el ZIP completo y verificar que Java 17 o posterior esté instalado. En NetBeans se abre la carpeta que contiene pom.xml y se ejecuta Main. Para probar en Windows sin modificar la base de trabajo se puede abrir demostracion.cmd, que genera una base de práctica; ejecutar.cmd usa la base habitual.

### Archivos de base de datos

La carpeta basedatos contiene esquema.sql, que crea las nueve tablas y categorías; datos_ejemplo.sql, que carga los productos en una base vacía; y consultas_reportes.sql, con consultas de inventario, movimientos y ventas. Las cuentas de práctica se generan al iniciar la aplicación.

### Pruebas del proyecto

La documentación de pruebas registra 20 comprobaciones iniciales del CRUD y pruebas adicionales del acceso, permisos, movimientos, JPA, reportes, ventas, anulación y persistencia. Por ejemplo, una entrada de siete cuadernos lleva el saldo de 25 a 32 y una salida de siete lo devuelve a 25. La base de ejemplo empieza con 12 productos, 220 unidades y un valor de $841.500 COP. Se registró un aviso de compatibilidad de EclipseLink con Java 25; se recomienda Java 17 para la demostración.

### Conclusiones

Con este proyecto pude aplicar lo que aprendí en POO a una necesidad de una papelería. La aplicación permite tener la información del inventario y las ventas más organizada, consultar las existencias y saber cómo se registraron los pagos. El sistema es una alternativa de apoyo al trabajo diario; no reemplaza un servicio de pagos electrónicos ni un sistema de facturación fiscal. A futuro se podría ampliar según las necesidades del negocio.
