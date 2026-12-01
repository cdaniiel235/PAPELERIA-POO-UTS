-- SQLite. Ejecutar en una base nueva o compatible. No borra registros.
PRAGMA foreign_keys = ON;

CREATE TABLE IF NOT EXISTS categorias (
    id INTEGER PRIMARY KEY,
    nombre TEXT NOT NULL UNIQUE
);

CREATE TABLE IF NOT EXISTS productos (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    nombre TEXT NOT NULL,
    precio REAL NOT NULL CHECK (precio >= 0),
    cantidad INTEGER NOT NULL CHECK (cantidad >= 0),
    categoria_id INTEGER NOT NULL,
    FOREIGN KEY (categoria_id) REFERENCES categorias (id)
);

INSERT OR IGNORE INTO categorias(id,nombre) VALUES (1,'Escolar'),(2,'Oficina'),(3,'Arte');

CREATE TABLE IF NOT EXISTS usuarios (
    nombre TEXT PRIMARY KEY, sal TEXT NOT NULL, hash TEXT NOT NULL,
    rol TEXT NOT NULL CHECK (rol IN ('ADMIN', 'CONSULTA')),
    nombre_visible TEXT NOT NULL DEFAULT ''
);

CREATE TABLE IF NOT EXISTS movimientos (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    producto_id INTEGER REFERENCES productos(id) ON DELETE SET NULL,
    producto TEXT NOT NULL, tipo TEXT NOT NULL CHECK (tipo IN ('Entrada','Salida')),
    cantidad INTEGER NOT NULL CHECK (cantidad > 0),
    saldo INTEGER NOT NULL CHECK (saldo >= 0), nota TEXT NOT NULL,
    usuario TEXT NOT NULL REFERENCES usuarios(nombre),
    fecha TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS proveedores (
    codigo TEXT PRIMARY KEY, nombre TEXT NOT NULL, contacto TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS ventas (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    vendedor TEXT NOT NULL REFERENCES usuarios(nombre),
    fecha TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    total_centavos INTEGER NOT NULL CHECK (total_centavos >= 0)
);

CREATE TABLE IF NOT EXISTS detalle_venta (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    venta_id INTEGER NOT NULL REFERENCES ventas(id),
    producto_id INTEGER REFERENCES productos(id) ON DELETE SET NULL,
    producto TEXT NOT NULL,
    cantidad INTEGER NOT NULL CHECK (cantidad > 0),
    precio_centavos INTEGER NOT NULL CHECK (precio_centavos >= 0)
);

CREATE INDEX IF NOT EXISTS idx_detalle_venta ON detalle_venta(venta_id);

CREATE TABLE IF NOT EXISTS venta_cobro (
    venta_id INTEGER PRIMARY KEY REFERENCES ventas(id) ON DELETE CASCADE,
    cliente_nombre TEXT NOT NULL, cliente_documento TEXT NOT NULL,
    cliente_telefono TEXT NOT NULL, cliente_correo TEXT NOT NULL,
    medio TEXT NOT NULL CHECK (medio IN ('EFECTIVO','TARJETA','TRANSFERENCIA','NEQUI','DAVIPLATA')),
    subtotal_centavos INTEGER NOT NULL CHECK (subtotal_centavos >= 0),
    descuento_puntos INTEGER NOT NULL CHECK (descuento_puntos BETWEEN 0 AND 10000),
    recibido_centavos INTEGER NOT NULL CHECK (recibido_centavos >= 0),
    referencia TEXT NOT NULL
);

-- La aplicación carga las cuentas de práctica con sal y hash en el primer inicio.

CREATE TABLE IF NOT EXISTS venta_anulacion (
    venta_id INTEGER PRIMARY KEY REFERENCES ventas(id),
    usuario TEXT NOT NULL REFERENCES usuarios(nombre),
    motivo TEXT NOT NULL CHECK (length(trim(motivo)) BETWEEN 1 AND 200),
    fecha TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);
