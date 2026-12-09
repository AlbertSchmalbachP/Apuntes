DROP DATABASE IF EXISTS kebab_modelo_03;
CREATE DATABASE kebab_modelo_03 CHARACTER SET utf8mb4;
USE kebab_modelo_03;

CREATE USER IF NOT EXISTS 'ad_user'@'%' IDENTIFIED BY 'ad_pass';
GRANT ALL PRIVILEGES ON kebab_modelo_03.* TO 'ad_user'@'%';

CREATE TABLE producto (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(80) NOT NULL,
    precio DECIMAL(6,2) NOT NULL CHECK (precio > 0)
);

CREATE TABLE sucursal (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(80) NOT NULL
);

CREATE TABLE existencia (
    producto_id INT NOT NULL,
    sucursal_id INT NOT NULL,
    unidades INT NOT NULL CHECK (unidades >= 0),
    PRIMARY KEY (producto_id, sucursal_id),
    FOREIGN KEY (producto_id) REFERENCES producto(id),
    FOREIGN KEY (sucursal_id) REFERENCES sucursal(id)
);

CREATE TABLE traslado (
    id INT AUTO_INCREMENT PRIMARY KEY,
    producto_id INT NOT NULL,
    origen_id INT NOT NULL,
    destino_id INT NOT NULL,
    unidades INT NOT NULL CHECK (unidades > 0),
    fecha TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (producto_id) REFERENCES producto(id),
    FOREIGN KEY (origen_id) REFERENCES sucursal(id),
    FOREIGN KEY (destino_id) REFERENCES sucursal(id)
);

CREATE TABLE puesto (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(80) NOT NULL
);

CREATE TABLE empleado (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(80) NOT NULL,
    turno ENUM('MANANA','TARDE') NOT NULL,
    puesto_id INT NOT NULL,
    FOREIGN KEY (puesto_id) REFERENCES puesto(id)
);

INSERT INTO producto(nombre, precio) VALUES
('Kebab de ternera', 6.50),
('Kebab de pollo', 6.00),
('Durum mixto', 7.50);

INSERT INTO sucursal(nombre) VALUES
('Kebab Centro'),
('Kebab Estación'),
('Kebab Universidad');

INSERT INTO existencia(producto_id, sucursal_id, unidades) VALUES
(1, 1, 8),  (1, 2, 2),
(2, 1, 62), (2, 2, 65),
(3, 1, 60), (3, 2, 52);

INSERT INTO puesto(nombre) VALUES
('Plancha de carne'),
('Caja'),
('Reparto a domicilio'),
('Montaje de kebabs'),
('Freidora'),
('Barra de bebidas'),
('Preparación de salsas'),
('Almacén frío');

INSERT INTO empleado(nombre, turno, puesto_id) VALUES
('Ahmed',   'MANANA', 1), ('Bilal',   'MANANA', 1),
('Carla',   'MANANA', 2), ('Daniel',  'MANANA', 2),
('Elena',   'MANANA', 4), ('Farid',   'MANANA', 4),
('Gabriel', 'MANANA', 5), ('Hana',    'MANANA', 5),
('Ismael',  'MANANA', 6), ('Julia',   'MANANA', 6),
('Karim',   'MANANA', 7), ('Laura',   'MANANA', 7),
('Mario',   'TARDE',  1), ('Nadia',   'TARDE',  1),
('Omar',    'TARDE',  2), ('Paula',   'TARDE',  2),
('Rachid',  'TARDE',  4), ('Sara',    'TARDE',  4),
('Tariq',   'TARDE',  5), ('Usama',   'TARDE',  5),
('Vera',    'TARDE',  6), ('Walid',   'TARDE',  6),
('Yasmina', 'TARDE',  7), ('Zakaria', 'TARDE',  7);

DELIMITER //
CREATE PROCEDURE total_unidades_sucursal(IN p_sucursal INT, OUT p_total INT)
BEGIN
    SELECT COALESCE(SUM(unidades), 0) INTO p_total FROM existencia WHERE sucursal_id = p_sucursal;
END //
DELIMITER ;
