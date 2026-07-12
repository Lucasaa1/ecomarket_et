-- SQLite no permite agregar una foreign key con ALTER TABLE sobre una tabla existente.
-- Por eso se reconstruye la tabla completa en una migracion transaccional.
-- No se desactiva la validacion de claves foraneas dentro del script porque
-- Flyway puede clasificar esa directiva como no transaccional cuando mixed=false.
CREATE TABLE productos_normalizados (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    nombre TEXT NOT NULL,
    descripcion TEXT NOT NULL,
    precio REAL NOT NULL,
    stock INTEGER NOT NULL,
    categoria_id INTEGER NOT NULL,
    FOREIGN KEY (categoria_id) REFERENCES categorias(id)
);

INSERT INTO productos_normalizados (id, nombre, descripcion, precio, stock, categoria_id)
SELECT id, nombre, COALESCE(descripcion, 'Sin descripcion'), precio, stock, categoria_id
FROM productos;

DROP TABLE productos;

ALTER TABLE productos_normalizados RENAME TO productos;
