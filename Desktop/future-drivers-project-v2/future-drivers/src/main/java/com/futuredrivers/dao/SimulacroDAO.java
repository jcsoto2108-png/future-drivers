package com.futuredrivers.dao;

import com.futuredrivers.config.DataSourceConfig;
import com.futuredrivers.model.SimulacroIntento;
import com.futuredrivers.model.SimulacroPregunta;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

@ApplicationScoped
public class SimulacroDAO {

    @Inject
    private DataSourceConfig dataSourceConfig;

    public List<SimulacroPregunta> obtenerPreguntasAleatorias(String categoria, int limite) throws Exception {
        List<SimulacroPregunta> lista = new ArrayList<>();
        String sql = "SELECT * FROM simulacro_preguntas WHERE categoria_licencia IN (?, 'GENERAL') ORDER BY RAND() LIMIT ?";
        try (Connection conn = dataSourceConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, categoria);
            ps.setInt(2, limite);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    SimulacroPregunta p = new SimulacroPregunta();
                    p.setIdPregunta(rs.getInt("id_pregunta"));
                    p.setCategoriaLicencia(rs.getString("categoria_licencia"));
                    p.setTema(rs.getString("tema"));
                    p.setEnunciado(rs.getString("enunciado"));
                    p.setImagenUrl(rs.getString("imagen_url"));
                    p.setOpcionA(rs.getString("opcion_a"));
                    p.setOpcionB(rs.getString("opcion_b"));
                    p.setOpcionC(rs.getString("opcion_c"));
                    p.setOpcionD(rs.getString("opcion_d"));
                    p.setRespuestaCorrecta(rs.getString("respuesta_correcta"));
                    lista.add(p);
                }
            }
        }
        return lista;
    }

    public void guardarIntento(SimulacroIntento intento) throws Exception {
        String sql = "INSERT INTO simulacro_intentos (id_alumno, categoria_evaluada, total_preguntas, respuestas_correctas, puntaje_obtenido, aprobado, duracion_segundos) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = dataSourceConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, intento.getIdAlumno());
            ps.setString(2, intento.getCategoriaEvaluada());
            ps.setInt(3, intento.getTotalPreguntas());
            ps.setInt(4, intento.getRespuestasCorrectas());
            ps.setBigDecimal(5, intento.getPuntajeObtenido());
            ps.setBoolean(6, intento.getAprobado());
            ps.setInt(7, intento.getDuracionSegundos());
            ps.executeUpdate();
        }
    }

    public List<SimulacroIntento> listarIntentosPorAlumno(Long idAlumno) throws Exception {
        List<SimulacroIntento> lista = new ArrayList<>();
        String sql = "SELECT * FROM simulacro_intentos WHERE id_alumno = ? ORDER BY fecha_intento DESC";
        try (Connection conn = dataSourceConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, idAlumno);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    SimulacroIntento i = new SimulacroIntento();
                    i.setIdIntento(rs.getLong("id_intento"));
                    i.setIdAlumno(rs.getLong("id_alumno"));
                    i.setCategoriaEvaluada(rs.getString("categoria_evaluada"));
                    i.setTotalPreguntas(rs.getInt("total_preguntas"));
                    i.setRespuestasCorrectas(rs.getInt("respuestas_correctas"));
                    i.setPuntajeObtenido(rs.getBigDecimal("puntaje_obtenido"));
                    i.setAprobado(rs.getBoolean("aprobado"));
                    i.setDuracionSegundos(rs.getInt("duracion_segundos"));
                    Timestamp ts = rs.getTimestamp("fecha_intento");
                    if (ts != null) i.setFechaIntento(ts.toLocalDateTime());
                    lista.add(i);
                }
            }
        }
        return lista;
    }
}
