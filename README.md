# Sistema de inventario de papelería

Proyecto final de Programación Orientada a Objetos E192, segundo semestre de 2026. Cristian Daniel Duarte López, Unidades Tecnológicas de Santander.

Aplicación Java Swing y SQLite para gestionar productos, vender en el mostrador y generar reportes. Usa JDBC para el inventario y el acceso, con un catálogo de proveedores en JPA y EclipseLink.

## Probar la demostración en Windows

1. Descarga o clona el repositorio completo. Si descargaste un ZIP, extrae todos los archivos.
2. Verifica con `java -version` que Java esté disponible. Compila para Java 17. Se verificó en Java 25, donde EclipseLink y SQLite JDBC pueden emitir avisos de compatibilidad al cargar.
3. Abre `demostracion.cmd`. La aplicación crea `inventario_demo.db` en el primer inicio y carga 12 productos ficticios. Ingresa con `admin` y `Papeleria2026`. La cuenta `consulta` usa `Consulta2026` y permite recorrer el modo de lectura.
4. Abre **Productos** y el menú **Inventario**. Usa la [guía de sustentación](documentacion/Sustentacion_Final.md) para ver el recorrido.
5. En **Ventas → Carrito e historial**, busca Cuaderno universitario y agrega 2 unidades. Pulsa **Continuar al cobro**. Con descuento del 10% y $20.000 recibidos en efectivo, el total es $11.700 COP y el cambio es $8.300 COP. Quedan 23 cuadernos.
6. En el historial puedes buscar por número o cliente y abrir o guardar un comprobante interno. Puedes vender a consumidor final o escribir datos del cliente. El sistema registra el medio utilizado en caja.
7. Selecciona una venta en **Historial** para anularla como administrador. El inventario recupera las unidades y el motivo queda guardado. En **Resumen de ventas** elige un rango para consultar importes vigentes por medio de pago.
8. En **Cuenta → Administrar usuarios**, crea una cuenta y consulta su perfil. Para comprobar el acceso, cierra la sesión y entra con ese usuario. **Cuenta → Mi perfil** muestra el nombre visible, el usuario y el rol.

El acceso `ejecutar.cmd` usa `inventario.db`, un archivo distinto para el trabajo habitual. La base de demostración y la base habitual se generan localmente. Para volver a los ejemplos, cierra el programa y renombra `inventario_demo.db` como respaldo antes de abrir de nuevo.

## Abrir el código y reconstruir la base

- En Apache NetBeans, abre la carpeta que contiene `pom.xml` y ejecuta `edu.uts.inventario.Main`. Para recompilar desde Windows también puedes usar `compilar.cmd` con un JDK 17 o posterior.
- La carpeta [src](src) contiene el código Java. `dist` y `lib` contienen el programa compilado y el controlador para hacer la demostración sin descargar dependencias.
- Ejecuta [esquema.sql](basedatos/esquema.sql) en SQLite para crear las tablas y las categorías. Ejecuta después [datos_ejemplo.sql](basedatos/datos_ejemplo.sql) en una base vacía. Se incluyen [consultas de reporte](basedatos/consultas_reportes.sql) y un respaldo poblado. La aplicación crea las cuentas de práctica al iniciar.

## Material del corte 3

- [Informe final en PDF](documentacion/Informe_Papeleria_Corte3_Actualizado_APA7.pdf) con características, estructura, capturas y diagrama.
- [Diapositivas de sustentación](documentacion/Sustentacion_Papeleria_Corte3_Actualizada.pptx).
- [Resumen técnico en Markdown](documentacion/Informe_Final_Proyecto.md).
- [Guía para la sustentación](documentacion/Sustentacion_Final.md) con recorrido, resultados esperados y preguntas de POO.
- [Mapa del temario al código](documentacion/Temario_Classroom.md) y diagramas [ER](documentacion/Diagrama_ER.png) y [UML](documentacion/Diagrama_Clases.png).
- [Evidencia de pruebas](documentacion/Resultado_Pruebas.txt). En PowerShell puedes repetir las pruebas de datos con `powershell -NoProfile -ExecutionPolicy Bypass -File pruebas.ps1`. Después, para repetir el ensayo automatizado de Swing, ejecuta `java -cp 'dist/inventario-papeleria.jar;target/test-classes;lib/*' edu.uts.inventario.ProbarSustentacion`.
