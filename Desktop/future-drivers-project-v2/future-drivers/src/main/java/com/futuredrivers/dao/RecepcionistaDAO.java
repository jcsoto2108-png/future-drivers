package com.futuredrivers.dao;

import com.futuredrivers.config.DataSourceConfig;
import com.futuredrivers.util.PasswordUtil;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.util.Locale;

@ApplicationScoped
public class RecepcionistaDAO {

    @Inject
    private DataSourceConfig dataSourceConfig;

    /*
     * DTO interno para transportar los datos del formulario.
     */
    public static class DatosRegistro {

        // Datos generales de usuario
        public String dni;
        public String nombres;
        public String apellidos;
        public String email;
        public String telefono;
        public String password;

        // Datos personales
        public String tipoDocumento = "DNI";
        public LocalDate fechaNacimiento;
        public String genero;
        public String estadoCivil;

        // Dirección
        public String direccion;
        public String departamento;
        public String provincia;
        public String distrito;

        // Contacto de emergencia
        public String contactoEmergencia;
        public String telefonoEmergencia;

        // Información académica
        public String nivelEstudios;
        public String especialidad;
        public String institucionEgreso;
        public String herramientasSistemas;
        public int experienciaAnios;

        // Información laboral
        public String codigoFicha;
        public LocalDate fechaIngreso;
        public String area;
        public String turno;
        public String funciones;
        public String modalidadContrato;

        // Información bancaria
        public String banco;
        public String numeroCuenta;
        public String cci;

        // Sistema pensionario
        public String sistemaPension;
        public String nombreAfp;
        public String cuspp;

        // Documento CV
        public String cvArchivo;
    }

    /*
     * Método principal de registro.
     * Inserta el usuario y sus datos adicionales
     * dentro de una sola transacción.
     */
    public void registrar(DatosRegistro datos) throws Exception {

        if (datos == null) {
            throw new IllegalArgumentException(
                    "No se recibieron los datos del recepcionista."
            );
        }

        // Normalizar datos principales
        datos.dni = limpiar(datos.dni);
        datos.nombres = limpiar(datos.nombres);
        datos.apellidos = limpiar(datos.apellidos);
        datos.email = limpiar(datos.email);

        if (datos.email != null) {
            datos.email = datos.email.toLowerCase(Locale.ROOT);
        }

        datos.telefono = limpiar(datos.telefono);
        datos.tipoDocumento = valorPredeterminado(
                datos.tipoDocumento, "DNI"
        );

        // Validar campos obligatorios
        if (vacio(datos.dni)
                || vacio(datos.nombres)
                || vacio(datos.apellidos)
                || vacio(datos.email)
                || vacio(datos.password)) {

            throw new IllegalArgumentException(
                    "Complete los campos obligatorios."
            );
        }

        // Validar longitudes de usuarios
        validarLongitud(datos.dni, 15, "Documento");
        validarLongitud(datos.nombres, 100, "Nombres");
        validarLongitud(datos.apellidos, 100, "Apellidos");
        validarLongitud(datos.email, 120, "Correo electrónico");
        validarLongitud(datos.telefono, 20, "Teléfono");

        // Validar contraseña
        if (datos.password.length() < 8
                || datos.password.length() > 100) {

            throw new IllegalArgumentException(
                    "La contraseña debe tener entre 8 y 100 caracteres."
            );
        }

        // Validar correo
        if (!datos.email.matches(
                "^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {

            throw new IllegalArgumentException(
                    "Ingrese un correo electrónico válido."
            );
        }

        // Validar experiencia
        if (datos.experienciaAnios < 0
                || datos.experienciaAnios > 60) {

            throw new IllegalArgumentException(
                    "Los años de experiencia deben estar entre 0 y 60."
            );
        }

        // Validar longitudes de los campos adicionales
        validarLongitud(datos.tipoDocumento, 10, "Tipo de documento");
        validarLongitud(datos.genero, 20, "Género");
        validarLongitud(datos.estadoCivil, 30, "Estado civil");
        validarLongitud(datos.direccion, 250, "Dirección");
        validarLongitud(datos.departamento, 100, "Departamento");
        validarLongitud(datos.provincia, 100, "Provincia");
        validarLongitud(datos.distrito, 100, "Distrito");
        validarLongitud(datos.contactoEmergencia, 150,
                "Contacto de emergencia");
        validarLongitud(datos.telefonoEmergencia, 20,
                "Teléfono de emergencia");
        validarLongitud(datos.nivelEstudios, 50, "Nivel de estudios");
        validarLongitud(datos.especialidad, 150, "Especialidad");
        validarLongitud(datos.institucionEgreso, 200,
                "Institución de egreso");
        validarLongitud(datos.herramientasSistemas, 1000,
                "Herramientas y sistemas");
        validarLongitud(datos.codigoFicha, 30, "Código de ficha");
        validarLongitud(datos.area, 30, "Área");
        validarLongitud(datos.turno, 20, "Turno");
        validarLongitud(datos.funciones, 1000, "Funciones");
        validarLongitud(datos.modalidadContrato, 50,
                "Modalidad de contrato");
        validarLongitud(datos.banco, 50, "Banco");
        validarLongitud(datos.numeroCuenta, 30, "Número de cuenta");
        validarLongitud(datos.cci, 25, "CCI");
        validarLongitud(datos.sistemaPension, 20,
                "Sistema pensionario");
        validarLongitud(datos.nombreAfp, 30, "AFP");
        validarLongitud(datos.cuspp, 20, "CUSPP");
        validarLongitud(datos.cvArchivo, 255, "Archivo CV");

        // Evitar inconsistencias en los datos de AFP
        if (!vacio(datos.nombreAfp)
        && !"AFP".equalsIgnoreCase(datos.sistemaPension)) {

        throw new IllegalArgumentException(
            "Solo debe seleccionar una AFP cuando el sistema pensionario sea AFP."
        );
    }

        // Consultas SQL
        String sqlDuplicados = """
            SELECT id_usuario
            FROM usuarios
            WHERE dni = ? OR email = ?
            LIMIT 1
        """;

        String sqlRol = """
            SELECT id_rol
            FROM roles
            WHERE UPPER(TRIM(nombre)) = 'RECEPCIONISTA'
            LIMIT 1
        """;

        String sqlUsuario = """
            INSERT INTO usuarios (
                id_rol,
                dni,
                nombres,
                apellidos,
                email,
                telefono,
                password_hash,
                activo
            )
            VALUES (?, ?, ?, ?, ?, ?, ?, 1)
        """;

        String sqlDatos = """
            INSERT INTO datos_recepcionista (
                id_usuario,
                area,
                turno,
                funciones,
                tipo_documento,
                fecha_nacimiento,
                genero,
                estado_civil,
                direccion,
                departamento,
                provincia,
                distrito,
                contacto_emergencia,
                telefono_emergencia,
                nivel_estudios,
                especialidad,
                institucion_egreso,
                herramientas_sistemas,
                experiencia_anios,
                codigo_ficha,
                fecha_ingreso,
                modalidad_contrato,
                banco,
                numero_cuenta,
                cci,
                sistema_pension,
                nombre_afp,
                cuspp,
                cv_archivo
            )
            VALUES (
                ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?,
                ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?,
                ?, ?, ?, ?, ?, ?
            )
        """;

        // Generar contraseña cifrada
        String passwordHash =
                PasswordUtil.generarHash(datos.password);

        if (passwordHash == null || passwordHash.isBlank()) {
            throw new SQLException(
                    "No se pudo generar el hash de la contraseña."
            );
        }

        // Ejecutar transacción
        try (Connection conn = dataSourceConfig.getConnection()) {

            conn.setAutoCommit(false);

            try {

                // 1. Verificar DNI y correo duplicados
                try (PreparedStatement ps =
                             conn.prepareStatement(sqlDuplicados)) {

                    ps.setString(1, datos.dni);
                    ps.setString(2, datos.email);

                    try (ResultSet rs = ps.executeQuery()) {

                        if (rs.next()) {
                            throw new IllegalArgumentException(
                                    "El DNI o correo electrónico ya están registrados."
                            );
                        }
                    }
                }

                // 2. Obtener el rol RECEPCIONISTA
                int idRol;

                try (PreparedStatement ps =
                             conn.prepareStatement(sqlRol);
                     ResultSet rs = ps.executeQuery()) {

                    if (!rs.next()) {
                        throw new SQLException(
                                "No existe el rol RECEPCIONISTA."
                        );
                    }

                    idRol = rs.getInt("id_rol");
                }

                // 3. Insertar usuario
                long idUsuario;

                try (PreparedStatement ps =
                             conn.prepareStatement(
                                     sqlUsuario,
                                     Statement.RETURN_GENERATED_KEYS)) {

                    ps.setInt(1, idRol);
                    ps.setString(2, datos.dni);
                    ps.setString(3, datos.nombres);
                    ps.setString(4, datos.apellidos);
                    ps.setString(5, datos.email);

                    setStringOrNull(ps, 6, datos.telefono);

                    ps.setString(7, passwordHash);

                    int filas = ps.executeUpdate();

                    if (filas != 1) {
                        throw new SQLException(
                                "No se pudo registrar el usuario."
                        );
                    }

                    try (ResultSet rs = ps.getGeneratedKeys()) {

                        if (!rs.next()) {
                            throw new SQLException(
                                    "No se pudo recuperar el ID del usuario."
                            );
                        }

                        idUsuario = rs.getLong(1);
                    }
                }

                // 4. Insertar información del recepcionista
                try (PreparedStatement ps =
                             conn.prepareStatement(sqlDatos)) {

                    int i = 1;

                    ps.setLong(i++, idUsuario);

                    setStringOrNull(ps, i++, datos.area);
                    setStringOrNull(ps, i++, datos.turno);
                    setStringOrNull(ps, i++, datos.funciones);

                    setStringOrNull(ps, i++, datos.tipoDocumento);
                    setDateOrNull(ps, i++, datos.fechaNacimiento);
                    setStringOrNull(ps, i++, datos.genero);
                    setStringOrNull(ps, i++, datos.estadoCivil);

                    setStringOrNull(ps, i++, datos.direccion);
                    setStringOrNull(ps, i++, datos.departamento);
                    setStringOrNull(ps, i++, datos.provincia);
                    setStringOrNull(ps, i++, datos.distrito);

                    setStringOrNull(ps, i++, datos.contactoEmergencia);
                    setStringOrNull(ps, i++, datos.telefonoEmergencia);

                    setStringOrNull(ps, i++, datos.nivelEstudios);
                    setStringOrNull(ps, i++, datos.especialidad);
                    setStringOrNull(ps, i++, datos.institucionEgreso);
                    setStringOrNull(ps, i++, datos.herramientasSistemas);

                    ps.setInt(i++, datos.experienciaAnios);

                    setStringOrNull(ps, i++, datos.codigoFicha);
                    setDateOrNull(ps, i++, datos.fechaIngreso);
                    setStringOrNull(ps, i++, datos.modalidadContrato);

                    setStringOrNull(ps, i++, datos.banco);
                    setStringOrNull(ps, i++, datos.numeroCuenta);
                    setStringOrNull(ps, i++, datos.cci);

                    setStringOrNull(ps, i++, datos.sistemaPension);
                    setStringOrNull(ps, i++, datos.nombreAfp);
                    setStringOrNull(ps, i++, datos.cuspp);
                    setStringOrNull(ps, i++, datos.cvArchivo);

                    int filas = ps.executeUpdate();

                    if (filas != 1) {
                        throw new SQLException(
                                "No se pudieron guardar los datos del recepcionista."
                        );
                    }
                }

                // 5. Confirmar transacción
                conn.commit();

            } catch (Exception e) {

                try {
                    conn.rollback();
                } catch (SQLException rollbackError) {
                    e.addSuppressed(rollbackError);
                }

                throw e;
            }

        } catch (SQLIntegrityConstraintViolationException e) {

            throw new IllegalArgumentException(
                    "El DNI, correo u otro dato único ya está registrado.",
                    e
            );
        }
    }

    // Método auxiliar para limpiar cadenas
    private String limpiar(String valor) {
        return valor == null || valor.isBlank()
                ? null
                : valor.trim();
    }

    private boolean vacio(String valor) {
        return valor == null || valor.isBlank();
    }

    private String valorPredeterminado(
            String valor,
            String predeterminado) {

        return vacio(valor)
                ? predeterminado
                : valor.trim();
    }

    // Validar longitud máxima
    private void validarLongitud(
            String valor,
            int maximo,
            String campo) {

        if (valor != null && valor.length() > maximo) {
            throw new IllegalArgumentException(
                    "El campo " + campo
                    + " supera los " + maximo + " caracteres."
            );
        }
    }

    // Insertar cadenas admitiendo valores nulos
    private void setStringOrNull(
            PreparedStatement ps,
            int posicion,
            String valor) throws SQLException {

        if (valor == null || valor.isBlank()) {
            ps.setNull(posicion, Types.VARCHAR);
        } else {
            ps.setString(posicion, valor.trim());
        }
    }

    // Insertar fechas admitiendo valores nulos
    private void setDateOrNull(
            PreparedStatement ps,
            int posicion,
            LocalDate fecha) throws SQLException {

        if (fecha == null) {
            ps.setNull(posicion, Types.DATE);
        } else {
            ps.setDate(posicion, Date.valueOf(fecha));
        }
    }
}
