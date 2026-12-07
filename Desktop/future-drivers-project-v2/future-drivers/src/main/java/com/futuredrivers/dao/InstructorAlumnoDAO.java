
package com.futuredrivers.dao;

import com.futuredrivers.config.DataSourceConfig;
import com.futuredrivers.model.AlumnoInstructor;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import java.util.ArrayList;
import java.util.List;

@ApplicationScoped
public class InstructorAlumnoDAO {

    @Inject
    private DataSourceConfig dataSourceConfig;

    private static final String SQL_LISTAR = """
        SELECT
            u.id_usuario AS id_alumno,
            u.dni,
            u.nombres,
            u.apellidos,
            u.telefono,
            u.email,
            p.categoria_licencia,
            p.nombre AS nombre_paquete,
            m.estado_matricula,

            COUNT(DISTINCT c.id_clase) AS total_clases,

            COUNT(DISTINCT CASE
                WHEN c.estado = 'COMPLETADA'
                THEN c.id_clase
            END) AS clases_completadas

        FROM clases c

        INNER JOIN matriculas m
            ON m.id_matricula = c.id_matricula

        INNER JOIN usuarios u
            ON u.id_usuario = m.id_alumno

        INNER JOIN paquetes_curso p
            ON p.id_paquete = m.id_paquete

        WHERE c.id_instructor = ?
          AND u.activo = 1

          AND (
                ? IS NULL
                OR u.dni LIKE ?
                OR u.nombres LIKE ?
                OR u.apellidos LIKE ?
                OR CONCAT(u.nombres, ' ', u.apellidos) LIKE ?
          )

        GROUP BY
            m.id_matricula,
            u.id_usuario,
            u.dni,
            u.nombres,
            u.apellidos,
            u.telefono,
            u.email,
            p.categoria_licencia,
            p.nombre,
            m.estado_matricula

        ORDER BY
            u.apellidos ASC,
            u.nombres ASC
        """;

    public List<AlumnoInstructor> listarAlumnos(
            Long idInstructor,
            String filtro) {

        List<AlumnoInstructor> lista = new ArrayList<>();

        if (idInstructor == null) {
            return lista;
        }

        String filtroNormalizado = filtro == null
                ? ""
                : filtro.trim();

        String patron = "%" + filtroNormalizado + "%";

        try (Connection connection = dataSourceConfig.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(SQL_LISTAR)) {

            statement.setLong(1, idInstructor);

            if (filtroNormalizado.isEmpty()) {
                statement.setNull(2, java.sql.Types.VARCHAR);
            } else {
                statement.setString(2, filtroNormalizado);
            }

            statement.setString(3, patron);
            statement.setString(4, patron);
            statement.setString(5, patron);
            statement.setString(6, patron);

            try (ResultSet rs = statement.executeQuery()) {

                while (rs.next()) {

                    AlumnoInstructor alumno =
                            new AlumnoInstructor();

                    alumno.setIdAlumno(
                            rs.getLong("id_alumno"));

                    alumno.setDni(
                            rs.getString("dni"));

                    alumno.setNombres(
                            rs.getString("nombres"));

                    alumno.setApellidos(
                            rs.getString("apellidos"));

                    alumno.setTelefono(
                            rs.getString("telefono"));

                    alumno.setEmail(
                            rs.getString("email"));

                    alumno.setCategoriaLicencia(
                            rs.getString("categoria_licencia"));

                    alumno.setNombrePaquete(
                            rs.getString("nombre_paquete"));

                    alumno.setEstadoMatricula(
                            rs.getString("estado_matricula"));

                    alumno.setTotalClases(
                            rs.getInt("total_clases"));

                    alumno.setClasesCompletadas(
                            rs.getInt("clases_completadas"));

                    lista.add(alumno);
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return lista;
    }
}
