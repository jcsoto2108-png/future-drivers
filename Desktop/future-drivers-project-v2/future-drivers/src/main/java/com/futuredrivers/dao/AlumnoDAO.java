
package com.futuredrivers.dao;

import com.futuredrivers.config.DataSourceConfig;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

@ApplicationScoped
public class AlumnoDAO {

    @Inject
    private DataSourceConfig dataSourceConfig;

    public Resumen obtenerResumen(Long idAlumno) throws SQLException {

        String sql = """
            SELECT
                (
                    SELECT COUNT(*)
                    FROM matriculas m
                    WHERE m.id_alumno = ?
                      AND m.estado_matricula <> 'CANCELADA'
                ) AS cursos,

                (
                    SELECT COUNT(*)
                    FROM clases c
                    INNER JOIN matriculas m
                        ON m.id_matricula = c.id_matricula
                    WHERE m.id_alumno = ?
                      AND c.estado = 'COMPLETADA'
                ) AS clases_completadas,

                (
                    SELECT COUNT(*)
                    FROM clases c
                    INNER JOIN matriculas m
                        ON m.id_matricula = c.id_matricula
                    WHERE m.id_alumno = ?
                      AND c.estado IN ('PROGRAMADA', 'REPROGRAMADA')
                      AND c.fecha_hora_inicio >= NOW()
                ) AS proximas_clases,

                (
                    SELECT COUNT(*)
                    FROM matriculas m
                    WHERE m.id_alumno = ?
                      AND m.estado_matricula <> 'CANCELADA'
                      AND m.monto_final > COALESCE(
                          (
                              SELECT SUM(p.monto)
                              FROM pagos p
                              WHERE p.id_matricula = m.id_matricula
                          ), 0
                      )
                ) AS pagos_pendientes,

                (
                    SELECT COUNT(*)
                    FROM clases c
                    INNER JOIN matriculas m
                        ON m.id_matricula = c.id_matricula
                    WHERE m.id_alumno = ?
                      AND c.estado <> 'CANCELADA'
                ) AS total_clases
            """;

        try (Connection cn = dataSourceConfig.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {

            for (int i = 1; i <= 5; i++) {
                ps.setLong(i, idAlumno);
            }

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    int cursos = rs.getInt("cursos");
                    int completadas = rs.getInt("clases_completadas");
                    int proximas = rs.getInt("proximas_clases");
                    int pendientes = rs.getInt("pagos_pendientes");
                    int totalClases = rs.getInt("total_clases");

                    int progreso = totalClases > 0
                            ? (int) Math.round(
                                completadas * 100.0 / totalClases
                            )
                            : 0;

                    return new Resumen(
                            cursos,
                            progreso,
                            proximas,
                            pendientes
                    );
                }
            }
        }

        return new Resumen(0, 0, 0, 0);
    }

    public static class Resumen {

        private final int cursos;
        private final int progreso;
        private final int proximasClases;
        private final int pagosPendientes;

        public Resumen(
                int cursos,
                int progreso,
                int proximasClases,
                int pagosPendientes) {

            this.cursos = cursos;
            this.progreso = progreso;
            this.proximasClases = proximasClases;
            this.pagosPendientes = pagosPendientes;
        }

        public int getCursos() {
            return cursos;
        }

        public int getProgreso() {
            return progreso;
        }

        public int getProximasClases() {
            return proximasClases;
        }

        public int getPagosPendientes() {
            return pagosPendientes;
        }
    }
}
