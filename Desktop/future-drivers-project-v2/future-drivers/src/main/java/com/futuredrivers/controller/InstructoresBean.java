package com.futuredrivers.controller;

import com.futuredrivers.config.DataSourceConfig;
import com.futuredrivers.util.PasswordUtil;

import jakarta.annotation.PostConstruct;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.servlet.http.Part;

import java.io.Serializable;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Named
@ViewScoped
public class InstructoresBean implements Serializable {

    private static final long serialVersionUID = 1L;

    private static final long MAX_CV_BYTES = 10L * 1024L * 1024L;

    public static class InstructorRow implements Serializable {

        private static final long serialVersionUID = 1L;

        private final Long id;
        private final String dni;
        private final String nombres;
        private final String apellidos;
        private final String email;
        private final String telefono;
        private final String categoriaLicencia;
        private final String codigoInstructor;
        private final boolean activo;

        public InstructorRow(
                Long id,
                String dni,
                String nombres,
                String apellidos,
                String email,
                String telefono,
                String categoriaLicencia,
                String codigoInstructor,
                boolean activo) {

            this.id = id;
            this.dni = dni;
            this.nombres = nombres;
            this.apellidos = apellidos;
            this.email = email;
            this.telefono = telefono;
            this.categoriaLicencia = categoriaLicencia;
            this.codigoInstructor = codigoInstructor;
            this.activo = activo;
        }

        public Long getId() {
            return id;
        }

        public String getDni() {
            return dni;
        }

        public String getNombres() {
            return nombres;
        }

        public String getApellidos() {
            return apellidos;
        }

        public String getEmail() {
            return email;
        }

        public String getTelefono() {
            return telefono;
        }

        public String getCategoriaLicencia() {
            return categoriaLicencia;
        }

        public String getCodigoInstructor() {
            return codigoInstructor;
        }

        public boolean isActivo() {
            return activo;
        }
    }

    @Inject
    private DataSourceConfig dataSourceConfig;

    @Inject
    private SesionBean sesionBean;

    // =========================================================
    // 1. DATOS PERSONALES
    // =========================================================

    private String nombres;
    private String apellidoPaterno;
    private String apellidoMaterno;

    private String tipoDoc = "DNI";
    private String dni;
    private String fechaNacimiento;
    private String genero = "M";
    private String estadoCivil = "Soltero";

    private String telefono;
    private String direccion;
    private String ubigeo;
    private String email;
    private String contactoEmergencia;

    // =========================================================
    // 2. DATOS ACADÉMICOS Y PROFESIONALES
    // =========================================================

    private String gradoAcademico = "Licenciado";
    private String especialidad;
    private String institucionEgreso;
    private String codigoInstructor;
    private String experienciaAnios = "0";

    // =========================================================
    // 3. DATOS LABORALES
    // =========================================================

    private String codigoFicha;
    private String fechaIngreso;
    private String categoriaLicencia = "A-IIIc";
    private String modalidadContrato = "Planilla_TC";
    private String disponibilidadTurno = "Mañana";
    private String password;
    private String cursosAsignados;

    // =========================================================
    // 4. DATOS FINANCIEROS Y PENSIONES
    // =========================================================

    private String banco;
    private String numCuenta;
    private String cci;

    private String sistemaPension = "No_Aplica";
    private String nombreAfp;
    private String cuspp;

    // =========================================================
    // 5. ARCHIVO CV
    // =========================================================

    private transient Part archivoCv;
    private String nombreArchivoCv;

    // =========================================================
    // LISTA
    // =========================================================

    private List<InstructorRow> listaInstructores = new ArrayList<>();

    @PostConstruct
    public void init() {
        cargarInstructores();
    }

    // =========================================================
    // CARGAR INSTRUCTORES
    // =========================================================

    public void cargarInstructores() {

        listaInstructores = new ArrayList<>();

        if (dataSourceConfig == null) {
            return;
        }

        String sql = """
            SELECT u.id_usuario,
                   u.dni,
                   u.nombres,
                   u.apellidos,
                   u.email,
                   u.telefono,
                   u.categoria_licencia,
                   u.codigo_instructor,
                   u.activo
            FROM usuarios u
            INNER JOIN roles r ON u.id_rol = r.id_rol
            WHERE UPPER(r.nombre) = 'INSTRUCTOR'
            ORDER BY u.id_usuario DESC
            """;

        try (Connection conn = dataSourceConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                listaInstructores.add(new InstructorRow(
                        rs.getLong("id_usuario"),
                        rs.getString("dni"),
                        rs.getString("nombres"),
                        rs.getString("apellidos"),
                        rs.getString("email"),
                        rs.getString("telefono"),
                        rs.getString("categoria_licencia"),
                        rs.getString("codigo_instructor"),
                        rs.getBoolean("activo")
                ));
            }

        } catch (Exception e) {

            FacesContext.getCurrentInstance().addMessage(
                    null,
                    new FacesMessage(
                            FacesMessage.SEVERITY_ERROR,
                            "Error",
                            "No se pudo cargar la lista de instructores."
                    )
            );
        }
    }

    // =========================================================
    // REGISTRAR INSTRUCTOR
    // =========================================================

    public void registrarInstructor() {

        FacesContext ctx = FacesContext.getCurrentInstance();

        // Validar permisos de administrador
        if (sesionBean == null
                || !sesionBean.isAutenticado()
                || !sesionBean.isEsAdmin()) {

            ctx.addMessage(
                    null,
                    new FacesMessage(
                            FacesMessage.SEVERITY_ERROR,
                            "Acceso denegado",
                            "Solo un administrador puede registrar instructores."
                    )
            );
            return;
        }

        // -----------------------------------------------------
        // Limpiar y validar datos
        // -----------------------------------------------------

        String dniLimpio = limpiar(dni);
        String nombresLimpios = limpiar(nombres);
        String paterno = limpiar(apellidoPaterno);
        String materno = limpiar(apellidoMaterno);

        String apellidosCompletos =
                (paterno + " " + materno).trim();

        String emailLimpio = limpiar(email);

        if (emailLimpio.isBlank()) {
            emailLimpio = dniLimpio + "@futuredrivers.pe";
        }

        String telefonoLimpio = limpiar(telefono);
        String codigoMtcLimpio = limpiar(codigoInstructor);
        String categoriaLimpia = limpiar(categoriaLicencia);

        if (dniLimpio.length() < 8
                || nombresLimpios.isBlank()
                || paterno.isBlank()) {

            mensaje(
                    FacesMessage.SEVERITY_ERROR,
                    "Validación",
                    "Completa el DNI, nombres y apellido paterno."
            );
            return;
        }

        if (emailLimpio.length() > 120) {
            mensaje(
                    FacesMessage.SEVERITY_ERROR,
                    "Correo inválido",
                    "El correo no puede superar 120 caracteres."
            );
            return;
        }

        if (password == null || password.length() < 8) {
            mensaje(
                    FacesMessage.SEVERITY_ERROR,
                    "Contraseña inválida",
                    "La contraseña es obligatoria y debe tener al menos 8 caracteres."
            );
            return;
        }

        int experiencia;

        try {
            experiencia = Integer.parseInt(
                    experienciaAnios == null || experienciaAnios.isBlank()
                            ? "0"
                            : experienciaAnios.trim()
            );

            if (experiencia < 0 || experiencia > 60) {
                throw new NumberFormatException();
            }

        } catch (NumberFormatException e) {
            mensaje(
                    FacesMessage.SEVERITY_ERROR,
                    "Experiencia inválida",
                    "Los años de experiencia deben ser un número entre 0 y 60."
            );
            return;
        }

        LocalDate nacimiento;
        LocalDate ingreso;

        try {
            nacimiento = convertirFecha(fechaNacimiento);
            ingreso = convertirFecha(fechaIngreso);

            if (nacimiento != null && nacimiento.isAfter(LocalDate.now())) {
                throw new IllegalArgumentException(
                        "La fecha de nacimiento no puede ser futura."
                );
            }

            if (ingreso != null && ingreso.isAfter(LocalDate.now())) {
                throw new IllegalArgumentException(
                        "La fecha de ingreso no puede ser futura."
                );
            }

        } catch (Exception e) {
            mensaje(
                    FacesMessage.SEVERITY_ERROR,
                    "Fecha inválida",
                    e.getMessage() != null
                            ? e.getMessage()
                            : "Verifica las fechas ingresadas."
            );
            return;
        }

        // Validar archivo CV
        String extensionCv = null;

        if (archivoCv != null && archivoCv.getSize() > 0) {

            if (archivoCv.getSize() > MAX_CV_BYTES) {
                mensaje(
                        FacesMessage.SEVERITY_ERROR,
                        "Archivo demasiado grande",
                        "El CV no puede superar los 10 MB."
                );
                return;
            }

            extensionCv = obtenerExtensionCv(archivoCv);

            if (extensionCv == null) {
                mensaje(
                        FacesMessage.SEVERITY_ERROR,
                        "Archivo inválido",
                        "Solo se permiten archivos PDF, DOC o DOCX."
                );
                return;
            }
        }

        // -----------------------------------------------------
        // Registrar en ambas tablas
        // -----------------------------------------------------

        String sqlUsuario = """
            INSERT INTO usuarios (
                id_rol,
                dni,
                nombres,
                apellidos,
                email,
                telefono,
                password_hash,
                categoria_licencia,
                codigo_instructor,
                activo
            )
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, TRUE)
            """;

        String sqlDatosInstructor = """
            INSERT INTO datos_instructor (
                id_usuario,
                tipo_documento,
                fecha_nacimiento,
                genero,
                estado_civil,
                direccion,
                ubigeo,
                contacto_emergencia,
                grado_academico,
                especialidad,
                institucion_egreso,
                experiencia_anios,
                archivo_cv,
                codigo_ficha,
                fecha_ingreso,
                modalidad_contrato,
                disponibilidad_turno,
                cursos_asignados,
                banco,
                num_cuenta,
                cci,
                sistema_pension,
                nombre_afp,
                cuspp
            )
            VALUES (
                ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?,
                ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?
            )
            """;

        Path archivoGuardado = null;

        try (Connection conn = dataSourceConfig.getConnection()) {

            conn.setAutoCommit(false);

            try {

                // 1. Verificar duplicados
                if (existeUsuarioPorDniOEmail(
                        conn,
                        dniLimpio,
                        emailLimpio
                )) {

                    conn.rollback();

                    mensaje(
                            FacesMessage.SEVERITY_WARN,
                            "Registro duplicado",
                            "Ya existe un usuario con ese DNI o correo."
                    );
                    return;
                }

                // 2. Obtener rol
                int idRolInstructor = obtenerIdRolInstructor(conn);

                // 3. Hash de contraseña
                String passwordHash =
                        PasswordUtil.generarHash(password);

                // 4. Insertar usuario
                long nuevoIdUsuario;

                try (PreparedStatement ps = conn.prepareStatement(
                        sqlUsuario,
                        PreparedStatement.RETURN_GENERATED_KEYS
                )) {

                    ps.setInt(1, idRolInstructor);
                    ps.setString(2, dniLimpio);
                    ps.setString(3, nombresLimpios);
                    ps.setString(4, apellidosCompletos);
                    ps.setString(5, emailLimpio);
                    ps.setString(6, telefonoLimpio);
                    ps.setString(7, passwordHash);
                    ps.setString(8, categoriaLimpia);
                    ps.setString(9, codigoMtcLimpio);

                    ps.executeUpdate();

                    try (ResultSet keys = ps.getGeneratedKeys()) {

                        if (!keys.next()) {
                            throw new SQLException(
                                    "No se pudo obtener el ID del instructor."
                            );
                        }

                        nuevoIdUsuario = keys.getLong(1);
                    }
                }

                // 5. Guardar CV si fue seleccionado
                if (archivoCv != null && archivoCv.getSize() > 0) {

                    String nombreSeguro =
                            "instructor_" + nuevoIdUsuario
                                    + "_" + UUID.randomUUID()
                                    + extensionCv;

                    archivoGuardado = guardarCv(
                            archivoCv,
                            nombreSeguro
                    );

                    nombreArchivoCv = nombreSeguro;
                }

                // 6. Insertar ficha del instructor
                try (PreparedStatement ps =
                             conn.prepareStatement(sqlDatosInstructor)) {

                    int i = 1;

                    ps.setLong(i++, nuevoIdUsuario);
                    ps.setString(i++, limpiar(tipoDoc));
                    setFecha(ps, i++, nacimiento);
                    ps.setString(i++, limpiar(genero));
                    ps.setString(i++, limpiar(estadoCivil));
                    ps.setString(i++, limpiar(direccion));
                    ps.setString(i++, limpiar(ubigeo));
                    ps.setString(i++, limpiar(contactoEmergencia));
                    ps.setString(i++, limpiar(gradoAcademico));
                    ps.setString(i++, limpiar(especialidad));
                    ps.setString(i++, limpiar(institucionEgreso));
                    ps.setInt(i++, experiencia);
                    ps.setString(i++, nombreArchivoCv);
                    ps.setString(i++, limpiar(codigoFicha));
                    setFecha(ps, i++, ingreso);
                    ps.setString(i++, limpiar(modalidadContrato));
                    ps.setString(i++, limpiar(disponibilidadTurno));
                    ps.setString(i++, limpiar(cursosAsignados));
                    ps.setString(i++, limpiar(banco));
                    ps.setString(i++, limpiar(numCuenta));
                    ps.setString(i++, limpiar(cci));
                    ps.setString(i++, limpiar(sistemaPension));
                    ps.setString(i++, limpiar(nombreAfp));
                    ps.setString(i++, limpiar(cuspp));

                    ps.executeUpdate();
                }

                // 7. Auditoría
                registrarAuditoria(
                        conn,
                        nuevoIdUsuario,
                        dniLimpio
                );

                // 8. Confirmar transacción
                conn.commit();

                mensaje(
                        FacesMessage.SEVERITY_INFO,
                        "Instructor registrado",
                        "Se registró correctamente a "
                                + nombresLimpios + " "
                                + apellidosCompletos
                                + ". Usuario: " + emailLimpio
                );

                limpiarFormulario();
                cargarInstructores();

            } catch (Exception ex) {

                conn.rollback();

                // Si el archivo se guardó pero la transacción falla,
                // eliminar el archivo para no dejarlo huérfano.
                eliminarArchivo(archivoGuardado);

                throw ex;

            } finally {

                conn.setAutoCommit(true);
            }

        } catch (SQLException e) {

            mensaje(
                    FacesMessage.SEVERITY_ERROR,
                    "Error de base de datos",
                    "No se pudo registrar el instructor. "
                            + e.getMessage()
            );

        } catch (Exception e) {

            mensaje(
                    FacesMessage.SEVERITY_ERROR,
                    "Error al registrar",
                    "No se pudo completar el registro: "
                            + e.getMessage()
            );
        }
    }

    // =========================================================
    // VERIFICAR DUPLICADOS
    // =========================================================

    private boolean existeUsuarioPorDniOEmail(
            Connection conn,
            String dniVal,
            String emailVal
    ) throws SQLException {

        String sql = """
            SELECT 1
            FROM usuarios
            WHERE dni = ? OR email = ?
            LIMIT 1
            """;

        try (PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, dniVal);
            ps.setString(2, emailVal);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    // =========================================================
    // OBTENER ROL INSTRUCTOR
    // =========================================================

    private int obtenerIdRolInstructor(
            Connection conn
    ) throws SQLException {

        String sql = """
            SELECT id_rol
            FROM roles
            WHERE UPPER(nombre) = 'INSTRUCTOR'
            LIMIT 1
            """;

        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            if (rs.next()) {
                return rs.getInt("id_rol");
            }
        }

        throw new SQLException(
                "No se encontró el rol INSTRUCTOR en la tabla roles."
        );
    }

    // =========================================================
    // AUDITORÍA
    // =========================================================

    private void registrarAuditoria(
            Connection conn,
            long idInstructorCreado,
            String dniInstructor
    ) {

        if (sesionBean == null
                || sesionBean.getIdUsuario() == null) {
            return;
        }

        String sql = """
            INSERT INTO auditoria_sistema (
                id_usuario,
                accion,
                tabla_afectada,
                detalle
            )
            VALUES (?, 'REGISTRAR_INSTRUCTOR', 'usuarios', ?)
            """;

        String detalle =
                "Instructor ID=" + idInstructorCreado
                        + ", DNI=" + dniInstructor
                        + ", Categoria=" + limpiar(categoriaLicencia)
                        + ", Codigo=" + limpiar(codigoInstructor)
                        + ", Contrato=" + limpiar(modalidadContrato)
                        + ", Turno=" + limpiar(disponibilidadTurno);

        try (PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, sesionBean.getIdUsuario());
            ps.setString(2, detalle);
            ps.executeUpdate();

        } catch (Exception ignored) {
            // La auditoría no debe impedir el registro.
        }
    }

    // =========================================================
    // MANEJO DEL CV
    // =========================================================

    private String obtenerExtensionCv(Part archivo) {

        String nombre = archivo.getSubmittedFileName();

        if (nombre == null || nombre.isBlank()) {
            return null;
        }

        String nombreLower = nombre.toLowerCase(Locale.ROOT);

        if (nombreLower.endsWith(".pdf")) {
            return ".pdf";
        }

        if (nombreLower.endsWith(".doc")) {
            return ".doc";
        }

        if (nombreLower.endsWith(".docx")) {
            return ".docx";
        }

        return null;
    }

    private Path guardarCv(
            Part archivo,
            String nombreSeguro
    ) throws IOException {

        String carpetaConfigurada =
                System.getenv("FUTURE_DRIVERS_UPLOAD_DIR");

        Path carpeta;

        if (carpetaConfigurada == null
                || carpetaConfigurada.isBlank()) {

            carpeta = Paths.get(
                    System.getProperty("user.home"),
                    "future-drivers-uploads",
                    "instructores"
            );

        } else {

            carpeta = Paths.get(carpetaConfigurada)
                    .resolve("instructores");
        }

        Files.createDirectories(carpeta);

        Path destino = carpeta.resolve(nombreSeguro);

        archivo.write(destino.toString());

        return destino;
    }

    private void eliminarArchivo(Path archivo) {

        if (archivo == null) {
            return;
        }

        try {
            Files.deleteIfExists(archivo);
        } catch (IOException ignored) {
        }
    }

    // =========================================================
    // UTILIDADES
    // =========================================================

    private String limpiar(String valor) {
        return valor == null ? "" : valor.trim();
    }

    private LocalDate convertirFecha(String valor) {

        if (valor == null || valor.isBlank()) {
            return null;
        }

        return LocalDate.parse(valor.trim());
    }

    private void setFecha(
            PreparedStatement ps,
            int indice,
            LocalDate fecha
    ) throws SQLException {

        if (fecha == null) {
            ps.setNull(indice, java.sql.Types.DATE);
        } else {
            ps.setDate(indice, Date.valueOf(fecha));
        }
    }

    private void mensaje(
            FacesMessage.Severity severity,
            String titulo,
            String detalle
    ) {

        FacesContext.getCurrentInstance().addMessage(
                null,
                new FacesMessage(severity, titulo, detalle)
        );
    }

    // =========================================================
    // LIMPIAR FORMULARIO
    // =========================================================

    public void limpiarFormulario() {

        nombres = null;
        apellidoPaterno = null;
        apellidoMaterno = null;

        tipoDoc = "DNI";
        dni = null;
        fechaNacimiento = null;
        genero = "M";
        estadoCivil = "Soltero";

        telefono = null;
        direccion = null;
        ubigeo = null;
        email = null;
        contactoEmergencia = null;

        gradoAcademico = "Licenciado";
        especialidad = null;
        institucionEgreso = null;
        codigoInstructor = null;
        experienciaAnios = "0";

        codigoFicha = null;
        fechaIngreso = null;
        categoriaLicencia = "A-IIIc";
        modalidadContrato = "Planilla_TC";
        disponibilidadTurno = "Mañana";
        password = null;
        cursosAsignados = null;

        banco = null;
        numCuenta = null;
        cci = null;
        sistemaPension = "No_Aplica";
        nombreAfp = null;
        cuspp = null;

        archivoCv = null;
        nombreArchivoCv = null;
    }

    // =========================================================
    // GETTERS Y SETTERS
    // =========================================================

    public String getNombres() { return nombres; }
    public void setNombres(String nombres) { this.nombres = nombres; }

    public String getApellidoPaterno() { return apellidoPaterno; }
    public void setApellidoPaterno(String apellidoPaterno) { this.apellidoPaterno = apellidoPaterno; }

    public String getApellidoMaterno() { return apellidoMaterno; }
    public void setApellidoMaterno(String apellidoMaterno) { this.apellidoMaterno = apellidoMaterno; }

    public String getTipoDoc() { return tipoDoc; }
    public void setTipoDoc(String tipoDoc) { this.tipoDoc = tipoDoc; }

    public String getDni() { return dni; }
    public void setDni(String dni) { this.dni = dni; }

    public String getFechaNacimiento() { return fechaNacimiento; }
    public void setFechaNacimiento(String fechaNacimiento) { this.fechaNacimiento = fechaNacimiento; }

    public String getGenero() { return genero; }
    public void setGenero(String genero) { this.genero = genero; }

    public String getEstadoCivil() { return estadoCivil; }
    public void setEstadoCivil(String estadoCivil) { this.estadoCivil = estadoCivil; }

    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }

    public String getDireccion() { return direccion; }
    public void setDireccion(String direccion) { this.direccion = direccion; }

    public String getUbigeo() { return ubigeo; }
    public void setUbigeo(String ubigeo) { this.ubigeo = ubigeo; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getContactoEmergencia() { return contactoEmergencia; }
    public void setContactoEmergencia(String contactoEmergencia) { this.contactoEmergencia = contactoEmergencia; }

    public String getGradoAcademico() { return gradoAcademico; }
    public void setGradoAcademico(String gradoAcademico) { this.gradoAcademico = gradoAcademico; }

    public String getEspecialidad() { return especialidad; }
    public void setEspecialidad(String especialidad) { this.especialidad = especialidad; }

    public String getInstitucionEgreso() { return institucionEgreso; }
    public void setInstitucionEgreso(String institucionEgreso) { this.institucionEgreso = institucionEgreso; }

    public String getCodigoInstructor() { return codigoInstructor; }
    public void setCodigoInstructor(String codigoInstructor) { this.codigoInstructor = codigoInstructor; }

    public String getExperienciaAnios() { return experienciaAnios; }
    public void setExperienciaAnios(String experienciaAnios) { this.experienciaAnios = experienciaAnios; }

    public String getCodigoFicha() { return codigoFicha; }
    public void setCodigoFicha(String codigoFicha) { this.codigoFicha = codigoFicha; }

    public String getFechaIngreso() { return fechaIngreso; }
    public void setFechaIngreso(String fechaIngreso) { this.fechaIngreso = fechaIngreso; }

    public String getCategoriaLicencia() { return categoriaLicencia; }
    public void setCategoriaLicencia(String categoriaLicencia) { this.categoriaLicencia = categoriaLicencia; }

    public String getModalidadContrato() { return modalidadContrato; }
    public void setModalidadContrato(String modalidadContrato) { this.modalidadContrato = modalidadContrato; }

    public String getDisponibilidadTurno() { return disponibilidadTurno; }
    public void setDisponibilidadTurno(String disponibilidadTurno) { this.disponibilidadTurno = disponibilidadTurno; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getCursosAsignados() { return cursosAsignados; }
    public void setCursosAsignados(String cursosAsignados) { this.cursosAsignados = cursosAsignados; }

    public String getBanco() { return banco; }
    public void setBanco(String banco) { this.banco = banco; }

    public String getNumCuenta() { return numCuenta; }
    public void setNumCuenta(String numCuenta) { this.numCuenta = numCuenta; }

    public String getCci() { return cci; }
    public void setCci(String cci) { this.cci = cci; }

    public String getSistemaPension() { return sistemaPension; }
    public void setSistemaPension(String sistemaPension) { this.sistemaPension = sistemaPension; }

    public String getNombreAfp() { return nombreAfp; }
    public void setNombreAfp(String nombreAfp) { this.nombreAfp = nombreAfp; }

    public String getCuspp() { return cuspp; }
    public void setCuspp(String cuspp) { this.cuspp = cuspp; }

    public Part getArchivoCv() { return archivoCv; }
    public void setArchivoCv(Part archivoCv) { this.archivoCv = archivoCv; }

    public String getNombreArchivoCv() { return nombreArchivoCv; }
    public void setNombreArchivoCv(String nombreArchivoCv) { this.nombreArchivoCv = nombreArchivoCv; }

    public List<InstructorRow> getListaInstructores() {
        return listaInstructores;
    }
}
