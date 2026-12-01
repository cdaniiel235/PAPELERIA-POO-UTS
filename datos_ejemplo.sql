-- Datos ficticios, precios en COP. Ejecutar despues de esquema.sql.
-- Si hay productos, no agrega nada. Se importa manualmente solo para una demostracion.
INSERT INTO productos(nombre,precio,cantidad,categoria_id)
SELECT column1,column2,column3,column4 FROM (VALUES
('Cuaderno universitario',6500.0,25,1),
('Lapiz negro',1200.0,60,1),
('Borrador de nata',800.0,40,1),
('Regla 30 cm',2000.0,18,1),
('Carpeta plastica',2500.0,30,2),
('Resma papel carta',22000.0,8,2),
('Grapadora',15000.0,4,2),
('Caja de clips',3500.0,15,2),
('Colores x12',12000.0,12,3),
('Vinilo azul',4500.0,5,3),
('Pincel mediano',3000.0,3,3),
('Cartulina blanca',1500.0,0,3)
) WHERE NOT EXISTS (SELECT 1 FROM productos);
