
package com.futuredrivers.dao;

import com.futuredrivers.config.DataSourceConfig;
import com.futuredrivers.model.HorarioInstructor;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;

import java.util.ArrayList;
import java.util.List;

@ApplicationScoped
public class InstructorHorarioDAO {

    @Inject
    private DataSourceConfig dataSourceConfig;

    private static final String SQL_LISTAR = """
        SELECT
            c.id_clase,
            c.tipo_clase,
            c.fecha_hora_inicio,
            c.fecha_hora_fin,
            c.estado,

            CONCAT(u.nombres, ' ', u.apellidos) AS nombre_alumno,

            COALESCE(
                NULLIF(u.categoria_licencia, ''),
                p.categoria_licencia
            ) AS categoria_licencia,

            COALESCE(p.nombre, 'Sin paquete') AS nombre_paquete,

            v.placa AS placa_vehiculo

        FROM clases c

        INNER JOIN matriculas m
            ON c.id_matricula = m.id_matricula

        INNER JOIN usuarios u
            ON m.id_alumno = u.id_usuario

        LEFT JOIN paquetes_curso p
            ON m.id_paquete = p.id_paquete

        LEFT JOIN vehiculos v
            ON c.id_vehiculo = v.id_vehiculo

        WHERE c.id_instructor = ?

        ORDER BY c.fecha_hora_inicio ASC
        """;

    public List<HorarioInstructor> listarPorInstructor(
            Long idInstructor) throws SQLException {

        List<HorarioInstructor> lista = new ArrayList<>();

        if (idInstructor == null || idInstructor <= 0) {
            return lista;
        }

        try (Connection conexion = dataSourceConfig.getConnection();
             PreparedStatement ps = conexion.prepareStatement(SQL_LISTAR)) {

            ps.setLong(1, idInstructor);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    HorarioInstructor horario =
                            new HorarioInstructor();

                    horario.setIdClase(rs.getLong("id_clase"));

                    horario.setNombreAlumno(
                            rs.getString("nombre_alumno")
                    );

                    horario.setCategoriaLicencia(
                            rs.getString("categoria_licencia")
                    );

                    horario.setNombrePaquete(
                            rs.getString("nombre_paquete")
                    );

                    horario.setModalidad(
                            rs.getString("tipo_clase")
                    );

                    Timestamp inicio =
                            rs.getTimestamp("fecha_hora_inicio");

                    if (inicio != null) {
                        horario.setFechaHoraInicio(
                                inicio.toLocalDateTime()
                        );
                    }

                    Timestamp fin =
                            rs.getTimestamp("fecha_hora_fin");

                    if (fin != null) {
                        horario.setFechaHoraFin(
                                fin.toLocalDateTime()
                        );
                    }

                    horario.setEstado(
                            rs.getString("estado")
                    );

                    horario.setPlacaVehiculo(
                            rs.getString("placa_vehiculo")
                    );

                    lista.add(horario);
                }
            }
        }

        return lista;
    }
}
