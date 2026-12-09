-- ACCESO A DATOS / UNIDAD 02 · EXAMEN NAVIDAD · Cestas de Navidad
-- Base: navidad_examen
--
-- Antes de ejecutar (una sola vez, como administrador de MySQL):
--   CREATE DATABASE IF NOT EXISTS navidad_examen CHARACTER SET utf8mb4;
--   GRANT ALL PRIVILEGES ON navidad_examen.* TO 'ad_user'@'%';
--
-- Este script solo recrea las TABLAS de navidad_examen; no toca otras bases de datos.
-- Vuelve a ejecutarlo antes de cada ronda de pruebas para partir de los datos iniciales.
-- El procedimiento almacenado NO está incluido: lo crea el alumno en el apartado 4.

SET NAMES utf8mb4;
USE navidad_examen;

DROP TABLE IF EXISTS pedido;
DROP TABLE IF EXISTS cliente;
DROP TABLE IF EXISTS cesta;
DROP TABLE IF EXISTS tienda;

CREATE TABLE tienda (
    id     INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(60) NOT NULL UNIQUE,
    zona   VARCHAR(40) NOT NULL
);

CREATE TABLE cesta (
    id         INT AUTO_INCREMENT PRIMARY KEY,
    nombre     VARCHAR(60)  NOT NULL UNIQUE,
    precio     DECIMAL(8,2) NOT NULL CHECK (precio > 0),
    stock      INT          NOT NULL DEFAULT 0 CHECK (stock >= 0),
    disponible BOOLEAN      NOT NULL DEFAULT TRUE,
    tienda_id  INT          NOT NULL,
    CONSTRAINT fk_cesta_tienda FOREIGN KEY (tienda_id)
        REFERENCES tienda(id) ON DELETE RESTRICT
);

CREATE TABLE cliente (
    id     INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(60)   NOT NULL UNIQUE,
    saldo  DECIMAL(10,2) NOT NULL CHECK (saldo >= 0)
);

CREATE TABLE pedido (
    id         INT AUTO_INCREMENT PRIMARY KEY,
    cliente_id INT           NOT NULL,
    cesta_id   INT           NOT NULL,
    unidades   INT           NOT NULL CHECK (unidades > 0),
    total      DECIMAL(10,2) NOT NULL CHECK (total >= 0),
    fecha      TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_pedido_cliente FOREIGN KEY (cliente_id)
        REFERENCES cliente(id) ON DELETE RESTRICT,
    CONSTRAINT fk_pedido_cesta FOREIGN KEY (cesta_id)
        REFERENCES cesta(id) ON DELETE RESTRICT
);

INSERT INTO tienda (id, nombre, zona) VALUES
    (1, 'Dulces Alhambra',      'Centro'),
    (2, 'Mercado del Albaicín', 'Albaicín'),
    (3, 'Gourmet Norte',        'Norte'),
    (4, 'Casa del Turrón',      'Centro');

INSERT INTO cesta (id, nombre, precio, stock, disponible, tienda_id) VALUES
    (1,  'Cesta Clásica',          24.50, 10, TRUE,  1),
    (2,  'Cesta Gourmet',          45.00,  5, TRUE,  3),
    (3,  'Cesta Dulce',            18.90,  8, TRUE,  1),
    (4,  'Cesta Ibérica',          59.90,  3, TRUE,  2),
    (5,  'Cesta Turronera',        32.00,  6, TRUE,  4),
    (6,  'Cesta Infantil',         15.00, 12, TRUE,  4),
    (7,  'Cesta Vegana',           28.50,  0, TRUE,  2),
    (8,  'Cesta Navidad Antigua',  22.00,  4, FALSE, 1),
    (9,  'Cesta Selección',        39.90,  7, TRUE,  2),
    (10, 'Cesta Mini',              9.90, 20, TRUE,  1);

INSERT INTO cliente (id, nombre, saldo) VALUES
    (1, 'Lucía', 100.00),
    (2, 'Pablo',  30.00),
    (3, 'Marta', 250.00);

INSERT INTO pedido (id, cliente_id, cesta_id, unidades, total) VALUES
    (1, 1, 3, 2, 37.80),
    (2, 1, 6, 1, 15.00),
    (3, 3, 2, 1, 45.00);
