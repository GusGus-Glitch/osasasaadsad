-- CAMBIO (SQL): script para crear la base de datos en XAMPP.
-- Uso: abrir http://localhost/phpmyadmin, pestaña "Importar" (o pestaña "SQL" y pegar este contenido).

CREATE DATABASE IF NOT EXISTS adminvivienda CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE adminvivienda;

-- Datos comunes a todas las viviendas (clase Vivienda). El código es clave primaria: no puede repetirse.
CREATE TABLE IF NOT EXISTS vivienda (
    codigo        VARCHAR(20)  PRIMARY KEY,
    tipo          VARCHAR(12)  NOT NULL CHECK (tipo IN ('Departamento', 'Casa')),
    superficie    DECIMAL(6,2) NOT NULL CHECK (superficie BETWEEN 20 AND 500),
    habitaciones  INT          NOT NULL CHECK (habitaciones > 0)
) ENGINE=InnoDB;

-- Datos propios del departamento (clase Departamento)
CREATE TABLE IF NOT EXISTS departamento (
    codigo                    VARCHAR(20) PRIMARY KEY,
    piso                      INT         NOT NULL CHECK (piso > 0),
    gasto_comun_al_dia        BOOLEAN     NOT NULL,
    estacionamiento_asignado  BOOLEAN     NOT NULL DEFAULT FALSE,
    FOREIGN KEY (codigo) REFERENCES vivienda(codigo) ON DELETE CASCADE
) ENGINE=InnoDB;

-- Datos propios de la casa (clase Casa)
CREATE TABLE IF NOT EXISTS casa (
    codigo       VARCHAR(20) PRIMARY KEY,
    tiene_patio  BOOLEAN     NOT NULL,
    FOREIGN KEY (codigo) REFERENCES vivienda(codigo) ON DELETE CASCADE
) ENGINE=InnoDB;
