-- AeroControl - script MySQL 8 (opcional: Hibernate ya crea las tablas con ddl-auto=update)
CREATE DATABASE IF NOT EXISTS aerocontrol CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE aerocontrol;

CREATE TABLE usuarios (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  nombre VARCHAR(120) NOT NULL,
  email VARCHAR(150) NOT NULL UNIQUE,
  password VARCHAR(100) NOT NULL,
  rol VARCHAR(30) NOT NULL,           -- ADMINISTRADOR, PLANIFICADOR_RUTAS, GESTOR_LICENCIAS, DESPACHADOR, PILOTO
  activo BIT NOT NULL DEFAULT 1,
  fecha_creacion DATETIME NOT NULL,
  documento VARCHAR(20) UNIQUE,        -- v2: documento de identidad (opcional en cuentas antiguas)
  telefono VARCHAR(20),
  foto_url VARCHAR(300),
  pendiente BIT NOT NULL DEFAULT 0,    -- v2: 1 = registro publico esperando aprobacion del administrador
  token_recuperacion VARCHAR(64),      -- v2: hash SHA-256 del token de recuperacion
  token_expira DATETIME
);

CREATE TABLE aeropuertos (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  codigo VARCHAR(4) NOT NULL UNIQUE,
  nombre VARCHAR(120) NOT NULL,
  ciudad VARCHAR(80) NOT NULL,
  pais VARCHAR(60) NOT NULL,
  zona_horaria VARCHAR(50) NOT NULL,
  latitud DOUBLE,                      -- v2: mapa/radar
  longitud DOUBLE
);

CREATE TABLE vuelos (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  codigo VARCHAR(15) NOT NULL UNIQUE,
  origen_id BIGINT NOT NULL,
  destino_id BIGINT NOT NULL,
  salida_utc DATETIME NOT NULL,
  llegada_utc DATETIME NOT NULL,
  estado VARCHAR(30) NOT NULL,        -- PROGRAMADO, EN_VALIDACION, BLOQUEADO_CLIMA, APROBADO, CANCELADO
  creado_por_id BIGINT NOT NULL,
  fecha_creacion DATETIME NOT NULL,
  FOREIGN KEY (origen_id) REFERENCES aeropuertos(id),
  FOREIGN KEY (destino_id) REFERENCES aeropuertos(id),
  FOREIGN KEY (creado_por_id) REFERENCES usuarios(id)
);

CREATE TABLE requerimientos_tripulacion (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  vuelo_id BIGINT NOT NULL,
  cargo VARCHAR(30) NOT NULL,         -- CAPITAN, PRIMER_OFICIAL, SOBRECARGO
  cantidad INT NOT NULL,
  FOREIGN KEY (vuelo_id) REFERENCES vuelos(id)
);

CREATE TABLE asignaciones_tripulacion (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  vuelo_id BIGINT NOT NULL,
  tripulante_id BIGINT NOT NULL,
  cargo VARCHAR(30) NOT NULL,
  fecha_asignacion DATETIME NOT NULL,
  UNIQUE (vuelo_id, tripulante_id),
  FOREIGN KEY (vuelo_id) REFERENCES vuelos(id),
  FOREIGN KEY (tripulante_id) REFERENCES usuarios(id)
);

CREATE TABLE licencias (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tripulante_id BIGINT NOT NULL,
  tipo VARCHAR(30) NOT NULL,          -- MEDICA, TECNICA
  numero VARCHAR(40) NOT NULL,
  fecha_emision DATE NOT NULL,
  fecha_vencimiento DATE NOT NULL,
  validada BIT NOT NULL DEFAULT 0,
  validada_por_id BIGINT NULL,
  FOREIGN KEY (tripulante_id) REFERENCES usuarios(id),
  FOREIGN KEY (validada_por_id) REFERENCES usuarios(id)
);

CREATE TABLE horas_vuelo (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  tripulante_id BIGINT NOT NULL,
  vuelo_id BIGINT NULL,
  fecha DATE NOT NULL,
  horas DOUBLE NOT NULL,
  FOREIGN KEY (tripulante_id) REFERENCES usuarios(id),
  FOREIGN KEY (vuelo_id) REFERENCES vuelos(id)
);

CREATE TABLE reportes_clima (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  aeropuerto_id BIGINT NOT NULL,
  vuelo_id BIGINT NULL,
  condicion VARCHAR(80) NOT NULL,
  visibilidad_km DOUBLE NOT NULL,
  viento_kmh DOUBLE NOT NULL,
  temperatura_c DOUBLE,                -- v2: opcional
  apto BIT NOT NULL,
  observaciones VARCHAR(500),
  registrado_por_id BIGINT NOT NULL,
  fecha_reporte DATETIME NOT NULL,
  FOREIGN KEY (aeropuerto_id) REFERENCES aeropuertos(id),
  FOREIGN KEY (vuelo_id) REFERENCES vuelos(id),
  FOREIGN KEY (registrado_por_id) REFERENCES usuarios(id)
);

CREATE TABLE checkins_operativos (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  vuelo_id BIGINT NOT NULL UNIQUE,
  despachador_id BIGINT NOT NULL,
  aprobado BIT NOT NULL,
  observaciones VARCHAR(500),
  fecha DATETIME NOT NULL,
  FOREIGN KEY (vuelo_id) REFERENCES vuelos(id),
  FOREIGN KEY (despachador_id) REFERENCES usuarios(id)
);

CREATE TABLE notificaciones (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  destinatario_id BIGINT NOT NULL,
  vuelo_id BIGINT NULL,
  asunto VARCHAR(150) NOT NULL,
  mensaje VARCHAR(1000) NOT NULL,
  leida BIT NOT NULL DEFAULT 0,
  enviada_por_correo BIT NOT NULL DEFAULT 0,
  fecha DATETIME NOT NULL,
  FOREIGN KEY (destinatario_id) REFERENCES usuarios(id),
  FOREIGN KEY (vuelo_id) REFERENCES vuelos(id)
);

CREATE TABLE auditoria (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  usuario_id BIGINT NULL,
  accion VARCHAR(80) NOT NULL,
  entidad VARCHAR(80),
  detalle VARCHAR(500),
  fecha DATETIME NOT NULL,
  FOREIGN KEY (usuario_id) REFERENCES usuarios(id)
);
