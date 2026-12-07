
package com.futuredrivers.dao;

import com.futuredrivers.config.DataSourceConfig;
import com.futuredrivers.model.DisponibilidadInstructor;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.sql.Timestamp;
import java.sql.Types;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@ApplicationScoped
public class DisponibilidadDAO {

    @Inject
    private DataSourceConfig dataSourceConfig;

    // =====================================================
    // CLASE DE VISTA PARA JAKARTA FACES
    // =====================================================

    public static class BloqueHorarioVista {

        private Long idDisponibilidad;
        private LocalDate fecha;
        private LocalTime horaInicio;
        private LocalTime horaFin;
        private String modalidad;
        private String estado;
        private String placaVehiculo;

        public BloqueHorarioVista(
                Long idDisponibilidad,
                LocalDate fecha,
                LocalTime horaInicio,
                LocalTime horaFin,
                String modalidad,
                String estado,
                String placaVehiculo) {

            this.idDisponibilidad = idDisponibilidad;
            this.fecha = fecha;
            this.horaInicio = horaInicio;
            this.horaFin = horaFin;
            this.modalidad = modalidad;
            this.estado = estado;
            this.placaVehiculo = placaVehiculo;
        }

        public Long getIdDisponibilidad() {
            return idDisponibilidad;
        }

        public LocalDate getFecha() {
            return fecha;
        }

        public LocalTime getHoraInicio() {
            return horaInicio;
        }

        public LocalTime getHoraFin() {
            return horaFin;
        }

        public String getModalidad() {
            return modalidad;
        }

        public String getEstado() {
            return estado;
        }

        public String getPlacaVehiculo() {
            return placaVehiculo;
        }
    }

    // =====================================================
    // VERIFICAR CRUCE DE VEHICULO
    // =====================================================

    public boolean existeCruceVehiculo(
            Integer idVehiculo,
            LocalDate fecha,
            LocalTime inicio,
            LocalTime fin
    ) throws Exception {

        if (idVehiculo == null || fecha == null
                || inicio == null || fin == null) {
            return false;
        }

        String sql = """
            SELECT COUNT(*)
            FROM disponibilidad_instructor
            WHERE id_vehiculo = ?
              AND fecha = ?
              AND estado IN (
                  'DISPONIBLE',
                  'RESERVADO',
                  'BLOQUEADO',
                  'PENDIENTE'
              )
              AND hora_inicio < ?
              AND hora_fin > ?
            """;

        try (Connection conn = dataSourceConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idVehiculo);
            ps.setDate(2, Date.valueOf(fecha));
            ps.setTime(3, Time.valueOf(fin));
            ps.setTime(4, Time.valueOf(inicio));

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    // =====================================================
    // VERIFICAR CRUCE DE INSTRUCTOR
    // =====================================================

    public boolean existeCruceInstructor(
            Long idInstructor,
            LocalDate fecha,
            LocalTime inicio,
            LocalTime fin
    ) throws Exception {

        if (idInstructor == null || fecha == null
                || inicio == null || fin == null) {
            return false;
        }

        String sql = """
            SELECT COUNT(*)
            FROM disponibilidad_instructor
            WHERE id_instructor = ?
              AND fecha = ?
              AND estado IN (
                  'DISPONIBLE',
                  'RESERVADO',
                  'BLOQUEADO',
                  'PENDIENTE'
              )
              AND hora_inicio < ?
              AND hora_fin > ?
            """;

        try (Connection conn = dataSourceConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, idInstructor);
            ps.setDate(2, Date.valueOf(fecha));
            ps.setTime(3, Time.valueOf(fin));
            ps.setTime(4, Time.valueOf(inicio));

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    // =====================================================
    // REGISTRAR DISPONIBILIDAD AUTOMATICAMENTE
    // =====================================================

    public void guardar(DisponibilidadInstructor bloque)
            throws Exception {

        if (bloque == null
                || bloque.getIdInstructor() == null
                || bloque.getFecha() == null
                || bloque.getHoraInicio() == null
                || bloque.getHoraFin() == null
                || !bloque.getHoraInicio().isBefore(
                        bloque.getHoraFin())) {

            throw new IllegalArgumentException(
                    "Los datos de disponibilidad no son válidos."
            );
        }

        String modalidad = bloque.getModalidad() == null
                ? ""
                : bloque.getModalidad().trim().toUpperCase(Locale.ROOT);

        if (!"PRACTICA".equals(modalidad)
                && !"TEORICA".equals(modalidad)) {

            throw new IllegalArgumentException(
                    "La modalidad debe ser PRACTICA o TEORICA."
            );
        }

        Long idInstructor = bloque.getIdInstructor();
        Integer idVehiculo = bloque.getIdVehiculo();
        LocalDate fecha = bloque.getFecha();
        LocalTime inicio = bloque.getHoraInicio();
        LocalTime fin = bloque.getHoraFin();

        if (idVehiculo != null && idVehiculo <= 0) {
            idVehiculo = null;
        }

        LocalDateTime fechaHoraInicio = fecha.atTime(inicio);

        if (fechaHoraInicio.isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException(
                    "No puedes registrar una disponibilidad pasada."
            );
        }

        // Comprobar cruces del instructor.
        if (existeCruceInstructor(
                idInstructor, fecha, inicio, fin)) {

            throw new IllegalArgumentException(
                    "Ya tienes una disponibilidad registrada "
                    + "en ese intervalo."
            );
        }

        // Comprobar cruces del vehículo, si corresponde.
        if (idVehiculo != null
                && existeCruceVehiculo(
                        idVehiculo, fecha, inicio, fin)) {

            throw new IllegalArgumentException(
                    "El vehículo ya está ocupado en ese horario."
            );
        }

        // Comprobar clases programadas.
        if (existeCruceConClases(
                idInstructor,
                idVehiculo,
                fecha,
                inicio,
                fin)) {

            throw new IllegalArgumentException(
                    "Existe una clase programada que se cruza "
                    + "con ese horario."
            );
        }

        String sql = """
            INSERT INTO disponibilidad_instructor (
                id_instructor,
                id_vehiculo,
                fecha,
                hora_inicio,
                hora_fin,
                modalidad,
                estado
            )
            VALUES (?, ?, ?, ?, ?, ?, 'DISPONIBLE')
            """;

        try (Connection conn = dataSourceConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, idInstructor);

            if (idVehiculo != null) {
                ps.setInt(2, idVehiculo);
            } else {
                ps.setNull(2, Types.INTEGER);
            }

            ps.setDate(3, Date.valueOf(fecha));
            ps.setTime(4, Time.valueOf(inicio));
            ps.setTime(5, Time.valueOf(fin));
            ps.setString(6, modalidad);

            ps.executeUpdate();
        }
    }

    // =====================================================
    // LISTAR DISPONIBILIDADES DEL INSTRUCTOR
    // =====================================================

    public List<BloqueHorarioVista> listarPorInstructor(
            Long idInstructor
    ) throws Exception {

        List<BloqueHorarioVista> lista = new ArrayList<>();

        if (idInstructor == null) {
            return lista;
        }

        String sql = """
            SELECT
                d.id_disponibilidad,
                d.fecha,
                d.hora_inicio,
                d.hora_fin,
                d.modalidad,
                d.estado,
                v.placa
            FROM disponibilidad_instructor d
            LEFT JOIN vehiculos v
                ON d.id_vehiculo = v.id_vehiculo
            WHERE d.id_instructor = ?
            ORDER BY d.fecha ASC, d.hora_inicio ASC
            """;

        try (Connection conn = dataSourceConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, idInstructor);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    lista.add(new BloqueHorarioVista(
                            rs.getLong("id_disponibilidad"),
                            rs.getDate("fecha").toLocalDate(),
                            rs.getTime("hora_inicio").toLocalTime(),
                            rs.getTime("hora_fin").toLocalTime(),
                            rs.getString("modalidad"),
                            rs.getString("estado"),
                            rs.getString("placa")
                    ));
                }
            }
        }

        return lista;
    }

    // =====================================================
    // LISTAR PROPUESTAS PENDIENTES (COMPATIBILIDAD ANTIGUA)
    // =====================================================

    public List<DisponibilidadInstructor> listarPendientes()
            throws Exception {

        List<DisponibilidadInstructor> lista = new ArrayList<>();

        String sql = """
            SELECT
                id_disponibilidad,
                id_instructor,
                id_vehiculo,
                fecha,
                hora_inicio,
                hora_fin,
                modalidad,
                estado
            FROM disponibilidad_instructor
            WHERE estado = 'PENDIENTE'
            ORDER BY fecha ASC, hora_inicio ASC
            """;

        try (Connection conn = dataSourceConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {

                DisponibilidadInstructor bloque =
                        new DisponibilidadInstructor();

                bloque.setIdDisponibilidad(
                        rs.getLong("id_disponibilidad"));

                bloque.setIdInstructor(
                        rs.getLong("id_instructor"));

                bloque.setIdVehiculo(
                        obtenerInteger(rs, "id_vehiculo"));

                bloque.setFecha(
                        rs.getDate("fecha").toLocalDate());

                bloque.setHoraInicio(
                        rs.getTime("hora_inicio").toLocalTime());

                bloque.setHoraFin(
                        rs.getTime("hora_fin").toLocalTime());

                bloque.setModalidad(
                        rs.getString("modalidad"));

                bloque.setEstado(
                        rs.getString("estado"));

                lista.add(bloque);
            }
        }

        return lista;
    }

    // =====================================================
    // APROBAR PROPUESTA ANTIGUA
    // =====================================================

    public boolean aprobar(Long idDisponibilidad)
            throws Exception {

        return cambiarEstado(idDisponibilidad, "DISPONIBLE");
    }

    // =====================================================
    // RECHAZAR PROPUESTA ANTIGUA
    // =====================================================

    public boolean rechazar(Long idDisponibilidad)
            throws Exception {

        return cambiarEstado(idDisponibilidad, "RECHAZADO");
    }

    // =====================================================
    // CAMBIAR ESTADO DE UNA PROPUESTA ANTIGUA
    // =====================================================

    private boolean cambiarEstado(
            Long idDisponibilidad,
            String nuevoEstado
    ) throws Exception {

        if (idDisponibilidad == null
                || !("DISPONIBLE".equals(nuevoEstado)
                     || "RECHAZADO".equals(nuevoEstado))) {

            return false;
        }

        String consultarSql = """
            SELECT
                id_instructor,
                id_vehiculo,
                fecha,
                hora_inicio,
                hora_fin,
                estado
            FROM disponibilidad_instructor
            WHERE id_disponibilidad = ?
            FOR UPDATE
            """;

        try (Connection conn = dataSourceConfig.getConnection()) {

            conn.setAutoCommit(false);

            try {

                Long idInstructor;
                Integer idVehiculo;
                LocalDate fecha;
                LocalTime inicio;
                LocalTime fin;

                try (PreparedStatement ps =
                             conn.prepareStatement(consultarSql)) {

                    ps.setLong(1, idDisponibilidad);

                    try (ResultSet rs = ps.executeQuery()) {

                        if (!rs.next()
                                || !"PENDIENTE".equals(
                                        rs.getString("estado"))) {

                            conn.rollback();
                            return false;
                        }

                        idInstructor = rs.getLong("id_instructor");
                        idVehiculo = obtenerInteger(rs, "id_vehiculo");
                        fecha = rs.getDate("fecha").toLocalDate();
                        inicio = rs.getTime("hora_inicio").toLocalTime();
                        fin = rs.getTime("hora_fin").toLocalTime();
                    }
                }

                if ("DISPONIBLE".equals(nuevoEstado)) {

                    if (existeCruceInstructor(
                            idInstructor, fecha, inicio, fin)) {

                        conn.rollback();
                        return false;
                    }

                    if (idVehiculo != null
                            && existeCruceVehiculo(
                                    idVehiculo, fecha, inicio, fin)) {

                        conn.rollback();
                        return false;
                    }

                    if (existeCruceConClases(
                            idInstructor,
                            idVehiculo,
                            fecha,
                            inicio,
                            fin)) {

                        conn.rollback();
                        return false;
                    }
                }

                String actualizarSql = """
                    UPDATE disponibilidad_instructor
                    SET estado = ?
                    WHERE id_disponibilidad = ?
                      AND estado = 'PENDIENTE'
                    """;

                try (PreparedStatement ps =
                             conn.prepareStatement(actualizarSql)) {

                    ps.setString(1, nuevoEstado);
                    ps.setLong(2, idDisponibilidad);

                    if (ps.executeUpdate() == 1) {
                        conn.commit();
                        return true;
                    }
                }

                conn.rollback();
                return false;

            } catch (Exception e) {
                conn.rollback();
                throw e;
            }
        }
    }

    // =====================================================
    // VERIFICAR CRUCES CON CLASES PROGRAMADAS
    // =====================================================

    private boolean existeCruceConClases(
            Long idInstructor,
            Integer idVehiculo,
            LocalDate fecha,
            LocalTime inicio,
            LocalTime fin
    ) throws Exception {

        Timestamp fechaInicio = Timestamp.valueOf(
                fecha.atTime(inicio));

        Timestamp fechaFin = Timestamp.valueOf(
                fecha.atTime(fin));

        String sqlInstructor = """
            SELECT COUNT(*)
            FROM clases
            WHERE id_instructor = ?
              AND fecha_hora_inicio < ?
              AND fecha_hora_fin > ?
              AND estado IN (
                  'PROGRAMADA',
                  'EN_CURSO',
                  'REPROGRAMADA'
              )
            """;

        try (Connection conn = dataSourceConfig.getConnection();
             PreparedStatement ps =
                     conn.prepareStatement(sqlInstructor)) {

            ps.setLong(1, idInstructor);
            ps.setTimestamp(2, fechaFin);
            ps.setTimestamp(3, fechaInicio);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next() && rs.getInt(1) > 0) {
                    return true;
                }
            }
        }

        if (idVehiculo == null) {
            return false;
        }

        String sqlVehiculo = """
            SELECT COUNT(*)
            FROM clases
            WHERE id_vehiculo = ?
              AND fecha_hora_inicio < ?
              AND fecha_hora_fin > ?
              AND estado IN (
                  'PROGRAMADA',
                  'EN_CURSO',
                  'REPROGRAMADA'
              )
            """;

        try (Connection conn = dataSourceConfig.getConnection();
             PreparedStatement ps =
                     conn.prepareStatement(sqlVehiculo)) {

            ps.setInt(1, idVehiculo);
            ps.setTimestamp(2, fechaFin);
            ps.setTimestamp(3, fechaInicio);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    // =====================================================
    // ELIMINAR DISPONIBILIDAD DEL INSTRUCTOR
    // =====================================================

    public boolean eliminarSiDisponible(
            Long idDisponibilidad,
            Long idInstructor
    ) throws Exception {

        if (idDisponibilidad == null || idInstructor == null) {
            return false;
        }

        String sql = """
            DELETE FROM disponibilidad_instructor
            WHERE id_disponibilidad = ?
              AND id_instructor = ?
              AND estado = 'DISPONIBLE'
            """;

        try (Connection conn = dataSourceConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, idDisponibilidad);
            ps.setLong(2, idInstructor);

            return ps.executeUpdate() == 1;
        }
    }

    // =====================================================
    // OBTENER INTEGER PERMITIENDO NULL
    // =====================================================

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
