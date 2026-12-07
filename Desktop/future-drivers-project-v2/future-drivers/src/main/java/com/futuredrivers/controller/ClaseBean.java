package com.futuredrivers.controller;

import com.futuredrivers.dao.ClaseDAO;
import com.futuredrivers.dto.AgendaClaseDTO;
import com.futuredrivers.dto.EvaluacionClaseDTO;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.SessionScoped;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Named("instructorClaseBean")
@SessionScoped
public class ClaseBean implements Serializable {

    private static final long serialVersionUID = 1L;

    @Inject
    private ClaseDAO claseDAO;

    @Inject
    private SesionBean sesionBean;

    // =====================================================
    // LISTAS DE CLASES
    // =====================================================

    private List<AgendaClaseDTO> clases = new ArrayList<>();
    private List<AgendaClaseDTO> clasesFiltradas = new ArrayList<>();

    // =====================================================
    // FILTROS
    // =====================================================

    private String filtroTexto = "";
    private String filtroTipo = "";
    private String filtroEstado = "";
    private String filtroCategoria = "";

    // =====================================================
    // VALIDACIÓN DE INICIO
    // =====================================================

    private Long idClaseSeleccionada;
    private String pinIngresado = "";

    // =====================================================
    // EVALUACIÓN
    // =====================================================

    private Long idClaseEvaluacion;

    private Integer puntajeEstacionamiento;
    private Integer puntajeTrafico;
    private Integer puntajeSenales;

    private String observacionesEvaluacion = "";

    @PostConstruct
    public void init() {
        cargarClases();
    }

    // =====================================================
    // VALIDAR SESIÓN DEL INSTRUCTOR
    // =====================================================

    private boolean sesionInstructorValida() {

        return sesionBean != null
                && sesionBean.isAutenticado()
                && sesionBean.isEsInstructor()
                && sesionBean.getIdUsuario() != null;
    }

    // =====================================================
    // CARGAR CLASES
    // =====================================================

    public void cargarClases() {

        if (!sesionInstructorValida()) {
            clases = new ArrayList<>();
            clasesFiltradas = new ArrayList<>();
            return;
        }

        try {

            clases = claseDAO.listarPorInstructor(
                    sesionBean.getIdUsuario()
            );

            if (clases == null) {
                clases = new ArrayList<>();
            }

            aplicarFiltros();

        } catch (Exception e) {

            clases = new ArrayList<>();
            clasesFiltradas = new ArrayList<>();

            mostrarMensaje(
                    FacesMessage.SEVERITY_ERROR,
                    "Error",
                    "No se pudo cargar la agenda del instructor."
            );
        }
    }

    // =====================================================
    // FILTROS
    // =====================================================

    public void aplicarFiltros() {

        clasesFiltradas = new ArrayList<>();

        if (clases == null) {
            return;
        }

        String texto = normalizar(filtroTexto);
        String tipo = normalizar(filtroTipo);
        String estado = normalizar(filtroEstado);
        String categoria = normalizar(filtroCategoria);

        for (AgendaClaseDTO clase : clases) {

            boolean coincideTexto =
                    texto.isEmpty()
                    || normalizar(clase.alumnoNombre()).contains(texto)
                    || normalizar(clase.dniAlumno()).contains(texto)
                    || normalizar(clase.placaVehiculo()).contains(texto)
                    || normalizar(clase.nombrePaquete()).contains(texto);

            boolean coincideTipo =
                    tipo.isEmpty()
                    || normalizar(clase.tipoClase()).equals(tipo);

            boolean coincideEstado =
                    estado.isEmpty()
                    || normalizar(clase.estado()).equals(estado);

            boolean coincideCategoria =
                    categoria.isEmpty()
                    || normalizar(clase.categoriaLicencia())
                            .equals(categoria);

            if (coincideTexto
                    && coincideTipo
                    && coincideEstado
                    && coincideCategoria) {

                clasesFiltradas.add(clase);
            }
        }
    }

    public void filtrar() {
        aplicarFiltros();
    }

    public void limpiarFiltros() {

        filtroTexto = "";
        filtroTipo = "";
        filtroEstado = "";
        filtroCategoria = "";

        aplicarFiltros();
    }

    private String normalizar(String valor) {

        return valor == null
                ? ""
                : valor.trim().toUpperCase(Locale.ROOT);
    }

    // =====================================================
    // PREPARAR INICIO DE CLASE
    // =====================================================

    public void prepararInicio(AgendaClaseDTO clase) {

        if (!sesionInstructorValida()) {
            mostrarMensaje(
                    FacesMessage.SEVERITY_ERROR,
                    "Acceso denegado",
                    "La sesión del instructor no es válida."
            );
            return;
        }

        if (clase == null || clase.idClase() == null) {

            mostrarMensaje(
                    FacesMessage.SEVERITY_ERROR,
                    "Error",
                    "No se pudo identificar la clase."
            );
            return;
        }

        if (!"PROGRAMADA".equals(clase.estado())) {

            mostrarMensaje(
                    FacesMessage.SEVERITY_WARN,
                    "Atención",
                    "Solamente puedes iniciar clases programadas."
            );
            return;
        }

        idClaseSeleccionada = clase.idClase();
        pinIngresado = "";

        mostrarMensaje(
                FacesMessage.SEVERITY_INFO,
                "Validación de clase",
                "Ingresa el PIN de cuatro dígitos para iniciar la clase."
        );
    }

    // =====================================================
    // INICIAR CLASE CON PIN
    // =====================================================

    public void iniciarClase() {

        if (!sesionInstructorValida()) {

            mostrarMensaje(
                    FacesMessage.SEVERITY_ERROR,
                    "Acceso denegado",
                    "La sesión del instructor no es válida."
            );
            return;
        }

        if (idClaseSeleccionada == null) {

            mostrarMensaje(
                    FacesMessage.SEVERITY_ERROR,
                    "Error",
                    "No se ha seleccionado una clase."
            );
            return;
        }

        if (pinIngresado == null
                || !pinIngresado.matches("\\d{4}")) {

            mostrarMensaje(
                    FacesMessage.SEVERITY_WARN,
                    "PIN incorrecto",
                    "Ingresa un PIN válido de cuatro dígitos."
            );
            return;
        }

        try {

            boolean iniciado = claseDAO.marcarAsistenciaConPin(
                    idClaseSeleccionada,
                    sesionBean.getIdUsuario(),
                    pinIngresado
            );

            if (iniciado) {

                mostrarMensaje(
                        FacesMessage.SEVERITY_INFO,
                        "Clase iniciada",
                        "La clase se inició correctamente."
                );

                cancelarInicio();
                cargarClases();

            } else {

                mostrarMensaje(
                        FacesMessage.SEVERITY_ERROR,
                        "No se pudo iniciar",
                        "El PIN es incorrecto o la clase ya no está programada."
                );
            }

        } catch (Exception e) {

            mostrarMensaje(
                    FacesMessage.SEVERITY_ERROR,
                    "Error",
                    "Ocurrió un problema al iniciar la clase."
            );
        }
    }

    // =====================================================
    // CANCELAR VALIDACIÓN DEL PIN
    // =====================================================

    public void cancelarInicio() {

        idClaseSeleccionada = null;
        pinIngresado = "";
    }

    // =====================================================
    // COMPLETAR CLASE
    // =====================================================

    public void completarClase(AgendaClaseDTO clase) {

        if (!sesionInstructorValida()) {

            mostrarMensaje(
                    FacesMessage.SEVERITY_ERROR,
                    "Acceso denegado",
                    "La sesión del instructor no es válida."
            );
            return;
        }

        if (clase == null || clase.idClase() == null) {

            mostrarMensaje(
                    FacesMessage.SEVERITY_ERROR,
                    "Error",
                    "No se pudo identificar la clase."
            );
            return;
        }

        if (!"EN_CURSO".equals(clase.estado())) {

            mostrarMensaje(
                    FacesMessage.SEVERITY_WARN,
                    "Atención",
                    "La clase no se encuentra en curso."
            );
            return;
        }

        try {

            boolean completada = claseDAO.marcarClaseCompletada(
                    clase.idClase(),
                    sesionBean.getIdUsuario()
            );

            if (completada) {

                mostrarMensaje(
                        FacesMessage.SEVERITY_INFO,
                        "Clase completada",
                        "La clase se registró como completada."
                );

                cargarClases();

            } else {

                mostrarMensaje(
                        FacesMessage.SEVERITY_WARN,
                        "No se pudo completar",
                        "Verifica el estado y la asignación de la clase."
                );
            }

        } catch (Exception e) {

            mostrarMensaje(
                    FacesMessage.SEVERITY_ERROR,
                    "Error",
                    "No se pudo completar la clase."
            );
        }
    }

    // =====================================================
    // PREPARAR EVALUACIÓN
    // =====================================================

    public void prepararEvaluacion(AgendaClaseDTO clase) {

        if (!sesionInstructorValida()) {

            mostrarMensaje(
                    FacesMessage.SEVERITY_ERROR,
                    "Acceso denegado",
                    "La sesión del instructor no es válida."
            );
            return;
        }

        if (clase == null || clase.idClase() == null) {

            mostrarMensaje(
                    FacesMessage.SEVERITY_ERROR,
                    "Error",
                    "No se pudo identificar la clase."
            );
            return;
        }

        if (!"COMPLETADA".equals(clase.estado())) {

            mostrarMensaje(
                    FacesMessage.SEVERITY_WARN,
                    "Atención",
                    "Primero debes completar la clase para registrar su evaluación."
            );
            return;
        }

        try {

            idClaseEvaluacion = clase.idClase();

            // Limpiar los valores antes de consultar
            puntajeEstacionamiento = null;
            puntajeTrafico = null;
            puntajeSenales = null;
            observacionesEvaluacion = "";

            // Consultar evaluación existente
            EvaluacionClaseDTO evaluacion =
                    claseDAO.obtenerBitacora(
                            idClaseEvaluacion,
                            sesionBean.getIdUsuario()
                    );

            if (evaluacion != null) {

                puntajeEstacionamiento =
                        evaluacion.puntajeEstacionamiento();

                puntajeTrafico =
                        evaluacion.puntajeTrafico();

                puntajeSenales =
                        evaluacion.puntajeSenales();

                observacionesEvaluacion =
                        evaluacion.observaciones() != null
                                ? evaluacion.observaciones()
                                : "";

                mostrarMensaje(
                        FacesMessage.SEVERITY_INFO,
                        "Editar evaluación",
                        "Se cargó la evaluación registrada. Puedes modificarla."
                );

            } else {

                mostrarMensaje(
                        FacesMessage.SEVERITY_INFO,
                        "Nueva evaluación",
                        "Completa los puntajes y observaciones de la clase."
                );
            }

        } catch (Exception e) {

            idClaseEvaluacion = null;

            mostrarMensaje(
                    FacesMessage.SEVERITY_ERROR,
                    "Error",
                    "No se pudo consultar la evaluación existente."
            );
        }
    }

    // =====================================================
    // GUARDAR O ACTUALIZAR EVALUACIÓN
    // =====================================================

    public void guardarEvaluacion() {

        if (!sesionInstructorValida()) {

            mostrarMensaje(
                    FacesMessage.SEVERITY_ERROR,
                    "Acceso denegado",
                    "La sesión del instructor no es válida."
            );
            return;
        }

        if (idClaseEvaluacion == null) {

            mostrarMensaje(
                    FacesMessage.SEVERITY_ERROR,
                    "Error",
                    "No se ha seleccionado una clase para evaluar."
            );
            return;
        }

        if (!puntajeValido(puntajeEstacionamiento)
                || !puntajeValido(puntajeTrafico)
                || !puntajeValido(puntajeSenales)) {

            mostrarMensaje(
                    FacesMessage.SEVERITY_WARN,
                    "Puntajes incorrectos",
                    "Los tres puntajes deben estar entre 0 y 20."
            );
            return;
        }

        try {

            boolean guardada = claseDAO.guardarBitacora(
                    idClaseEvaluacion,
                    sesionBean.getIdUsuario(),
                    puntajeEstacionamiento,
                    puntajeTrafico,
                    puntajeSenales,
                    observacionesEvaluacion != null
                            ? observacionesEvaluacion.trim()
                            : ""
            );

            if (guardada) {

                mostrarMensaje(
                        FacesMessage.SEVERITY_INFO,
                        "Evaluación guardada",
                        "La evaluación se registró o actualizó correctamente."
                );

                // Actualizar la calificación mostrada en las tarjetas
                cargarClases();

            } else {

                mostrarMensaje(
                        FacesMessage.SEVERITY_WARN,
                        "No se pudo guardar",
                        "Verifica que la clase esté completada y asignada a tu usuario."
                );
            }

        } catch (Exception e) {

            mostrarMensaje(
                    FacesMessage.SEVERITY_ERROR,
                    "Error",
                    "Ocurrió un problema al guardar la evaluación."
            );
        }
    }

    private boolean puntajeValido(Integer puntaje) {

        return puntaje != null
                && puntaje >= 0
                && puntaje <= 20;
    }

    // =====================================================
    // PROMEDIO DE EVALUACIÓN
    // =====================================================

    public Double getPromedioEvaluacion() {

        if (!puntajeValido(puntajeEstacionamiento)
                || !puntajeValido(puntajeTrafico)
                || !puntajeValido(puntajeSenales)) {
            return null;
        }

        return (
                puntajeEstacionamiento
                + puntajeTrafico
                + puntajeSenales
        ) / 3.0;
    }

    // =====================================================
    // MENSAJES
    // =====================================================

    private void mostrarMensaje(
            FacesMessage.Severity severidad,
            String titulo,
            String detalle
    ) {

        FacesContext.getCurrentInstance().addMessage(
                null,
                new FacesMessage(severidad, titulo, detalle)
        );
    }

    // =====================================================
    // INDICADORES DEL PANEL
    // =====================================================

    public int getTotalClases() {

        return clases != null ? clases.size() : 0;
    }

    public int getClasesPracticas() {

        if (clases == null) {
            return 0;
        }

        return (int) clases.stream()
                .filter(c -> "PRACTICA".equals(c.tipoClase()))
                .count();
    }

    public int getClasesTeoricas() {

        if (clases == null) {
            return 0;
        }

        return (int) clases.stream()
                .filter(c -> "TEORICA".equals(c.tipoClase()))
                .count();
    }

    public int getClasesEnCurso() {

        if (clases == null) {
            return 0;
        }

        return (int) clases.stream()
                .filter(c -> "EN_CURSO".equals(c.estado()))
                .count();
    }

    public int getClasesPorEvaluar() {

        if (clases == null) {
            return 0;
        }

        return (int) clases.stream()
                .filter(c -> "COMPLETADA".equals(c.estado())
                        && c.calificacion() == null)
                .count();
    }

    // =====================================================
    // GETTERS Y SETTERS
    // =====================================================

    public List<AgendaClaseDTO> getClases() {
        return clases;
    }

    public List<AgendaClaseDTO> getClasesFiltradas() {
        return clasesFiltradas;
    }

    public String getFiltroTexto() {
        return filtroTexto;
    }

    public void setFiltroTexto(String filtroTexto) {
        this.filtroTexto = filtroTexto;
    }

    public String getFiltroTipo() {
        return filtroTipo;
    }

    public void setFiltroTipo(String filtroTipo) {
        this.filtroTipo = filtroTipo;
    }

    public String getFiltroEstado() {
        return filtroEstado;
    }

    public void setFiltroEstado(String filtroEstado) {
        this.filtroEstado = filtroEstado;
    }

    public String getFiltroCategoria() {
        return filtroCategoria;
    }

    public void setFiltroCategoria(String filtroCategoria) {
        this.filtroCategoria = filtroCategoria;
    }

    public Long getIdClaseSeleccionada() {
        return idClaseSeleccionada;
    }

    public void setIdClaseSeleccionada(Long idClaseSeleccionada) {
        this.idClaseSeleccionada = idClaseSeleccionada;
    }

    public String getPinIngresado() {
        return pinIngresado;
    }

    public void setPinIngresado(String pinIngresado) {
        this.pinIngresado = pinIngresado;
    }

    public Long getIdClaseEvaluacion() {
        return idClaseEvaluacion;
    }

    public void setIdClaseEvaluacion(Long idClaseEvaluacion) {
        this.idClaseEvaluacion = idClaseEvaluacion;
    }

    public Integer getPuntajeEstacionamiento() {
        return puntajeEstacionamiento;
    }

    public void setPuntajeEstacionamiento(
            Integer puntajeEstacionamiento
    ) {
        this.puntajeEstacionamiento = puntajeEstacionamiento;
    }

    public Integer getPuntajeTrafico() {
        return puntajeTrafico;
    }

    public void setPuntajeTrafico(Integer puntajeTrafico) {
        this.puntajeTrafico = puntajeTrafico;
    }

    public Integer getPuntajeSenales() {
        return puntajeSenales;
    }

    public void setPuntajeSenales(Integer puntajeSenales) {
        this.puntajeSenales = puntajeSenales;
    }

    public String getObservacionesEvaluacion() {
        return observacionesEvaluacion;
    }

    public void setObservacionesEvaluacion(
            String observacionesEvaluacion
    ) {
        this.observacionesEvaluacion = observacionesEvaluacion;
    }
}
