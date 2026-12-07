
package com.futuredrivers.controller;

import com.futuredrivers.dao.AlumnoHorarioDAO;
import com.futuredrivers.model.HorarioInstructor;

import jakarta.annotation.PostConstruct;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import java.io.Serializable;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Named
@ViewScoped
public class AlumnoHorarioBean implements Serializable {

    private static final long serialVersionUID = 1L;

    @Inject
    private AlumnoHorarioDAO alumnoHorarioDAO;

    @Inject
    private SesionBean sesionBean;

    private List<HorarioInstructor> todosLosHorarios =
            new ArrayList<>();

    private List<HorarioInstructor> horarios =
            new ArrayList<>();

    private String filtroModalidad = "TODAS";
    private String filtroEstado = "TODOS";

    // =========================================
    // INICIALIZAR
    // =========================================

    @PostConstruct
    public void inicializar() {
        cargarHorarios();
    }

    // =========================================
    // CARGAR HORARIOS DEL ALUMNO
    // =========================================

    public void cargarHorarios() {

        try {

            if (sesionBean == null
                    || !sesionBean.isAutenticado()
                    || !sesionBean.isEsAlumno()) {

                todosLosHorarios = new ArrayList<>();
                horarios = new ArrayList<>();

                mostrarMensaje(
                        FacesMessage.SEVERITY_ERROR,
                        "Acceso no autorizado",
                        "Debes iniciar sesión como alumno."
                );

                return;
            }

            Long idAlumno = sesionBean.getIdUsuario();

            if (idAlumno == null || idAlumno <= 0) {

                todosLosHorarios = new ArrayList<>();
                horarios = new ArrayList<>();

                mostrarMensaje(
                        FacesMessage.SEVERITY_ERROR,
                        "Sesión inválida",
                        "No se pudo identificar al alumno."
                );

                return;
            }

            todosLosHorarios =
                    alumnoHorarioDAO.listarPorAlumno(idAlumno);

            if (todosLosHorarios == null) {
                todosLosHorarios = new ArrayList<>();
            }

            filtrar();

        } catch (SQLException e) {

            e.printStackTrace();

            todosLosHorarios = new ArrayList<>();
            horarios = new ArrayList<>();

            mostrarMensaje(
                    FacesMessage.SEVERITY_ERROR,
                    "Error de base de datos",
                    "No se pudieron cargar tus horarios."
            );

        } catch (Exception e) {

            e.printStackTrace();

            todosLosHorarios = new ArrayList<>();
            horarios = new ArrayList<>();

            mostrarMensaje(
                    FacesMessage.SEVERITY_ERROR,
                    "Error",
                    "Ocurrió un problema al cargar tus horarios."
            );
        }
    }

    // =========================================
    // FILTRAR HORARIOS
    // =========================================

    public void filtrar() {

        horarios = new ArrayList<>();

        String modalidad = filtroModalidad == null
                ? "TODAS"
                : filtroModalidad.trim().toUpperCase(Locale.ROOT);

        String estado = filtroEstado == null
                ? "TODOS"
                : filtroEstado.trim().toUpperCase(Locale.ROOT);

        for (HorarioInstructor horario : todosLosHorarios) {

            if (horario == null) {
                continue;
            }

            String modalidadHorario =
                    horario.getModalidad() == null
                    ? ""
                    : horario.getModalidad().trim();

            String estadoHorario =
                    horario.getEstado() == null
                    ? ""
                    : horario.getEstado().trim();

            boolean coincideModalidad =
                    "TODAS".equals(modalidad)
                    || modalidad.equalsIgnoreCase(modalidadHorario);

            boolean coincideEstado =
                    "TODOS".equals(estado)
                    || estado.equalsIgnoreCase(estadoHorario);

            if (coincideModalidad && coincideEstado) {
                horarios.add(horario);
            }
        }
    }

    // =========================================
    // LIMPIAR FILTROS
    // =========================================

    public void limpiarFiltros() {

        filtroModalidad = "TODAS";
        filtroEstado = "TODOS";

        filtrar();
    }

    // =========================================
    // INDICADORES
    // =========================================

    public int getTotalClases() {

        return todosLosHorarios.size();
    }

    public int getTotalProgramadas() {

        return (int) todosLosHorarios.stream()
                .filter(h -> h != null
                        && "PROGRAMADA".equalsIgnoreCase(h.getEstado()))
                .count();
    }

    public int getTotalPracticas() {

        return (int) todosLosHorarios.stream()
                .filter(h -> h != null
                        && "PRACTICA".equalsIgnoreCase(h.getModalidad()))
                .count();
    }

    public int getTotalTeoricas() {

        return (int) todosLosHorarios.stream()
                .filter(h -> h != null
                        && "TEORICA".equalsIgnoreCase(h.getModalidad()))
                .count();
    }

    public int getTotalCompletadas() {

        return (int) todosLosHorarios.stream()
                .filter(h -> h != null
                        && "COMPLETADA".equalsIgnoreCase(h.getEstado()))
                .count();
    }

    public int getTotalEnCurso() {

        return (int) todosLosHorarios.stream()
                .filter(h -> h != null
                        && "EN_CURSO".equalsIgnoreCase(h.getEstado()))
                .count();
    }

    public int getTotalCanceladas() {

        return (int) todosLosHorarios.stream()
                .filter(h -> h != null
                        && "CANCELADA".equalsIgnoreCase(h.getEstado()))
                .count();
    }

    // =========================================
    // MENSAJES
    // =========================================

    private void mostrarMensaje(
            FacesMessage.Severity severidad,
            String resumen,
            String detalle) {

        FacesContext context =
                FacesContext.getCurrentInstance();

        if (context != null) {

            context.addMessage(
                    null,
                    new FacesMessage(severidad, resumen, detalle)
            );
        }
    }

    // =========================================
    // GETTERS Y SETTERS
    // =========================================

    public List<HorarioInstructor> getHorarios() {
        return horarios;
    }

    public String getFiltroModalidad() {
        return filtroModalidad;
    }

    public void setFiltroModalidad(String filtroModalidad) {
        this.filtroModalidad = filtroModalidad;
    }

    public String getFiltroEstado() {
        return filtroEstado;
    }

    public void setFiltroEstado(String filtroEstado) {
        this.filtroEstado = filtroEstado;
    }

    public List<HorarioInstructor> getTodosLosHorarios() {
        return todosLosHorarios;
    }
}

