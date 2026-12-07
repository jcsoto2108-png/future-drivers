package com.futuredrivers.service;

import com.futuredrivers.dao.SimulacroDAO;
import com.futuredrivers.model.SimulacroIntento;
import com.futuredrivers.model.SimulacroPregunta;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@ApplicationScoped
public class SimulacroService {

    @Inject
    private SimulacroDAO simulacroDAO;

    public List<SimulacroPregunta> cargarExamen(String categoria, int cantidad) {
        try {
            List<SimulacroPregunta> preguntas = simulacroDAO.obtenerPreguntasAleatorias(categoria, cantidad);
            if (!preguntas.isEmpty()) return preguntas;
        } catch (Exception ignored) {
        }
        return preguntasBaseDemo(categoria);
    }

    public SimulacroIntento evaluarYGuardar(Long idAlumno, String categoria, List<SimulacroPregunta> preguntas,
                                            Map<Integer, String> respuestasAlumno, int duracionSegundos) throws Exception {
        int total = preguntas.size();
        int correctas = 0;
        for (SimulacroPregunta p : preguntas) {
            String marcada = respuestasAlumno.get(p.getIdPregunta());
            if (marcada != null && marcada.equalsIgnoreCase(p.getRespuestaCorrecta())) correctas++;
        }
        BigDecimal porcentaje = total > 0
                ? BigDecimal.valueOf(correctas).multiply(BigDecimal.valueOf(100)).divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
        boolean aprobado = porcentaje.compareTo(BigDecimal.valueOf(87.5)) >= 0;

        SimulacroIntento intento = new SimulacroIntento();
        intento.setIdAlumno(idAlumno != null ? idAlumno : 1L);
        intento.setCategoriaEvaluada(categoria);
        intento.setTotalPreguntas(total);
        intento.setRespuestasCorrectas(correctas);
        intento.setPuntajeObtenido(porcentaje);
        intento.setAprobado(aprobado);
        intento.setDuracionSegundos(Math.max(duracionSegundos, 1));
        try {
            simulacroDAO.guardarIntento(intento);
        } catch (Exception ignored) {
        }
        return intento;
    }

    public List<SimulacroIntento> obtenerHistorial(Long idAlumno) {
        try {
            return simulacroDAO.listarIntentosPorAlumno(idAlumno != null ? idAlumno : 1L);
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    private List<SimulacroPregunta> preguntasBaseDemo(String categoria) {
        List<SimulacroPregunta> demo = new ArrayList<>();
        SimulacroPregunta p1 = new SimulacroPregunta();
        p1.setIdPregunta(101);
        p1.setCategoriaLicencia(categoria);
        p1.setTema("Reglamento Nacional de Tránsito");
        p1.setEnunciado("Al aproximarse a una intersección sin semáforo ni policía de tránsito, ¿qué vehículo tiene preferencia de paso?");
        p1.setOpcionA("El vehículo que circula por la vía de menor jerarquía");
        p1.setOpcionB("El vehículo que se aproxima por la derecha del otro");
        p1.setOpcionC("El vehículo que circula a mayor velocidad");
        p1.setOpcionD("Ninguno, ambos deben acelerar");
        p1.setRespuestaCorrecta("B");
        demo.add(p1);

        SimulacroPregunta p2 = new SimulacroPregunta();
        p2.setIdPregunta(102);
        p2.setCategoriaLicencia(categoria);
        p2.setTema("Señales y Seguridad Vial");
        p2.setEnunciado("¿Qué indica una línea continua pintada en el centro de la calzada?");
        p2.setOpcionA("Que está permitido adelantar con precaución");
        p2.setOpcionB("Que es una zona exclusiva de estacionamiento");
        p2.setOpcionC("Que está prohibido cruzarla o adelantar a otro vehículo");
        p2.setOpcionD("Que se aproxima un reducto de velocidad");
        p2.setRespuestaCorrecta("C");
        demo.add(p2);

        SimulacroPregunta p3 = new SimulacroPregunta();
        p3.setIdPregunta(103);
        p3.setCategoriaLicencia(categoria);
        p3.setTema("Conducción Preventiva");
        p3.setEnunciado("En pavimento mojado o con lluvia, ¿qué medida preventiva corresponde aplicar?");
        p3.setOpcionA("Aumentar la velocidad para salir rápido de la zona");
        p3.setOpcionB("Aumentar la distancia de seguridad y frenar con suavidad");
        p3.setOpcionC("Apagar las luces bajas para evitar reflejos");
        p3.setOpcionD("Mantener el embrague presionado en curvas");
        p3.setRespuestaCorrecta("B");
        demo.add(p3);
        return demo;
    }
}
