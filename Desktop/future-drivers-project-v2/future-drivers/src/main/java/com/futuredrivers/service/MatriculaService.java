
package com.futuredrivers.service;

import com.futuredrivers.config.DataSourceConfig;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.servlet.http.Part;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@ApplicationScoped
public class MatriculaService {

    @Inject
    private DataSourceConfig dataSourceConfig;

    private static final String UPLOAD_DIR = "uploads/matriculas";

    private static final SecureRandom RANDOM = new SecureRandom();

    // =====================================================
    // CALCULAR MONTO FINAL
    // =====================================================

    public BigDecimal calcularMontoFinal(
            BigDecimal precioBase,
            String tipoDescuento,
            BigDecimal valorDescuento) {

        if (precioBase == null) {
            return BigDecimal.ZERO;
        }

        if (tipoDescuento == null || valorDescuento == null) {
            return precioBase.setScale(2, RoundingMode.HALF_UP);
        }

        BigDecimal finalPrice;

        if ("PORCENTAJE".equalsIgnoreCase(tipoDescuento)) {

            BigDecimal descuento = precioBase
                    .multiply(valorDescuento)
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);

            finalPrice = precioBase.subtract(descuento);

        } else {

            finalPrice = precioBase.subtract(valorDescuento);
        }

        return finalPrice.max(BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP);
    }

    // =====================================================
    // GUARDAR DOCUMENTOS
    // =====================================================

    public String guardarDocumento(Part archivo, String prefijo)
            throws IOException {

        if (archivo == null || archivo.getSize() == 0) {
            return null;
        }

        Path carpeta = Paths.get(UPLOAD_DIR);

        Files.createDirectories(carpeta);

        String nombreOriginal = Paths.get(
                archivo.getSubmittedFileName()
        ).getFileName().toString();

        String extension = "";

        int dot = nombreOriginal.lastIndexOf('.');

        if (dot >= 0) {
            extension = nombreOriginal.substring(dot);
        }

        String nombreSeguro = prefijo + "_"
                + UUID.randomUUID()
                + extension;

        Path destino = carpeta.resolve(nombreSeguro);

        try (InputStream in = archivo.getInputStream()) {

            Files.copy(
                    in,
                    destino,
                    StandardCopyOption.REPLACE_EXISTING
            );
        }

        return destino.toString().replace("\\", "/");
    }

    // =====================================================
    // REGISTRAR MATRÍCULA ORIGINAL
    // Se conserva para no afectar otros módulos.
    // =====================================================

    public Long registrarMatricula(
            Long idAlumno,
            Integer idPaquete,
            Integer idOferta,
            BigDecimal montoFinal,
            Long registradoPor,
            String canalOrigen,
            Part docDni,
            Part examenMedico) throws Exception {

        String rutaDni = guardarDocumento(docDni, "dni");
        String rutaMedico = guardarDocumento(examenMedico, "medico");

        String sql = """
            INSERT INTO matriculas
            (
                id_alumno,
                id_paquete,
                id_oferta,
                monto_final,
                registrado_por,
                canal_origen,
                fecha_matricula,
                ruta_doc_dni,
                ruta_examen_medico,
                estado_tramite_externo,
                estado_matricula
            )
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?,
                    'PENDIENTE_MEDICO', 'PENDIENTE_PAGO')
            """;

        try (Connection conn = dataSourceConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     sql,
                     Statement.RETURN_GENERATED_KEYS)) {

            ps.setLong(1, idAlumno);
            ps.setInt(2, idPaquete);

            if (idOferta != null && idOferta > 0) {
                ps.setInt(3, idOferta);
            } else {
                ps.setNull(3, Types.INTEGER);
            }

            ps.setBigDecimal(4, montoFinal);
            ps.setLong(5, registradoPor);
            ps.setString(6, canalOrigen);
            ps.setDate(7, java.sql.Date.valueOf(LocalDate.now()));
            ps.setString(8, rutaDni);
            ps.setString(9, rutaMedico);

            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {

                if (keys.next()) {
                    return keys.getLong(1);
                }
            }
        }

        return null;
    }

    // =====================================================
    // REGISTRAR MATRÍCULA CON VARIOS HORARIOS
    // =====================================================

    public Long registrarMatriculaConHorarios(
            Long idAlumno,
            Integer idPaquete,
            Integer idOferta,
            BigDecimal montoFinal,
            Long registradoPor,
            String canalOrigen,
            Part docDni,
            Part examenMedico,
            List<Long> idsHorarios) throws Exception {

        // -------------------------------------------------
        // 1. VALIDACIONES INICIALES
        // -------------------------------------------------

        if (idAlumno == null || idAlumno <= 0) {
            throw new IllegalArgumentException(
                    "El alumno no es válido."
            );
        }

        if (idPaquete == null || idPaquete <= 0) {
            throw new IllegalArgumentException(
                    "Debes seleccionar un paquete válido."
            );
        }

        if (registradoPor == null || registradoPor <= 0) {
            throw new IllegalArgumentException(
                    "No se pudo identificar al usuario que registra."
            );
        }

        if (montoFinal == null || montoFinal.signum() <= 0) {
            throw new IllegalArgumentException(
                    "El monto de matrícula debe ser mayor que cero."
            );
        }

        if (idsHorarios == null || idsHorarios.isEmpty()) {
            throw new IllegalArgumentException(
                    "Selecciona al menos un horario disponible."
            );
        }

        // Eliminar duplicados y ordenar los identificadores.
        Set<Long> idsUnicos = new HashSet<>(idsHorarios);

        if (idsUnicos.contains(null)
                || idsUnicos.contains(0L)
                || idsUnicos.stream().anyMatch(id -> id < 0)) {

            throw new IllegalArgumentException(
                    "La selección contiene horarios no válidos."
            );
        }

        List<Long> idsOrdenados = new ArrayList<>(idsUnicos);
        idsOrdenados.sort(Long::compareTo);

        // -------------------------------------------------
        // 2. GUARDAR DOCUMENTOS
        // -------------------------------------------------

        String rutaDni = guardarDocumento(docDni, "dni");
        String rutaMedico = guardarDocumento(examenMedico, "medico");

        // -------------------------------------------------
        // 3. INICIAR TRANSACCIÓN
        // -------------------------------------------------

        try (Connection conn = dataSourceConfig.getConnection()) {

            conn.setAutoCommit(false);

            try {

                List<BloqueHorario> bloques = new ArrayList<>();

                // -------------------------------------------------
                // 4. BLOQUEAR Y VALIDAR HORARIOS
                // -------------------------------------------------

                String sqlHorario = """
                    SELECT
                        id_disponibilidad,
                        id_instructor,
                        id_vehiculo,
                        fecha,
                        hora_inicio,
                        hora_fin,
                        modalidad
                    FROM disponibilidad_instructor
                    WHERE id_disponibilidad = ?
                      AND estado = 'DISPONIBLE'
                    FOR UPDATE
                    """;

                try (PreparedStatement ps = conn.prepareStatement(
                        sqlHorario)) {

                    for (Long idHorario : idsOrdenados) {

                        ps.setLong(1, idHorario);

                        try (ResultSet rs = ps.executeQuery()) {

                            if (!rs.next()) {
                                throw new IllegalStateException(
                                        "Uno de los horarios seleccionados "
                                        + "ya no está disponible. "
                                        + "Actualiza la página y vuelve a seleccionar."
                                );
                            }

                            BloqueHorario bloque = new BloqueHorario();

                            bloque.idDisponibilidad =
                                    rs.getLong("id_disponibilidad");

                            bloque.idInstructor =
                                    rs.getLong("id_instructor");

                            Object vehiculo = rs.getObject("id_vehiculo");

                            bloque.idVehiculo = vehiculo == null
                                    ? null
                                    : ((Number) vehiculo).intValue();

                            // Validar fecha antes de convertirla.
                            java.sql.Date fechaSql = rs.getDate("fecha");

                            // Validar hora de inicio antes de convertirla.
                            java.sql.Time horaInicioSql =
                                    rs.getTime("hora_inicio");

                            // Validar hora de fin antes de convertirla.
                            java.sql.Time horaFinSql =
                                    rs.getTime("hora_fin");

                            if (fechaSql == null
                                    || horaInicioSql == null
                                    || horaFinSql == null
                                    || bloque.idInstructor <= 0) {

                                throw new IllegalStateException(
                                        "Uno de los horarios tiene información incompleta."
                                );
                            }

                            bloque.fecha = fechaSql.toLocalDate();
                            bloque.horaInicio = horaInicioSql.toLocalTime();
                            bloque.horaFin = horaFinSql.toLocalTime();

                            bloque.modalidad = rs.getString("modalidad");

                            LocalDateTime inicio = LocalDateTime.of(
                                    bloque.fecha,
                                    bloque.horaInicio
                            );

                            if (!inicio.isAfter(LocalDateTime.now())) {
                                throw new IllegalStateException(
                                        "Uno de los horarios seleccionados "
                                        + "ya pasó. Selecciona otro horario."
                                );
                            }

                            if (!bloque.horaFin.isAfter(bloque.horaInicio)) {
                                throw new IllegalStateException(
                                        "Uno de los horarios tiene horas incorrectas."
                                );
                            }

                            if (bloque.modalidad == null
                                    || (!"PRACTICA".equalsIgnoreCase(bloque.modalidad)
                                    && !"TEORICA".equalsIgnoreCase(bloque.modalidad))) {

                                throw new IllegalStateException(
                                        "La modalidad de uno de los horarios no es válida."
                                );
                            }

                            bloques.add(bloque);
                        }
                    }
                }

                // -------------------------------------------------
                // 5. VALIDAR CRUCES ENTRE HORARIOS SELECCIONADOS
                // -------------------------------------------------

                validarCrucesEntreBloques(bloques);

                // -------------------------------------------------
                // 6. VALIDAR CRUCES CON CLASES YA PROGRAMADAS
                // -------------------------------------------------

                for (BloqueHorario bloque : bloques) {
                    validarConflictoConClases(conn, bloque);
                }

                // -------------------------------------------------
                // 7. INSERTAR UNA SOLA MATRÍCULA
                // -------------------------------------------------

                String sqlMatricula = """
                    INSERT INTO matriculas
                    (
                        id_alumno,
                        id_paquete,
                        id_oferta,
                        monto_final,
                        registrado_por,
                        canal_origen,
                        fecha_matricula,
                        ruta_doc_dni,
                        ruta_examen_medico,
                        estado_tramite_externo,
                        estado_matricula
                    )
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?,
                            'PENDIENTE_MEDICO', 'PENDIENTE_PAGO')
                    """;

                Long idMatricula;

                try (PreparedStatement ps = conn.prepareStatement(
                        sqlMatricula,
                        Statement.RETURN_GENERATED_KEYS)) {

                    ps.setLong(1, idAlumno);
                    ps.setInt(2, idPaquete);

                    if (idOferta != null && idOferta > 0) {
                        ps.setInt(3, idOferta);
                    } else {
                        ps.setNull(3, Types.INTEGER);
                    }

                    ps.setBigDecimal(4, montoFinal);
                    ps.setLong(5, registradoPor);
                    ps.setString(6, canalOrigen);

                    ps.setDate(
                            7,
                            java.sql.Date.valueOf(LocalDate.now())
                    );

                    if (rutaDni != null) {
                        ps.setString(8, rutaDni);
                    } else {
                        ps.setNull(8, Types.VARCHAR);
                    }

                    if (rutaMedico != null) {
                        ps.setString(9, rutaMedico);
                    } else {
                        ps.setNull(9, Types.VARCHAR);
                    }

                    ps.executeUpdate();

                    try (ResultSet keys = ps.getGeneratedKeys()) {

                        if (!keys.next()) {
                            throw new SQLException(
                                    "No se pudo obtener el ID de la matrícula."
                            );
                        }

                        idMatricula = keys.getLong(1);
                    }
                }

                // -------------------------------------------------
                // 8. CREAR UNA CLASE POR CADA HORARIO
                // -------------------------------------------------

                String sqlClase = """
                    INSERT INTO clases
                    (
                        id_matricula,
                        id_instructor,
                        id_vehiculo,
                        tipo_clase,
                        fecha_hora_inicio,
                        fecha_hora_fin,
                        pin_validacion,
                        estado
                    )
                    VALUES (?, ?, ?, ?, ?, ?, ?, 'PROGRAMADA')
                    """;

                try (PreparedStatement ps = conn.prepareStatement(sqlClase)) {

                    for (BloqueHorario bloque : bloques) {

                        LocalDateTime fechaHoraInicio =
                                LocalDateTime.of(
                                        bloque.fecha,
                                        bloque.horaInicio
                                );

                        LocalDateTime fechaHoraFin =
                                LocalDateTime.of(
                                        bloque.fecha,
                                        bloque.horaFin
                                );

                        ps.setLong(1, idMatricula);
                        ps.setLong(2, bloque.idInstructor);

                        if (bloque.idVehiculo != null) {
                            ps.setInt(3, bloque.idVehiculo);
                        } else {
                            ps.setNull(3, Types.INTEGER);
                        }

                        ps.setString(4, bloque.modalidad);

                        ps.setTimestamp(
                                5,
                                java.sql.Timestamp.valueOf(fechaHoraInicio)
                        );

                        ps.setTimestamp(
                                6,
                                java.sql.Timestamp.valueOf(fechaHoraFin)
                        );

                        ps.setString(7, generarPin());

                        ps.executeUpdate();
                    }
                }

                // -------------------------------------------------
                // 9. CAMBIAR DISPONIBILIDAD A RESERVADO
                // -------------------------------------------------

                String sqlReservar = """
                    UPDATE disponibilidad_instructor
                    SET estado = 'RESERVADO'
                    WHERE id_disponibilidad = ?
                      AND estado = 'DISPONIBLE'
                    """;

                try (PreparedStatement ps = conn.prepareStatement(
                        sqlReservar)) {

                    for (BloqueHorario bloque : bloques) {

                        ps.setLong(1, bloque.idDisponibilidad);

                        int filas = ps.executeUpdate();

                        if (filas != 1) {
                            throw new SQLException(
                                    "No se pudo reservar uno de los horarios. "
                                    + "La operación será cancelada."
                            );
                        }
                    }
                }

                // -------------------------------------------------
                // 10. CONFIRMAR TRANSACCIÓN
                // -------------------------------------------------

                conn.commit();

                return idMatricula;

            } catch (Exception e) {

                try {
                    conn.rollback();
                } catch (SQLException errorRollback) {
                    e.addSuppressed(errorRollback);
                }

                throw e;
            }
        }
    }

    // =====================================================
    // VALIDAR CRUCES ENTRE LOS HORARIOS SELECCIONADOS
    // =====================================================

    private void validarCrucesEntreBloques(
            List<BloqueHorario> bloques) {

        for (int i = 0; i < bloques.size(); i++) {

            BloqueHorario a = bloques.get(i);

            LocalDateTime inicioA = LocalDateTime.of(
                    a.fecha,
                    a.horaInicio
            );

            LocalDateTime finA = LocalDateTime.of(
                    a.fecha,
                    a.horaFin
            );

            for (int j = i + 1; j < bloques.size(); j++) {

                BloqueHorario b = bloques.get(j);

                LocalDateTime inicioB = LocalDateTime.of(
                        b.fecha,
                        b.horaInicio
                );

                LocalDateTime finB = LocalDateTime.of(
                        b.fecha,
                        b.horaFin
                );

                boolean seCruzan = inicioA.isBefore(finB)
                        && finA.isAfter(inicioB);

                if (!seCruzan) {
                    continue;
                }

                // CORRECCIÓN: comparar los valores de los Long.
                boolean mismoInstructor =
                        Objects.equals(a.idInstructor, b.idInstructor);

                boolean mismoVehiculo =
                        a.idVehiculo != null
                        && b.idVehiculo != null
                        && a.idVehiculo.equals(b.idVehiculo);

                if (mismoInstructor || mismoVehiculo) {

                    throw new IllegalArgumentException(
                            "Los horarios seleccionados se cruzan "
                            + "para un mismo instructor o vehículo. "
                            + "Revisa tu selección."
                    );
                }
            }
        }
    }

    // =====================================================
    // VALIDAR CONFLICTO CON CLASES EXISTENTES
    // =====================================================

    private void validarConflictoConClases(
            Connection conn,
            BloqueHorario bloque) throws SQLException {

        String sql = """
            SELECT COUNT(*)
            FROM clases
            WHERE estado IN ('PROGRAMADA', 'EN_CURSO', 'REPROGRAMADA')
              AND (
                    id_instructor = ?
                    OR (? IS NOT NULL AND id_vehiculo = ?)
                  )
              AND fecha_hora_inicio < ?
              AND fecha_hora_fin > ?
            """;

        LocalDateTime inicio = LocalDateTime.of(
                bloque.fecha,
                bloque.horaInicio
        );

        LocalDateTime fin = LocalDateTime.of(
                bloque.fecha,
                bloque.horaFin
        );

        try (PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, bloque.idInstructor);

            if (bloque.idVehiculo != null) {
                ps.setInt(2, bloque.idVehiculo);
                ps.setInt(3, bloque.idVehiculo);
            } else {
                ps.setNull(2, Types.INTEGER);
                ps.setNull(3, Types.INTEGER);
            }

            ps.setTimestamp(
                    4,
                    java.sql.Timestamp.valueOf(fin)
            );

            ps.setTimestamp(
                    5,
                    java.sql.Timestamp.valueOf(inicio)
            );

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next() && rs.getInt(1) > 0) {

                    throw new IllegalStateException(
                            "El instructor o vehículo de uno de los "
                            + "horarios ya tiene una clase programada "
                            + "en ese intervalo."
                    );
                }
            }
        }
    }

    // =====================================================
    // GENERAR PIN DE VALIDACIÓN
    // =====================================================

    private String generarPin() {

        int numero = RANDOM.nextInt(10000);

        return String.format("%04d", numero);
    }

    // =====================================================
    // DATOS INTERNOS DEL HORARIO
    // =====================================================

    private static class BloqueHorario {

        private Long idDisponibilidad;
        private Long idInstructor;
        private Integer idVehiculo;
        private LocalDate fecha;
        private LocalTime horaInicio;
        private LocalTime horaFin;
        private String modalidad;
    }
}
