CREATE DATABASE IF NOT EXISTS future_drivers CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE future_drivers;

CREATE TABLE roles (
    id_rol INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(30) NOT NULL UNIQUE
);

CREATE TABLE usuarios (
    id_usuario BIGINT AUTO_INCREMENT PRIMARY KEY,
    id_rol INT NOT NULL,
    dni VARCHAR(15) NOT NULL UNIQUE,
    nombres VARCHAR(100) NOT NULL,
    apellidos VARCHAR(100) NOT NULL,
    email VARCHAR(120) NOT NULL UNIQUE,
    telefono VARCHAR(20),
    password_hash VARCHAR(255) NOT NULL,
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    creado_en TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (id_rol) REFERENCES roles(id_rol)
);

CREATE TABLE paquetes_curso (
    id_paquete INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL,
    categoria_licencia VARCHAR(20) NOT NULL,
    horas_teoricas INT NOT NULL,
    horas_practicas INT NOT NULL,
    precio_total DECIMAL(10,2) NOT NULL,
    activo BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE ofertas (
    id_oferta INT AUTO_INCREMENT PRIMARY KEY,
    id_paquete INT NULL,
    titulo VARCHAR(100) NOT NULL,
    descripcion TEXT,
    tipo_descuento ENUM('PORCENTAJE', 'MONTO_FIJO') NOT NULL,
    valor_descuento DECIMAL(10,2) NOT NULL,
    fecha_inicio DATE NOT NULL,
    fecha_fin DATE NOT NULL,
    activa BOOLEAN NOT NULL DEFAULT TRUE,
    FOREIGN KEY (id_paquete) REFERENCES paquetes_curso(id_paquete)
);

CREATE TABLE vehiculos (
    id_vehiculo INT AUTO_INCREMENT PRIMARY KEY,
    placa VARCHAR(15) NOT NULL UNIQUE,
    marca VARCHAR(50) NOT NULL,
    modelo VARCHAR(50) NOT NULL,
    anio YEAR NOT NULL,
    categoria_requerida VARCHAR(20) NOT NULL,
    tipo_transmision ENUM('MECANICO', 'AUTOMATICO') NOT NULL,
    vencimiento_soat DATE NOT NULL,
    vencimiento_rev_tecnica DATE NOT NULL,
    kilometraje_actual INT NOT NULL DEFAULT 0,
    estado ENUM('DISPONIBLE', 'ASIGNADO', 'MANTENIMIENTO', 'INACTIVO') NOT NULL DEFAULT 'DISPONIBLE'
);

CREATE TABLE disponibilidad_instructor (
    id_disponibilidad BIGINT AUTO_INCREMENT PRIMARY KEY,
    id_instructor BIGINT NOT NULL,
    id_vehiculo INT NULL,
    fecha DATE NOT NULL,
    hora_inicio TIME NOT NULL,
    hora_fin TIME NOT NULL,
    modalidad ENUM('PRACTICA', 'TEORICA') NOT NULL DEFAULT 'PRACTICA',
    estado ENUM('DISPONIBLE', 'RESERVADO', 'BLOQUEADO') NOT NULL DEFAULT 'DISPONIBLE',
    FOREIGN KEY (id_instructor) REFERENCES usuarios(id_usuario),
    FOREIGN KEY (id_vehiculo) REFERENCES vehiculos(id_vehiculo),
    UNIQUE KEY uk_instructor_bloque (id_instructor, fecha, hora_inicio)
);

CREATE TABLE matriculas (
    id_matricula BIGINT AUTO_INCREMENT PRIMARY KEY,
    id_alumno BIGINT NOT NULL,
    id_paquete INT NOT NULL,
    id_oferta INT NULL,
    monto_final DECIMAL(10,2) NOT NULL,
    registrado_por BIGINT NOT NULL,
    canal_origen ENUM('ADMIN', 'RECEPCION', 'INSTRUCTOR', 'AUTOSERVICIO_ALUMNO') NOT NULL,
    fecha_matricula DATE NOT NULL,
    ruta_doc_dni VARCHAR(255),
    ruta_examen_medico VARCHAR(255),
    estado_tramite_externo ENUM('PENDIENTE_MEDICO', 'LISTO_REGLAS', 'APROBADO_REGLAS', 'LISTO_CIRCUITO', 'LICENCIA_EMITIDA') DEFAULT 'PENDIENTE_MEDICO',
    estado_matricula ENUM('PENDIENTE_PAGO', 'ACTIVA', 'COMPLETADA', 'CANCELADA') DEFAULT 'PENDIENTE_PAGO',
    FOREIGN KEY (id_alumno) REFERENCES usuarios(id_usuario),
    FOREIGN KEY (id_paquete) REFERENCES paquetes_curso(id_paquete),
    FOREIGN KEY (id_oferta) REFERENCES ofertas(id_oferta),
    FOREIGN KEY (registrado_por) REFERENCES usuarios(id_usuario)
);

CREATE TABLE pagos (
    id_pago BIGINT AUTO_INCREMENT PRIMARY KEY,
    id_matricula BIGINT NOT NULL,
    id_recepcionista BIGINT NOT NULL,
    monto DECIMAL(10,2) NOT NULL,
    metodo_pago ENUM('EFECTIVO', 'TARJETA', 'TRANSFERENCIA', 'YAPE_PLIN') NOT NULL,
    tipo_comprobante ENUM('BOLETA', 'FACTURA') NOT NULL,
    numero_comprobante VARCHAR(30) NOT NULL UNIQUE,
    fecha_pago TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (id_matricula) REFERENCES matriculas(id_matricula),
    FOREIGN KEY (id_recepcionista) REFERENCES usuarios(id_usuario)
);

CREATE TABLE clases (
    id_clase BIGINT AUTO_INCREMENT PRIMARY KEY,
    id_matricula BIGINT NOT NULL,
    id_instructor BIGINT NOT NULL,
    id_vehiculo INT NULL,
    tipo_clase ENUM('TEORICA', 'PRACTICA') NOT NULL,
    fecha_hora_inicio DATETIME NOT NULL,
    fecha_hora_fin DATETIME NOT NULL,
    pin_validacion CHAR(4) NOT NULL,
    estado ENUM('PROGRAMADA', 'EN_CURSO', 'COMPLETADA', 'CANCELADA', 'REPROGRAMADA') DEFAULT 'PROGRAMADA',
    hora_inicio_real DATETIME NULL,
    hora_fin_real DATETIME NULL,
    FOREIGN KEY (id_matricula) REFERENCES matriculas(id_matricula),
    FOREIGN KEY (id_instructor) REFERENCES usuarios(id_usuario),
    FOREIGN KEY (id_vehiculo) REFERENCES vehiculos(id_vehiculo)
);

CREATE TABLE bitacora_evaluacion (
    id_evaluacion BIGINT AUTO_INCREMENT PRIMARY KEY,
    id_clase BIGINT NOT NULL UNIQUE,
    puntaje_estacionamiento TINYINT,
    puntaje_trafico TINYINT,
    puntaje_senales TINYINT,
    observaciones TEXT,
    registrado_en TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (id_clase) REFERENCES clases(id_clase)
);

CREATE TABLE incidencias_vehiculo (
    id_incidencia BIGINT AUTO_INCREMENT PRIMARY KEY,
    id_vehiculo INT NOT NULL,
    id_instructor BIGINT NOT NULL,
    descripcion TEXT NOT NULL,
    nivel_combustible VARCHAR(20),
    resuelta BOOLEAN DEFAULT FALSE,
    reportado_en TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (id_vehiculo) REFERENCES vehiculos(id_vehiculo),
    FOREIGN KEY (id_instructor) REFERENCES usuarios(id_usuario)
);

CREATE TABLE simulacro_preguntas (
    id_pregunta INT AUTO_INCREMENT PRIMARY KEY,
    categoria_licencia VARCHAR(20) NOT NULL,
    tema VARCHAR(80) NOT NULL,
    enunciado TEXT NOT NULL,
    imagen_url VARCHAR(255) NULL,
    opcion_a VARCHAR(255) NOT NULL,
    opcion_b VARCHAR(255) NOT NULL,
    opcion_c VARCHAR(255) NOT NULL,
    opcion_d VARCHAR(255) NOT NULL,
    respuesta_correcta CHAR(1) NOT NULL
);

CREATE TABLE simulacro_intentos (
    id_intento BIGINT AUTO_INCREMENT PRIMARY KEY,
    id_alumno BIGINT NOT NULL,
    categoria_evaluada VARCHAR(20) NOT NULL,
    total_preguntas INT NOT NULL,
    respuestas_correctas INT NOT NULL,
    puntaje_obtenido DECIMAL(5,2) NOT NULL,
    aprobado BOOLEAN NOT NULL,
    duracion_segundos INT NOT NULL,
    fecha_intento TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (id_alumno) REFERENCES usuarios(id_usuario)
);

CREATE TABLE auditoria_sistema (
    id_auditoria BIGINT AUTO_INCREMENT PRIMARY KEY,
    id_usuario BIGINT NOT NULL,
    accion VARCHAR(100) NOT NULL,
    tabla_afectada VARCHAR(50) NOT NULL,
    detalle TEXT,
    fecha_evento TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (id_usuario) REFERENCES usuarios(id_usuario)
);

INSERT INTO roles (nombre) VALUES ('ADMIN'), ('RECEPCIONISTA'), ('INSTRUCTOR'), ('ALUMNO');
