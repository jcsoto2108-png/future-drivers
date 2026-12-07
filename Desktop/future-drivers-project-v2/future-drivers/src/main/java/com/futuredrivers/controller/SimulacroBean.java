package com.futuredrivers.controller;

import com.futuredrivers.model.SimulacroIntento;
import com.futuredrivers.model.SimulacroPregunta;
import com.futuredrivers.service.SimulacroService;
import jakarta.annotation.PostConstruct;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Named
@ViewScoped
public class SimulacroBean implements Serializable {

    @Inject
    private SimulacroService simulacroService;

    @Inject
    private SesionBean sesionBean;

    private String categoriaSeleccionada = "A-I";
    private int cantidadPreguntas = 10;
    private long inicioMillis;
    private List<SimulacroPregunta> preguntas = new ArrayList<>();
    private Map<Integer, String> respuestas = new HashMap<>();
    private SimulacroIntento ultimoResultado;
    private List<SimulacroIntento> historial = new ArrayList<>();

    @PostConstruct
    public void init() {
        cargarHistorial();
        iniciarSimulacro();
    }

    public void iniciarSimulacro() {
        respuestas.clear();
        ultimoResultado = null;
        preguntas = simulacroService.cargarExamen(categoriaSeleccionada, cantidadPreguntas);
        inicioMillis = System.currentTimeMillis();
    }

    public void enviarExamen() {
        int segundos = (int) ((System.currentTimeMillis() - inicioMillis) / 1000L);
        Long idAlumno = sesionBean.getIdUsuario() != null ? sesionBean.getIdUsuario() : 1L;
        try {
            ultimoResultado = simulacroService.evaluarYGuardar(idAlumno, categoriaSeleccionada, preguntas, respuestas, segundos);
            cargarHistorial();
            FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_INFO, "Simulacro calificado",
                    "Obtuviste " + ultimoResultado.getPuntajeObtenido() + "% ("
                    + ultimoResultado.getRespuestasCorrectas() + "/" + ultimoResultado.getTotalPreguntas() + ")"));
        } catch (Exception e) {
            FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error al calificar", e.getMessage()));
        }
    }

    public void cargarHistorial() {
        Long idAlumno = sesionBean.getIdUsuario() != null ? sesionBean.getIdUsuario() : 1L;
        historial = simulacroService.obtenerHistorial(idAlumno);
    }

    public String getCategoriaSeleccionada() { return categoriaSeleccionada; }
    public void setCategoriaSeleccionada(String categoriaSeleccionada) { this.categoriaSeleccionada = categoriaSeleccionada; }
    public int getCantidadPreguntas() { return cantidadPreguntas; }
    public void setCantidadPreguntas(int cantidadPreguntas) { this.cantidadPreguntas = cantidadPreguntas; }
    public List<SimulacroPregunta> getPreguntas() { return preguntas; }
    public Map<Integer, String> getRespuestas() { return respuestas; }
    public SimulacroIntento getUltimoResultado() { return ultimoResultado; }
    public List<SimulacroIntento> getHistorial() { return historial; }
}
