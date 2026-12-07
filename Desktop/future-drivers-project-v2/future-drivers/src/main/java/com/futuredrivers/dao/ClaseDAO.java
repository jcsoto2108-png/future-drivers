package com.futuredrivers.dao;

import com.futuredrivers.config.DataSourceConfig;
import com.futuredrivers.dto.AgendaClaseDTO;
import com.futuredrivers.dto.EvaluacionClaseDTO;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@ApplicationScoped
public class ClaseDAO {

    @Inject
    private DataSourceConfig dataSource;

    // =====================================================
    // LISTAR CLASES DEL INSTRUCTOR
    // =====================================================

    public List<AgendaClaseDTO> listarPorInstructor(Long idInstructor) {

        List<AgendaClaseDTO> lista = new ArrayList<>();

        if (idInstructor == null) {
            return lista;
        }

        String sql = """
            SELECT
                c.id_clase,
                CONCAT(a.nombres, ' ', a.apellidos) AS alumno_nombre,
                a.dni AS dni_alumno,
                a.categoria_licencia,
                p.nombre AS nombre_paquete,
                v.id_vehiculo,
                v.placa AS placa_vehiculo,
                c.tipo_clase,
                c.fecha_hora_inicio,
                c.fecha_hora_fin,
                c.pin_validacion,
                c.estado,
                TIMESTAMPDIFF(
                    MINUTE,
                    c.fecha_hora_inicio,
                    c.fecha_hora_fin
                ) AS duracion_minutos,
                CASE
                    WHEN b.id_clase IS NOT NULL THEN
                        (
                            COALESCE(b.puntaje_estacionamiento, 0) +
                            COALESCE(b.puntaje_trafico, 0) +
                            COALESCE(b.puntaje_senales, 0)
                        ) / 3.0
                    ELSE NULL
                END AS calificacion
            FROM clases c
            INNER JOIN matriculas m
                ON m.id_matricula = c.id_matricula
            INNER JOIN usuarios a
                ON a.id_usuario = m.id_alumno
            LEFT JOIN paquetes_curso p
                ON p.id_paquete = m.id_paquete
            LEFT JOIN vehiculos v
                ON v.id_vehiculo = c.id_vehiculo
            LEFT JOIN bitacora_evaluacion b
                ON b.id_clase = c.id_clase
            WHERE c.id_instructor = ?
            ORDER BY c.fecha_hora_inicio DESC
            """;

        try (Connection cn = dataSource.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setLong(1, idInstructor);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    Timestamp inicio =
                            rs.getTimestamp("fecha_hora_inicio");

                    Timestamp fin =
                            rs.getTimestamp("fecha_hora_fin");

                    Integer idVehiculo =
                            obtenerInteger(rs, "id_vehiculo");

                    Integer duracion =
                            obtenerInteger(rs, "duracion_minutos");

                    BigDecimal nota =
                            rs.getBigDecimal("calificacion");

                    LocalDateTime fechaInicio =
                            inicio != null ? inicio.toLocalDateTime() : null;

                    LocalDateTime fechaFin =
                            fin != null ? fin.toLocalDateTime() : null;

                    lista.add(new AgendaClaseDTO(
                            rs.getLong("id_clase"),
                            rs.getString("alumno_nombre"),
                            rs.getString("dni_alumno"),
                            rs.getString("categoria_licencia"),
                            rs.getString("nombre_paquete"),
                            idVehiculo,
                            rs.getString("placa_vehiculo"),
                            rs.getString("tipo_clase"),
                            fechaInicio,
                            fechaFin,
                            rs.getString("pin_validacion"),
                            rs.getString("estado"),
                            duracion,
                            nota != null ? nota.doubleValue() : null
                    ));
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Error al listar las clases del instructor.", e
            );
        }

        return lista;
    }

    // =====================================================
    // INICIAR CLASE VALIDANDO PIN
    // =====================================================

    public boolean marcarAsistenciaConPin(
            Long idClase,
            Long idInstructor,
            String pin
    ) {

        if (idClase == null || idInstructor == null
                || pin == null || !pin.matches("\\d{4}")) {
            return false;
        }

        String sql = """
            UPDATE clases
            SET estado = 'EN_CURSO',
                hora_inicio_real = NOW()
            WHERE id_clase = ?
              AND id_instructor = ?
              AND pin_validacion = ?
              AND estado = 'PROGRAMADA'
            """;

        try (Connection cn = dataSource.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setLong(1, idClase);
            ps.setLong(2, idInstructor);
            ps.setString(3, pin);

            return ps.executeUpdate() == 1;

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Error al iniciar la clase.", e
            );
        }
    }

    // =====================================================
    // COMPLETAR CLASE
    // =====================================================

    public boolean marcarClaseCompletada(
            Long idClase,
            Long idInstructor
    ) {

        if (idClase == null || idInstructor == null) {
            return false;
        }

        String sql = """
            UPDATE clases
            SET estado = 'COMPLETADA',
                hora_fin_real = NOW()
            WHERE id_clase = ?
              AND id_instructor = ?
              AND estado = 'EN_CURSO'
            """;

        try (Connection cn = dataSource.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setLong(1, idClase);
            ps.setLong(2, idInstructor);

            return ps.executeUpdate() == 1;

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Error al completar la clase.", e
            );
        }
    }

    // =====================================================
    // CONSULTAR EVALUACIÓN EXISTENTE
    // =====================================================

    public EvaluacionClaseDTO obtenerBitacora(
            Long idClase,
            Long idInstructor
    ) {

        if (idClase == null || idInstructor == null) {
            return null;
        }

        String sql = """
            SELECT
                b.puntaje_estacionamiento,
                b.puntaje_trafico,
                b.puntaje_senales,
                b.observaciones
            FROM bitacora_evaluacion b
            INNER JOIN clases c
                ON c.id_clase = b.id_clase
            WHERE b.id_clase = ?
              AND c.id_instructor = ?
              AND c.estado = 'COMPLETADA'
            """;

        try (Connection cn = dataSource.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setLong(1, idClase);
            ps.setLong(2, idInstructor);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {

                    return new EvaluacionClaseDTO(
                            obtenerInteger(
                                    rs,
                                    "puntaje_estacionamiento"
                            ),
                            obtenerInteger(
                                    rs,
                                    "puntaje_trafico"
                            ),
                            obtenerInteger(
                                    rs,
                                    "puntaje_senales"
                            ),
                            rs.getString("observaciones")
                    );
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Error al consultar la evaluación de la clase.", e
            );
        }

        return null;
    }

    // =====================================================
    // GUARDAR O ACTUALIZAR EVALUACIÓN
    // =====================================================

    public boolean guardarBitacora(
            Long idClase,
            Long idInstructor,
            Integer estacionamiento,
            Integer trafico,
            Integer senales,
            String observaciones
    ) {

        if (idClase == null || idInstructor == null
                || !puntajeValido(estacionamiento)
                || !puntajeValido(trafico)
                || !puntajeValido(senales)) {
            return false;
        }

        String sql = """
            INSERT INTO bitacora_evaluacion (
                id_clase,
                puntaje_estacionamiento,
                puntaje_trafico,
                puntaje_senales,
                observaciones
            )
            SELECT
                c.id_clase,
                ?,
                ?,
                ?,
                ?
            FROM clases c
            WHERE c.id_clase = ?
              AND c.id_instructor = ?
              AND c.estado = 'COMPLETADA'
            ON DUPLICATE KEY UPDATE
                puntaje_estacionamiento =
                    VALUES(puntaje_estacionamiento),
                puntaje_trafico =
                    VALUES(puntaje_trafico),
                puntaje_senales =
                    VALUES(puntaje_senales),
                observaciones = VALUES(observaciones)
            """;

        try (Connection cn = dataSource.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setInt(1, estacionamiento);
            ps.setInt(2, trafico);
            ps.setInt(3, senales);
            ps.setString(4, observaciones);
            ps.setLong(5, idClase);
            ps.setLong(6, idInstructor);

            int filas = ps.executeUpdate();

            // MySQL puede devolver 0 cuando se actualiza
            // un registro sin cambios en sus valores.
            if (filas > 0) {
                return true;
            }

            // Comprobar que la evaluación existe y pertenece
            // a una clase completada del instructor.
            String verificarSql = """
                SELECT COUNT(*)
                FROM bitacora_evaluacion b
                INNER JOIN clases c
                    ON c.id_clase = b.id_clase
                WHERE b.id_clase = ?
                  AND c.id_instructor = ?
                  AND c.estado = 'COMPLETADA'
                """;

            try (PreparedStatement verificar =
                         cn.prepareStatement(verificarSql)) {

                verificar.setLong(1, idClase);
                verificar.setLong(2, idInstructor);

                try (ResultSet rs = verificar.executeQuery()) {

                    return rs.next() && rs.getInt(1) > 0;
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Error al guardar la evaluación de la clase.", e
            );
        }
    }

    // =====================================================
    // VALIDACIONES
    // =====================================================

    private boolean puntajeValido(Integer puntaje) {
        return puntaje != null
                && puntaje >= 0
                && puntaje <= 20;
    }

    private Integer obtenerInteger(
            ResultSet rs,
            String columna
    ) throws SQLException {

        Object valor = rs.getObject(columna);

        return valor != null
                ? ((Number) valor).intValue()
                : null;
    }
}
