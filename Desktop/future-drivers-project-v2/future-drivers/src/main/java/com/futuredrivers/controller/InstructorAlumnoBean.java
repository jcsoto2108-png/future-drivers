
package com.futuredrivers.controller;

import com.futuredrivers.dao.InstructorAlumnoDAO;
import com.futuredrivers.model.AlumnoInstructor;

import jakarta.annotation.PostConstruct;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

@Named
@ViewScoped
public class InstructorAlumnoBean implements Serializable {

    private static final long serialVersionUID = 1L;

    @Inject
    private InstructorAlumnoDAO instructorAlumnoDAO;

    @Inject
    private SesionBean sesionBean;

    private List<AlumnoInstructor> alumnos = new ArrayList<>();

    private String filtro;

    @PostConstruct
    public void init() {
        cargarAlumnos();
    }

    /**
     * Carga exclusivamente los alumnos asignados
     * al instructor que inició sesión.
     */
    public void cargarAlumnos() {

        alumnos = new ArrayList<>();

        if (sesionBean == null
                || !sesionBean.isAutenticado()
                || !sesionBean.isEsInstructor()
                || sesionBean.getIdUsuario() == null) {

            mostrarMensaje(
                    FacesMessage.SEVERITY_ERROR,
                    "Acceso denegado",
                    "No tienes permisos para consultar este módulo.");

            return;
        }

        alumnos = instructorAlumnoDAO.listarAlumnos(
                sesionBean.getIdUsuario(),
                filtro
        );
    }

    /**
     * Ejecuta la búsqueda por DNI, nombres o apellidos.
     */
    public void buscar() {
        cargarAlumnos();
    }

    /**
     * Limpia el filtro y vuelve a cargar el listado.
     */
    public void limpiar() {
        filtro = null;
        cargarAlumnos();
    }

    public int getTotalAlumnos() {
        return alumnos == null ? 0 : alumnos.size();
    }

    private void mostrarMensaje(
            FacesMessage.Severity severidad,
            String titulo,
            String detalle) {

        FacesContext.getCurrentInstance()
                .addMessage(null,
                        new FacesMessage(
                                severidad,
                                titulo,
                                detalle));
    }

    // =========================
    // GETTERS Y SETTERS
    // =========================

    public List<AlumnoInstructor> getAlumnos() {
        return alumnos;
    }

    public void setAlumnos(List<AlumnoInstructor> alumnos) {
        this.alumnos = alumnos;
    }

    public String getFiltro() {
        return filtro;
    }

    public void setFiltro(String filtro) {
        this.filtro = filtro;
    }
}
