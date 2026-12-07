
package com.futuredrivers.controller;

import com.futuredrivers.dao.DisponibilidadDAO;
import com.futuredrivers.dao.DisponibilidadDAO.BloqueHorarioVista;
import com.futuredrivers.model.DisponibilidadInstructor;

import jakarta.annotation.PostConstruct;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Named("disponibilidadInstructorBean")
@ViewScoped
public class DisponibilidadInstructorBean implements Serializable {

    private static final long serialVersionUID = 1L;

    @Inject
    private DisponibilidadDAO disponibilidadDAO;

    @Inject
    private SesionBean sesionBean;

    private List<BloqueHorarioVista> disponibilidades = new ArrayList<>();

    private LocalDate fecha;
    private LocalTime horaInicio;
    private LocalTime horaFin;
    private String modalidad = "PRACTICA";

    // =========================================
    // INICIALIZAR
    // =========================================

    @PostConstruct
    public void init() {
        limpiarFormulario();
        cargarDisponibilidades();
    }

    // =========================================
    // VALIDAR SESIÓN DEL INSTRUCTOR
    // =========================================

    private boolean sesionInstructorValida() {
        return sesionBean != null
                && sesionBean.isAutenticado()
                && sesionBean.isEsInstructor()
                && sesionBean.getIdUsuario() != null;
    }

    // =========================================
    // CARGAR DISPONIBILIDADES
    // =========================================

    public void cargarDisponibilidades() {

        if (!sesionInstructorValida()) {
            disponibilidades = new ArrayList<>();

            mostrarMensaje(
                    FacesMessage.SEVERITY_ERROR,
                    "Acceso denegado",
                    "Debes iniciar sesión como instructor."
            );
            return;
        }

        try {
            disponibilidades = disponibilidadDAO.listarPorInstructor(
                    sesionBean.getIdUsuario()
            );

            if (disponibilidades == null) {
                disponibilidades = new ArrayList<>();
            }

        } catch (Exception e) {
            e.printStackTrace();
            disponibilidades = new ArrayList<>();

            mostrarMensaje(
                    FacesMessage.SEVERITY_ERROR,
                    "Error",
                    "No se pudieron cargar tus disponibilidades."
            );
        }
    }

    // =========================================
    // REGISTRAR DISPONIBILIDAD AUTOMÁTICAMENTE
    // =========================================

    public void registrarDisponibilidad() {

        if (!sesionInstructorValida()) {
            mostrarMensaje(
                    FacesMessage.SEVERITY_ERROR,
                    "Acceso denegado",
                    "La sesión del instructor no es válida."
            );
            return;
        }

        if (fecha == null || horaInicio == null || horaFin == null) {
            mostrarMensaje(
                    FacesMessage.SEVERITY_WARN,
                    "Datos incompletos",
                    "Completa la fecha, hora de inicio y hora de fin."
            );
            return;
        }

        if (fecha.isBefore(LocalDate.now())) {
            mostrarMensaje(
                    FacesMessage.SEVERITY_WARN,
                    "Fecha incorrecta",
                    "No puedes registrar disponibilidades en fechas pasadas."
            );
            return;
        }

        if (fecha.equals(LocalDate.now())
                && !horaInicio.isAfter(LocalTime.now())) {
            mostrarMensaje(
                    FacesMessage.SEVERITY_WARN,
                    "Hora incorrecta",
                    "La hora de inicio debe ser posterior a la hora actual."
            );
            return;
        }

        if (!horaFin.isAfter(horaInicio)) {
            mostrarMensaje(
                    FacesMessage.SEVERITY_WARN,
                    "Horario incorrecto",
                    "La hora de fin debe ser posterior a la hora de inicio."
            );
            return;
        }

        String modalidadNormalizada = modalidad == null
                ? ""
                : modalidad.trim().toUpperCase(Locale.ROOT);

        if (!"PRACTICA".equals(modalidadNormalizada)
                && !"TEORICA".equals(modalidadNormalizada)) {
            mostrarMensaje(
                    FacesMessage.SEVERITY_WARN,
                    "Modalidad incorrecta",
                    "Selecciona una modalidad válida."
            );
            return;
        }

        try {
            DisponibilidadInstructor bloque =
                    new DisponibilidadInstructor();

            bloque.setIdInstructor(sesionBean.getIdUsuario());

            // El vehículo se asigna posteriormente
            // al programar una clase práctica.
            bloque.setIdVehiculo(null);

            bloque.setFecha(fecha);
            bloque.setHoraInicio(horaInicio);
            bloque.setHoraFin(horaFin);
            bloque.setModalidad(modalidadNormalizada);
            bloque.setEstado("DISPONIBLE");

            // El DAO valida los cruces y guarda directamente
            // el registro con estado DISPONIBLE.
            disponibilidadDAO.guardar(bloque);

            mostrarMensaje(
                    FacesMessage.SEVERITY_INFO,
                    "Disponibilidad registrada",
                    "Tu disponibilidad quedó registrada automáticamente. "
                    + "No necesita aprobación del administrador."
            );

            limpiarFormulario();
            cargarDisponibilidades();

        } catch (IllegalArgumentException e) {
            mostrarMensaje(
                    FacesMessage.SEVERITY_WARN,
                    "No se puede registrar el horario",
                    e.getMessage()
            );

        } catch (Exception e) {
            e.printStackTrace();

            mostrarMensaje(
                    FacesMessage.SEVERITY_ERROR,
                    "Error al registrar",
                    "Ocurrió un problema al guardar la disponibilidad. "
                    + "Inténtalo nuevamente."
            );
        }
    }

    // =========================================
    // ELIMINAR DISPONIBILIDAD
    // =========================================

    public void eliminarDisponibilidad(Long idDisponibilidad) {

        if (!sesionInstructorValida()) {
            mostrarMensaje(
                    FacesMessage.SEVERITY_ERROR,
                    "Acceso denegado",
                    "La sesión del instructor no es válida."
            );
            return;
        }

        if (idDisponibilidad == null) {
            mostrarMensaje(
                    FacesMessage.SEVERITY_WARN,
                    "Registro inválido",
                    "No se identificó la disponibilidad seleccionada."
            );
            return;
        }

        try {
            boolean eliminada = disponibilidadDAO.eliminarSiDisponible(
                    idDisponibilidad,
                    sesionBean.getIdUsuario()
            );

            if (eliminada) {
                mostrarMensaje(
                        FacesMessage.SEVERITY_INFO,
                        "Disponibilidad eliminada",
                        "Tu disponibilidad se eliminó correctamente."
                );
            } else {
                mostrarMensaje(
                        FacesMessage.SEVERITY_WARN,
                        "No se pudo eliminar",
                        "Solo puedes eliminar tus disponibilidades "
                        + "que todavía no estén reservadas ni bloqueadas."
                );
            }

            cargarDisponibilidades();

        } catch (Exception e) {
            e.printStackTrace();

            mostrarMensaje(
                    FacesMessage.SEVERITY_ERROR,
                    "Error",
                    "No se pudo eliminar la disponibilidad."
            );
        }
    }

    // =========================================
    // LIMPIAR FORMULARIO
    // =========================================

    public void limpiarFormulario() {
        fecha = LocalDate.now().plusDays(1);
        horaInicio = LocalTime.of(8, 0);
        horaFin = LocalTime.of(9, 0);
        modalidad = "PRACTICA";
    }

    // =========================================
    // MOSTRAR MENSAJES
    // =========================================

    private void mostrarMensaje(
            FacesMessage.Severity severidad,
            String titulo,
            String detalle) {

        FacesContext context = FacesContext.getCurrentInstance();

        if (context != null) {
            context.addMessage(
                    null,
                    new FacesMessage(severidad, titulo, detalle)
            );
        }
    }

    // =========================================
    // GETTERS Y SETTERS
    // =========================================

    public List<BloqueHorarioVista> getDisponibilidades() {
        return disponibilidades;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public void setFecha(LocalDate fecha) {
        this.fecha = fecha;
    }

    public LocalTime getHoraInicio() {
        return horaInicio;
    }

    public void setHoraInicio(LocalTime horaInicio) {
        this.horaInicio = horaInicio;
    }

    public LocalTime getHoraFin() {
        return horaFin;
    }

    public void setHoraFin(LocalTime horaFin) {
        this.horaFin = horaFin;
    }

    public String getModalidad() {
        return modalidad;
    }

    public void setModalidad(String modalidad) {
        this.modalidad = modalidad;
    }
}
