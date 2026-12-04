-- Ejecutar después de esquema.sql. Cada SELECT corresponde a una vista del proyecto.
SELECT c.nombre AS categoria, COUNT(p.id) AS productos,
       COALESCE(SUM(p.cantidad), 0) AS unidades,
       COALESCE(SUM(p.precio * p.cantidad), 0) AS valor_cop
FROM categorias c LEFT JOIN productos p ON p.categoria_id = c.id
GROUP BY c.id, c.nombre ORDER BY c.id;

SELECT p.nombre, c.nombre AS categoria, p.cantidad
FROM productos p JOIN categorias c ON c.id = p.categoria_id
WHERE p.cantidad <= 5 ORDER BY p.cantidad, p.nombre;

SELECT fecha, producto, tipo, cantidad, saldo, usuario, nota
FROM movimientos ORDER BY id DESC;

SELECT v.id, v.fecha, v.vendedor, v.total_centavos,
       c.cliente_nombre, c.medio, c.subtotal_centavos, c.descuento_puntos, a.fecha AS fecha_anulacion,
       d.producto, d.cantidad, d.precio_centavos
FROM ventas v JOIN detalle_venta d ON d.venta_id = v.id
LEFT JOIN venta_cobro c ON c.venta_id = v.id
LEFT JOIN venta_anulacion a ON a.venta_id = v.id
ORDER BY v.id DESC, d.id;

SELECT date(v.fecha, 'localtime') AS dia, coalesce(c.medio, 'SIN REGISTRAR') AS medio,
       SUM(CASE WHEN a.venta_id IS NULL THEN 1 ELSE 0 END) AS vigentes,
       COUNT(a.venta_id) AS anuladas,
       SUM(CASE WHEN a.venta_id IS NULL THEN v.total_centavos ELSE 0 END) AS total_centavos
FROM ventas v
LEFT JOIN venta_cobro c ON c.venta_id = v.id
LEFT JOIN venta_anulacion a ON a.venta_id = v.id
GROUP BY dia, c.medio ORDER BY dia DESC, medio;
