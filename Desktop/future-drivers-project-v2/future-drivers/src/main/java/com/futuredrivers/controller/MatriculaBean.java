package com.futuredrivers.controller;

import com.futuredrivers.config.DataSourceConfig;
import com.futuredrivers.service.MatriculaService;
import com.futuredrivers.util.PasswordUtil;

import jakarta.annotation.PostConstruct;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.servlet.http.Part;

import java.io.Serializable;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Named
@ViewScoped
public class MatriculaBean implements Serializable {

    private static final long serialVersionUID = 1L;

    @Inject
    private DataSourceConfig dataSourceConfig;

    @Inject
    private MatriculaService matriculaService;

    @Inject
    private SesionBean sesionBean;

    public record ItemOpcion(
            Long id,
            String etiqueta,
            BigDecimal monto,
            String tipoDescuento
    ) implements Serializable {

        public Long getId() {
            return id;
        }

        public String getEtiqueta() {
            return etiqueta;
        }

        public BigDecimal getMonto() {
            return monto;
        }

        public String getTipoDescuento() {
            return tipoDescuento;
        }
    }

    /** Bloque de disponibilidad ofrecido para seleccionar en la matrícula. */
    public static class HorarioOpcion implements Serializable {
        private static final long serialVersionUID = 1L;

        private Long idDisponibilidad;
        private Long idInstructor;
        private String nombreInstructor;
        private LocalDate fecha;
        private LocalTime horaInicio;
        private LocalTime horaFin;
        private String modalidad;
        private Integer idVehiculo;
        private boolean seleccionado;

        public Long getIdDisponibilidad() { return idDisponibilidad; }
        public void setIdDisponibilidad(Long valor) { idDisponibilidad = valor; }
        public Long getIdInstructor() { return idInstructor; }
        public void setIdInstructor(Long valor) { idInstructor = valor; }
        public String getNombreInstructor() { return nombreInstructor; }
        public void setNombreInstructor(String valor) { nombreInstructor = valor; }
        public LocalDate getFecha() { return fecha; }
        public void setFecha(LocalDate valor) { fecha = valor; }
        public LocalTime getHoraInicio() { return horaInicio; }
        public void setHoraInicio(LocalTime valor) { horaInicio = valor; }
        public LocalTime getHoraFin() { return horaFin; }
        public void setHoraFin(LocalTime valor) { horaFin = valor; }
        public String getModalidad() { return modalidad; }
        public void setModalidad(String valor) { modalidad = valor; }
        public Integer getIdVehiculo() { return idVehiculo; }
        public void setIdVehiculo(Integer valor) { idVehiculo = valor; }
        public boolean isSeleccionado() { return seleccionado; }
        public void setSeleccionado(boolean valor) { seleccionado = valor; }
    }

    private List<HorarioOpcion> horariosDisponibles = new ArrayList<>();

    private Long idAlumnoSeleccionado;
    private Long idPaqueteSeleccionado;
    private Long idOfertaSeleccionada;

    private BigDecimal montoCalculado = BigDecimal.ZERO;

    private Part archivoDni;
    private Part archivoExamenMedico;

    private boolean registrarNuevoAlumno = true;

    private String dniPostulante;
    private String nombresPostulante;
    private String apellidosPostulante;
    private String telefonoPostulante;
    private String categoriaLicencia;

    // Credenciales generadas únicamente para un alumno nuevo.
    private String correoCredencial;
    private String contrasenaInicial;

    private java.time.LocalDate fechaMatricula =
            java.time.LocalDate.now();

    private String codigoCupon;
    private BigDecimal porcentajeCupon = BigDecimal.ZERO;
    private String mensajeCupon;

    private String metodoPago = "EFECTIVO";
    private String numeroOperacion;

    private Long ultimaMatriculaId;
    private boolean matriculaCompletada;

    private List<ItemOpcion> alumnos = new ArrayList<>();
    private List<ItemOpcion> paquetes = new ArrayList<>();
    private List<ItemOpcion> ofertas = new ArrayList<>();

    private Map<Long, ItemOpcion> mapaPaquetes = new HashMap<>();
    private Map<Long, ItemOpcion> mapaOfertas = new HashMap<>();

    // =====================================================
    // INICIALIZACIÓN
    // =====================================================

    @PostConstruct
    public void init() {

        cargarCatalogos();
        cargarHorariosDisponibles();

        if (sesionBean != null
                && sesionBean.isEsAlumno()
                && sesionBean.getIdUsuario() != null) {

            idAlumnoSeleccionado = sesionBean.getIdUsuario();
            registrarNuevoAlumno = false;
        }

        recalcularMonto();
    }

    // =====================================================
    // CARGAR ALUMNOS, PAQUETES Y OFERTAS
    // =====================================================

    public void cargarCatalogos() {

        alumnos.clear();
        paquetes.clear();
        ofertas.clear();

        mapaPaquetes.clear();
        mapaOfertas.clear();

        try (Connection conn = dataSourceConfig.getConnection()) {

            String sqlAlumnos = """
                SELECT u.id_usuario,
                       u.dni,
                       u.nombres,
                       u.apellidos
                FROM usuarios u
                INNER JOIN roles r ON u.id_rol = r.id_rol
                WHERE UPPER(r.nombre) = 'ALUMNO'
                  AND u.activo = TRUE
                ORDER BY u.apellidos, u.nombres
                """;

            try (PreparedStatement ps = conn.prepareStatement(sqlAlumnos);
                 ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    alumnos.add(new ItemOpcion(
                            rs.getLong("id_usuario"),
                            rs.getString("dni") + " - "
                                    + rs.getString("nombres") + " "
                                    + rs.getString("apellidos"),
                            BigDecimal.ZERO,
                            null
                    ));
                }
            }

            String sqlPaquetes = """
                SELECT id_paquete,
                       nombre,
                       categoria_licencia,
                       precio_total
                FROM paquetes_curso
                WHERE activo = TRUE
                ORDER BY id_paquete
                """;

            try (PreparedStatement ps = conn.prepareStatement(sqlPaquetes);
                 ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    ItemOpcion item = new ItemOpcion(
                            rs.getLong("id_paquete"),
                            rs.getString("nombre") + " ("
                                    + rs.getString("categoria_licencia") + ")",
                            rs.getBigDecimal("precio_total"),
                            null
                    );

                    paquetes.add(item);
                    mapaPaquetes.put(item.id(), item);
                }
            }

            String sqlOfertas = """
                SELECT id_oferta,
                       titulo,
                       tipo_descuento,
                       valor_descuento
                FROM ofertas
                WHERE activa = TRUE
                  AND CURDATE() BETWEEN fecha_inicio AND fecha_fin
                ORDER BY id_oferta DESC
                """;

            try (PreparedStatement ps = conn.prepareStatement(sqlOfertas);
                 ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    String tipo = rs.getString("tipo_descuento");
                    BigDecimal valor = rs.getBigDecimal("valor_descuento");

                    String sufijo = "PORCENTAJE".equalsIgnoreCase(tipo)
                            ? valor + "%"
                            : "S/ " + valor;

                    ItemOpcion item = new ItemOpcion(
                            rs.getLong("id_oferta"),
                            rs.getString("titulo") + " (" + sufijo + ")",
                            valor,
                            tipo
                    );

                    ofertas.add(item);
                    mapaOfertas.put(item.id(), item);
                }
            }

            if (idPaqueteSeleccionado == null && !paquetes.isEmpty()) {
                idPaqueteSeleccionado = paquetes.get(0).id();
            }

        } catch (SQLException e) {

            agregarMensaje(
                    FacesMessage.SEVERITY_ERROR,
                    "Error de catálogo",
                    "No se pudieron cargar los catálogos: " + e.getMessage()
            );
        }

        recalcularMonto();
    }

    // =====================================================
    // HORARIOS DISPONIBLES PARA LA MATRÍCULA
    // =====================================================

    public void cargarHorariosDisponibles() {
        horariosDisponibles.clear();

        String sql = """
            SELECT d.id_disponibilidad,
                   d.id_instructor,
                   d.id_vehiculo,
                   d.fecha,
                   d.hora_inicio,
                   d.hora_fin,
                   d.modalidad,
                   u.nombres,
                   u.apellidos
            FROM disponibilidad_instructor d
            INNER JOIN usuarios u ON u.id_usuario = d.id_instructor
            INNER JOIN roles r ON r.id_rol = u.id_rol
            WHERE d.estado = 'DISPONIBLE'
              AND UPPER(r.nombre) = 'INSTRUCTOR'
              AND u.activo = TRUE
              AND (d.fecha > CURDATE()
                   OR (d.fecha = CURDATE() AND d.hora_inicio > CURTIME()))
            ORDER BY d.fecha, d.hora_inicio, u.apellidos, u.nombres
            """;

        try (Connection conn = dataSourceConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                HorarioOpcion horario = new HorarioOpcion();
                horario.setIdDisponibilidad(rs.getLong("id_disponibilidad"));
                horario.setIdInstructor(rs.getLong("id_instructor"));
                horario.setNombreInstructor(
                        rs.getString("nombres") + " " + rs.getString("apellidos"));
                horario.setFecha(rs.getDate("fecha").toLocalDate());
                horario.setHoraInicio(rs.getTime("hora_inicio").toLocalTime());
                horario.setHoraFin(rs.getTime("hora_fin").toLocalTime());
                horario.setModalidad(rs.getString("modalidad"));

                Object vehiculo = rs.getObject("id_vehiculo");
                horario.setIdVehiculo(
                        vehiculo == null ? null : ((Number) vehiculo).intValue());

                horariosDisponibles.add(horario);
            }
        } catch (SQLException e) {
            agregarMensaje(FacesMessage.SEVERITY_ERROR,
                    "Error de horarios",
                    "No se pudieron cargar los horarios disponibles: " + e.getMessage());
        }
    }

    private List<Long> obtenerIdsHorariosSeleccionados() {
        List<Long> ids = new ArrayList<>();
        for (HorarioOpcion horario : horariosDisponibles) {
            if (horario.isSeleccionado()) {
                ids.add(horario.getIdDisponibilidad());
            }
        }
        return ids;
    }

    // =====================================================
    // SELECCIÓN DE ALUMNO
    // =====================================================

    public void cambiarTipoRegistro() {

        if (sesionBean != null && sesionBean.isEsAlumno()) {

            registrarNuevoAlumno = false;
            idAlumnoSeleccionado = sesionBean.getIdUsuario();
            return;
        }

        if (registrarNuevoAlumno) {
            idAlumnoSeleccionado = null;
        } else {
            limpiarDatosNuevoAlumno();
        }
    }

    private void limpiarDatosNuevoAlumno() {
        dniPostulante = null;
        nombresPostulante = null;
        apellidosPostulante = null;
        telefonoPostulante = null;
        categoriaLicencia = null;
        correoCredencial = null;
        contrasenaInicial = null;
    }

    // =====================================================
    // SELECCIÓN DE PAQUETE
    // =====================================================

    public void seleccionarPaquete(Long idPaquete) {

        if (idPaquete == null
                || !mapaPaquetes.containsKey(idPaquete)) {

            idPaqueteSeleccionado = null;
            montoCalculado = BigDecimal.ZERO;
            return;
        }

        idPaqueteSeleccionado = idPaquete;
        recalcularMonto();
    }

    // =====================================================
    // MÉTODO DE PAGO
    // =====================================================

    public void cambiarMetodoPago(String metodo) {

        if (metodo == null) {
            return;
        }

        switch (metodo) {

            case "EFECTIVO",
                 "TRANSFERENCIA",
                 "YAPE_PLIN" -> metodoPago = metodo;

            default -> agregarMensaje(
                    FacesMessage.SEVERITY_WARN,
                    "Método de pago",
                    "El método seleccionado no es válido."
            );
        }
    }

    // =====================================================
    // CUPONES
    // =====================================================

    public void aplicarCupon() {

        if (codigoCupon == null || codigoCupon.isBlank()) {

            porcentajeCupon = BigDecimal.ZERO;
            mensajeCupon = "Ingresa un código promocional.";

            recalcularMonto();
            return;
        }

        String codigo = codigoCupon.trim().toUpperCase();

        switch (codigo) {

            case "CONDUCE10", "MTC2026" -> {
                porcentajeCupon = new BigDecimal("0.10");
                mensajeCupon = "Cupón aplicado: 10% de descuento adicional.";
            }

            case "PROMO15" -> {
                porcentajeCupon = new BigDecimal("0.15");
                mensajeCupon = "Cupón aplicado: 15% de descuento adicional.";
            }

            default -> {
                porcentajeCupon = BigDecimal.ZERO;
                mensajeCupon = "El código promocional no es válido.";
            }
        }

        recalcularMonto();
    }

    // =====================================================
    // RECALCULAR MONTO
    // =====================================================

    public void recalcularMonto() {

        ItemOpcion paquete = mapaPaquetes.get(idPaqueteSeleccionado);

        if (paquete == null || paquete.monto() == null) {
            montoCalculado = BigDecimal.ZERO;
            return;
        }

        ItemOpcion oferta = idOfertaSeleccionada == null
                ? null
                : mapaOfertas.get(idOfertaSeleccionada);

        try {

            BigDecimal subtotal = matriculaService.calcularMontoFinal(
                    paquete.monto(),
                    oferta != null ? oferta.tipoDescuento() : null,
                    oferta != null ? oferta.monto() : null
            );

            if (subtotal == null || subtotal.signum() < 0) {
                throw new IllegalStateException("Monto calculado inválido.");
            }

            if (porcentajeCupon.signum() > 0) {

                BigDecimal descuento = subtotal
                        .multiply(porcentajeCupon)
                        .setScale(2, RoundingMode.HALF_UP);

                subtotal = subtotal.subtract(descuento);
            }

            montoCalculado = subtotal
                    .max(BigDecimal.ZERO)
                    .setScale(2, RoundingMode.HALF_UP);

        } catch (Exception e) {

            montoCalculado = BigDecimal.ZERO;

            agregarMensaje(
                    FacesMessage.SEVERITY_ERROR,
                    "Error de cálculo",
                    e.getMessage()
            );
        }
    }

    // =====================================================
    // INFORMACIÓN DEL PAQUETE Y DESCUENTO
    // =====================================================

    public BigDecimal getPrecioBasePaquete() {

        ItemOpcion paquete = mapaPaquetes.get(idPaqueteSeleccionado);

        return paquete != null && paquete.monto() != null
                ? paquete.monto()
                : BigDecimal.ZERO;
    }

    public BigDecimal getDescuentoTotalAplicado() {

        return getPrecioBasePaquete()
                .subtract(montoCalculado)
                .max(BigDecimal.ZERO);
    }

    public String getNombrePaqueteActual() {

        ItemOpcion paquete = mapaPaquetes.get(idPaqueteSeleccionado);

        return paquete != null
                ? paquete.etiqueta()
                : "Sin paquete seleccionado";
    }

    // =====================================================
    // GUARDAR MATRÍCULA
    // =====================================================

    public void guardar() {

        if (matriculaCompletada) {
            agregarMensaje(FacesMessage.SEVERITY_WARN, "Aviso",
                    "Esta matrícula ya fue registrada.");
            return;
        }

        if (sesionBean == null || !sesionBean.isAutenticado()) {
            agregarMensaje(FacesMessage.SEVERITY_ERROR, "Sesión",
                    "Debes iniciar sesión para registrar una matrícula.");
            return;
        }

        if (!sesionBean.isEsAdmin() && !sesionBean.isEsRecepcionista()
                && !sesionBean.isEsInstructor() && !sesionBean.isEsAlumno()) {
            agregarMensaje(FacesMessage.SEVERITY_ERROR, "Acceso denegado",
                    "No tienes permisos para registrar matrículas.");
            return;
        }

        if (dataSourceConfig == null || matriculaService == null) {
            agregarMensaje(FacesMessage.SEVERITY_ERROR, "Error",
                    "No se encuentra configurada la conexión o el servicio.");
            return;
        }

        recalcularMonto();

        if (idPaqueteSeleccionado == null
                || !mapaPaquetes.containsKey(idPaqueteSeleccionado)) {
            agregarMensaje(FacesMessage.SEVERITY_ERROR, "Validación",
                    "Selecciona un paquete válido.");
            return;
        }

        if (montoCalculado == null || montoCalculado.signum() <= 0) {
            agregarMensaje(FacesMessage.SEVERITY_ERROR, "Validación",
                    "El monto de matrícula debe ser mayor que cero.");
            return;
        }

        if (fechaMatricula == null) {
            agregarMensaje(FacesMessage.SEVERITY_ERROR, "Validación",
                    "La fecha de matrícula no es válida.");
            return;
        }

        if (idOfertaSeleccionada != null
                && !mapaOfertas.containsKey(idOfertaSeleccionada)) {
            agregarMensaje(FacesMessage.SEVERITY_ERROR, "Validación",
                    "La oferta seleccionada no está disponible.");
            return;
        }

        List<Long> idsHorarios = obtenerIdsHorariosSeleccionados();
        if (idsHorarios.isEmpty()) {
            agregarMensaje(FacesMessage.SEVERITY_ERROR, "Horarios",
                    "Selecciona al menos un horario disponible.");
            return;
        }

        Long idRegistrador = sesionBean.getIdUsuario();
        if (idRegistrador == null) {
            agregarMensaje(FacesMessage.SEVERITY_ERROR, "Sesión",
                    "No se pudo identificar al usuario que registra la matrícula.");
            return;
        }

        correoCredencial = null;
        contrasenaInicial = null;

        try {
            Long idAlumnoEfectivo;

            if (sesionBean.isEsAlumno()) {
                // La automatrícula siempre queda asociada al alumno autenticado.
                idAlumnoEfectivo = sesionBean.getIdUsuario();
            } else {
                // Para personal administrativo/instructor se registra o recupera
                // el alumno por DNI; no se ofrece selector de alumnos existentes.
                idAlumnoEfectivo = obtenerORegistrarPostulante();
            }

            Long nuevaId = matriculaService.registrarMatriculaConHorarios(
                    idAlumnoEfectivo,
                    Math.toIntExact(idPaqueteSeleccionado),
                    idOfertaSeleccionada == null
                            ? null : Math.toIntExact(idOfertaSeleccionada),
                    montoCalculado,
                    idRegistrador,
                    obtenerCanal(),
                    archivoDni,
                    archivoExamenMedico,
                    idsHorarios
            );

            if (nuevaId == null || nuevaId <= 0) {
                throw new IllegalStateException(
                        "El servicio no devolvió un ID de matrícula válido.");
            }

            // Solo Administración y Recepción registran el pago inicial.
            if (sesionBean.isEsAdmin() || sesionBean.isEsRecepcionista()) {
                registrarPagoInicial(nuevaId, idRegistrador);
            }

            ultimaMatriculaId = nuevaId;
            matriculaCompletada = true;

            agregarMensaje(FacesMessage.SEVERITY_INFO, "Matrícula registrada",
                    "Se registró la matrícula #" + nuevaId
                            + " y se programaron " + idsHorarios.size() + " clase(s).");

            cargarCatalogos();
            cargarHorariosDisponibles();

        } catch (Exception e) {
            correoCredencial = null;
            contrasenaInicial = null;
            agregarMensaje(FacesMessage.SEVERITY_ERROR, "Error al matricular",
                    e.getMessage() != null ? e.getMessage()
                            : "No se pudo completar el registro.");
        }
    }

    // =====================================================
    // VALIDAR ALUMNO EXISTENTE
    // =====================================================

    private void validarAlumnoExistente(Long idAlumno) throws SQLException {

        String sql = """
            SELECT u.id_usuario
            FROM usuarios u
            INNER JOIN roles r ON r.id_rol = u.id_rol
            WHERE u.id_usuario = ?
              AND UPPER(r.nombre) = 'ALUMNO'
              AND u.activo = TRUE
            LIMIT 1
            """;

        try (Connection conn = dataSourceConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, idAlumno);

            try (ResultSet rs = ps.executeQuery()) {

                if (!rs.next()) {
                    throw new IllegalArgumentException(
                            "El usuario seleccionado no existe, "
                            + "no es alumno o está inactivo."
                    );
                }
            }
        }
    }

    // =====================================================
    // OBTENER O REGISTRAR ALUMNO NUEVO
    // =====================================================

    private Long obtenerORegistrarPostulante() throws Exception {

        validarPostulante();

        String dni = dniPostulante.trim();

        try (Connection conn = dataSourceConfig.getConnection()) {

            conn.setAutoCommit(false);

            try {

                String sqlBuscar = """
                    SELECT u.id_usuario,
                           u.activo,
                           r.nombre AS rol
                    FROM usuarios u
                    INNER JOIN roles r ON r.id_rol = u.id_rol
                    WHERE u.dni = ?
                    LIMIT 1
                    """;

                try (PreparedStatement ps = conn.prepareStatement(sqlBuscar)) {

                    ps.setString(1, dni);

                    try (ResultSet rs = ps.executeQuery()) {

                        if (rs.next()) {

                            Long idExistente = rs.getLong("id_usuario");
                            boolean activo = rs.getBoolean("activo");
                            String rol = rs.getString("rol");

                            if (!"ALUMNO".equalsIgnoreCase(rol)) {
                                throw new IllegalArgumentException(
                                        "El DNI ya pertenece a una cuenta "
                                        + "que no tiene el rol de alumno."
                                );
                            }

                            if (!activo) {
                                throw new IllegalArgumentException(
                                        "La cuenta de este alumno está inactiva."
                                );
                            }

                            conn.commit();
                            return idExistente;
                        }
                    }
                }

                int idRolAlumno;

                String sqlRol = """
                    SELECT id_rol
                    FROM roles
                    WHERE UPPER(nombre) = 'ALUMNO'
                    LIMIT 1
                    """;

                try (PreparedStatement ps = conn.prepareStatement(sqlRol);
                     ResultSet rs = ps.executeQuery()) {

                    if (!rs.next()) {
                        throw new SQLException(
                                "No existe el rol ALUMNO en la base de datos."
                        );
                    }

                    idRolAlumno = rs.getInt("id_rol");
                }

                // CORREO AUTOMÁTICO: FD + DNI + dominio FutureDrivers.
                // Correo automático: FD + DNI + dominio FutureDrivers.
                String emailGenerado = "FD" + dni + "@FutureDrivers.com";

                // La contraseña inicial es el DNI, guardado con hash.
                String passwordHash = PasswordUtil.generarHash(dni);

                String telefono = telefonoPostulante != null
                        ? telefonoPostulante.trim()
                        : null;

                String sqlInsert = """
                    INSERT INTO usuarios
                    (
                        id_rol,
                        dni,
                        nombres,
                        apellidos,
                        email,
                        telefono,
                        password_hash,
                        categoria_licencia,
                        activo
                    )
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, TRUE)
                    """;

                try (PreparedStatement ps = conn.prepareStatement(
                        sqlInsert,
                        Statement.RETURN_GENERATED_KEYS)) {

                    ps.setInt(1, idRolAlumno);
                    ps.setString(2, dni);
                    ps.setString(3, nombresPostulante.trim());
                    ps.setString(4, apellidosPostulante.trim());
                    ps.setString(5, emailGenerado);

                    if (telefono == null || telefono.isBlank()) {
                        ps.setNull(6, java.sql.Types.VARCHAR);
                    } else {
                        ps.setString(6, telefono);
                    }

                    ps.setString(7, passwordHash);
                    ps.setString(8, categoriaLicencia);
                    ps.executeUpdate();

                    try (ResultSet keys = ps.getGeneratedKeys()) {

                        if (keys.next()) {
                            Long nuevoId = keys.getLong(1);
                            conn.commit();

                            // Se muestran en el comprobante solo si se creó
                            // una cuenta nueva durante esta matrícula.
                            correoCredencial = emailGenerado;
                            contrasenaInicial = dni;

                            return nuevoId;
                        }
                    }
                }

                throw new SQLException(
                        "No se pudo obtener el ID del nuevo alumno."
                );

            } catch (Exception e) {

                conn.rollback();
                throw e;
            }
        }
    }

    // =====================================================
    // VALIDAR DATOS DEL POSTULANTE
    // =====================================================

    private void validarPostulante() {

        if (dniPostulante == null
                || !dniPostulante.trim().matches("\\d{8}")) {

            throw new IllegalArgumentException(
                    "El DNI debe contener exactamente 8 dígitos."
            );
        }

        if (nombresPostulante == null
                || nombresPostulante.isBlank()) {

            throw new IllegalArgumentException(
                    "Ingresa los nombres del postulante."
            );
        }

        if (apellidosPostulante == null
                || apellidosPostulante.isBlank()) {

            throw new IllegalArgumentException(
                    "Ingresa los apellidos del postulante."
            );
        }

        if (telefonoPostulante == null
                || telefonoPostulante.isBlank()) {

            throw new IllegalArgumentException(
                    "Ingresa el teléfono del postulante."
            );
        }

        if (categoriaLicencia == null
                || !java.util.Set.of(
                        "AI", "AIIA", "AIIB", "AIIIA", "AIIIB", "AIIIC"
                ).contains(categoriaLicencia.trim().toUpperCase())) {

            throw new IllegalArgumentException(
                    "Selecciona una categoría de licencia válida: AI, AIIA, AIIB, AIIIA, AIIIB o AIIIC."
            );
        }

        categoriaLicencia = categoriaLicencia.trim().toUpperCase();
    }

    // =====================================================
    // REGISTRAR PAGO INICIAL
    // =====================================================

    private void registrarPagoInicial(
            Long idMatricula,
            Long idRegistrador
    ) throws SQLException {

        if (montoCalculado == null
                || montoCalculado.signum() <= 0) {
            return;
        }

        String metodoSql = switch (metodoPago) {

            case "EFECTIVO",
                 "TRANSFERENCIA",
                 "YAPE_PLIN" -> metodoPago;

            default -> throw new IllegalArgumentException(
                    "Método de pago no válido."
            );
        };

        String comprobante =
                numeroOperacion != null
                        && !numeroOperacion.isBlank()
                        ? numeroOperacion.trim()
                        : "BOL-" + idMatricula
                                + "-" + System.currentTimeMillis();

        String sql = """
            INSERT INTO pagos
            (
                id_matricula,
                id_recepcionista,
                monto,
                metodo_pago,
                tipo_comprobante,
                numero_comprobante
            )
            VALUES (?, ?, ?, ?, 'BOLETA', ?)
            """;

        try (Connection conn = dataSourceConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, idMatricula);
            ps.setLong(2, idRegistrador);
            ps.setBigDecimal(3, montoCalculado);
            ps.setString(4, metodoSql);
            ps.setString(5, comprobante);

            ps.executeUpdate();
        }
    }

    // =====================================================
    // CANAL DE REGISTRO
    // =====================================================

    private String obtenerCanal() {

        if (sesionBean.isEsRecepcionista()) {
            return "RECEPCION";
        }

        if (sesionBean.isEsInstructor()) {
            return "INSTRUCTOR";
        }

        if (sesionBean.isEsAlumno()) {
            return "AUTOSERVICIO_ALUMNO";
        }

        return "ADMIN";
    }

    // =====================================================
    // NUEVA MATRÍCULA
    // =====================================================

    public void nuevaMatricula() {

        matriculaCompletada = false;
        ultimaMatriculaId = null;

        limpiarDatosNuevoAlumno();

        codigoCupon = null;
        porcentajeCupon = BigDecimal.ZERO;
        mensajeCupon = null;

        numeroOperacion = null;

        archivoDni = null;
        archivoExamenMedico = null;

        idOfertaSeleccionada = null;

        idAlumnoSeleccionado = sesionBean != null && sesionBean.isEsAlumno()
                ? sesionBean.getIdUsuario() : null;
        registrarNuevoAlumno = sesionBean == null || !sesionBean.isEsAlumno();

        fechaMatricula = java.time.LocalDate.now();
        metodoPago = "EFECTIVO";

        for (HorarioOpcion horario : horariosDisponibles) {
            horario.setSeleccionado(false);
        }
        cargarCatalogos();
        cargarHorariosDisponibles();
        recalcularMonto();
    }

    // =====================================================
    // MENSAJES
    // =====================================================

    private void agregarMensaje(
            FacesMessage.Severity severidad,
            String titulo,
            String detalle
    ) {

        FacesContext ctx = FacesContext.getCurrentInstance();

        if (ctx != null) {
            ctx.addMessage(
                    null,
                    new FacesMessage(severidad, titulo, detalle)
            );
        }
    }

    // =====================================================
    // GETTERS Y SETTERS
    // =====================================================

    public Long getIdAlumnoSeleccionado() {
        return idAlumnoSeleccionado;
    }

    public void setIdAlumnoSeleccionado(Long valor) {
        idAlumnoSeleccionado = valor;
    }

    public Long getIdPaqueteSeleccionado() {
        return idPaqueteSeleccionado;
    }

    public void setIdPaqueteSeleccionado(Long valor) {
        idPaqueteSeleccionado = valor;
        recalcularMonto();
    }

    public Long getIdOfertaSeleccionada() {
        return idOfertaSeleccionada;
    }

    public void setIdOfertaSeleccionada(Long valor) {
        idOfertaSeleccionada = valor;
        recalcularMonto();
    }

    public BigDecimal getMontoCalculado() {
        return montoCalculado;
    }

    public Part getArchivoDni() {
        return archivoDni;
    }

    public void setArchivoDni(Part valor) {
        archivoDni = valor;
    }

    public Part getArchivoExamenMedico() {
        return archivoExamenMedico;
    }

    public void setArchivoExamenMedico(Part valor) {
        archivoExamenMedico = valor;
    }

    public boolean isRegistrarNuevoAlumno() {
        return registrarNuevoAlumno;
    }

    public void setRegistrarNuevoAlumno(boolean valor) {

        if (sesionBean != null && sesionBean.isEsAlumno()) {
            registrarNuevoAlumno = false;
            idAlumnoSeleccionado = sesionBean.getIdUsuario();
            return;
        }

        registrarNuevoAlumno = valor;
    }

    public String getDniPostulante() {
        return dniPostulante;
    }

    public void setDniPostulante(String valor) {
        dniPostulante = valor;
    }

    public String getNombresPostulante() {
        return nombresPostulante;
    }

    public void setNombresPostulante(String valor) {
        nombresPostulante = valor;
    }

    public String getApellidosPostulante() {
        return apellidosPostulante;
    }

    public void setApellidosPostulante(String valor) {
        apellidosPostulante = valor;
    }

    public String getTelefonoPostulante() {
        return telefonoPostulante;
    }

    public void setTelefonoPostulante(String valor) {
        telefonoPostulante = valor;
    }

    public String getCategoriaLicencia() {
        return categoriaLicencia;
    }

    public void setCategoriaLicencia(String valor) {
        categoriaLicencia = valor;
    }

    public String getCorreoCredencial() {
        return correoCredencial;
    }

    public String getContrasenaInicial() {
        return contrasenaInicial;
    }

    public java.time.LocalDate getFechaMatricula() {
        return fechaMatricula;
    }

    public void setFechaMatricula(java.time.LocalDate valor) {
        fechaMatricula = valor;
    }

    public String getCodigoCupon() {
        return codigoCupon;
    }

    public void setCodigoCupon(String valor) {
        codigoCupon = valor;
    }

    public BigDecimal getPorcentajeCupon() {
        return porcentajeCupon;
    }

    public String getMensajeCupon() {
        return mensajeCupon;
    }

    public String getMetodoPago() {
        return metodoPago;
    }

    public void setMetodoPago(String valor) {
        metodoPago = valor;
    }

    public String getNumeroOperacion() {
        return numeroOperacion;
    }

    public void setNumeroOperacion(String valor) {
        numeroOperacion = valor;
    }

    public Long getUltimaMatriculaId() {
        return ultimaMatriculaId;
    }

    public boolean isMatriculaCompletada() {
        return matriculaCompletada;
    }

    public List<ItemOpcion> getAlumnos() {
        return alumnos;
    }

    public List<ItemOpcion> getPaquetes() {
        return paquetes;
    }

    public List<ItemOpcion> getOfertas() {
        return ofertas;
    }

    public List<HorarioOpcion> getHorariosDisponibles() {
        return horariosDisponibles;
    }

}
