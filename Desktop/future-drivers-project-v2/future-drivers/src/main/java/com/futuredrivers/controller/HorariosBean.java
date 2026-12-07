package com.futuredrivers.controller;

import com.futuredrivers.dao.DisponibilidadDAO;
import com.futuredrivers.dao.DisponibilidadDAO.BloqueHorarioVista;
import com.futuredrivers.dao.VehiculoDAO;
import com.futuredrivers.model.DisponibilidadInstructor;
import com.futuredrivers.model.Vehiculo;
import com.futuredrivers.service.AsignacionFlotaService;
import jakarta.annotation.PostConstruct;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

@Named
@ViewScoped
public class HorariosBean implements Serializable {

    private static final DateTimeFormatter HORA_FORMATTER = DateTimeFormatter.ofPattern("H:mm");

    @Inject
    private DisponibilidadDAO disponibilidadDAO;

    @Inject
    private VehiculoDAO vehiculoDAO;

    @Inject
    private AsignacionFlotaService asignacionFlotaService;

    @Inject
    private SesionBean sesionBean;

    private String fechaTexto;
    private String horaInicioTexto = "08:00";
    private String horaFinTexto = "10:00";
    private String modalidad = "PRACTICA";
    private Integer idVehiculo;

    private List<Vehiculo> vehiculosDisponibles = new ArrayList<>();
    private List<BloqueHorarioVista> misBloques = new ArrayList<>();

    @PostConstruct
    public void init() {
        fechaTexto = LocalDate.now().plusDays(1).toString();
        cargarDatos();
    }

    public void cargarDatos() {
        FacesContext ctx = FacesContext.getCurrentInstance();
        Long idInstructor = obtenerIdInstructorActual();

        if (idInstructor == null) {
            vehiculosDisponibles = new ArrayList<>();
            misBloques = new ArrayList<>();
            if (ctx != null) {
                ctx.addMessage(null, new FacesMessage(FacesMessage.SEVERITY_WARN,
                        "Sesión no iniciada", "Inicia sesión para gestionar tus horarios disponibles."));
            }
            return;
        }

        try {
            vehiculosDisponibles = vehiculoDAO != null ? vehiculoDAO.listarDisponiblesVigentes() : new ArrayList<>();
            misBloques = disponibilidadDAO != null ? disponibilidadDAO.listarPorInstructor(idInstructor) : new ArrayList<>();
            if (vehiculosDisponibles == null) vehiculosDisponibles = new ArrayList<>();
            if (misBloques == null) misBloques = new ArrayList<>();
        } catch (Exception e) {
            vehiculosDisponibles = new ArrayList<>();
            misBloques = new ArrayList<>();
            if (ctx != null) {
                ctx.addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR,
                        "Error al cargar horarios", "No se pudieron cargar vehículos o bloques: " + e.getMessage()));
            }
        }
    }

    public void registrarHorario() {
        FacesContext ctx = FacesContext.getCurrentInstance();
        Long idInstructor = obtenerIdInstructorActual();

        try {
            if (idInstructor == null) {
                throw new IllegalStateException("No hay una sesión de usuario activa.");
            }
            if (fechaTexto == null || fechaTexto.isBlank()) {
                throw new IllegalArgumentException("Ingresa una fecha válida (YYYY-MM-DD).");
            }
            if (horaInicioTexto == null || horaInicioTexto.isBlank() || horaFinTexto == null || horaFinTexto.isBlank()) {
                throw new IllegalArgumentException("Ingresa la hora de inicio y fin (HH:mm).");
            }

            LocalDate fecha;
            LocalTime inicio;
            LocalTime fin;
            try {
                fecha = LocalDate.parse(fechaTexto.trim());
                inicio = LocalTime.parse(horaInicioTexto.trim(), HORA_FORMATTER);
                fin = LocalTime.parse(horaFinTexto.trim(), HORA_FORMATTER);
            } catch (DateTimeParseException ex) {
                throw new IllegalArgumentException("Formato inválido. Usa fecha YYYY-MM-DD y horas HH:mm (ej. 08:00).");
            }

            if (!fin.isAfter(inicio)) {
                throw new IllegalArgumentException("La hora de fin debe ser mayor que la hora de inicio.");
            }

            if ("PRACTICA".equals(modalidad) && idVehiculo == null) {
                throw new IllegalArgumentException("Selecciona un vehículo disponible para la modalidad PRÁCTICA.");
            }

            if (disponibilidadDAO.existeCruceInstructor(idInstructor, fecha, inicio, fin)) {
                throw new IllegalStateException("Ya tienes un bloque registrado que se cruza con ese rango horario.");
            }

            DisponibilidadInstructor bloque = new DisponibilidadInstructor();
            bloque.setIdInstructor(idInstructor);
            bloque.setIdVehiculo("PRACTICA".equals(modalidad) ? idVehiculo : null);
            bloque.setFecha(fecha);
            bloque.setHoraInicio(inicio);
            bloque.setHoraFin(fin);
            bloque.setModalidad(modalidad);
            bloque.setEstado("DISPONIBLE");

            asignacionFlotaService.registrarHorarioConVehiculo(bloque);
            cargarDatos();

            if (ctx != null) {
                ctx.addMessage(null, new FacesMessage(FacesMessage.SEVERITY_INFO,
                        "Horario registrado", "Tu disponibilidad quedó guardada para el " + fecha + "."));
            }
        } catch (Exception e) {
            if (ctx != null) {
                ctx.addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR,
                        "No se pudo registrar el horario", e.getMessage()));
            }
        }
    }

    public void eliminarBloque(Long idDisponibilidad) {
        FacesContext ctx = FacesContext.getCurrentInstance();
        Long idInstructor = obtenerIdInstructorActual();

        try {
            if (idInstructor == null) {
                throw new IllegalStateException("No hay una sesión de usuario activa.");
            }
            if (idDisponibilidad == null) {
                throw new IllegalArgumentException("Bloque de disponibilidad no válido.");
            }

            disponibilidadDAO.eliminarSiDisponible(idDisponibilidad, idInstructor);
            cargarDatos();

            if (ctx != null) {
                ctx.addMessage(null, new FacesMessage(FacesMessage.SEVERITY_INFO,
                        "Bloque eliminado", "Se retiró el horario disponible."));
            }
        } catch (Exception e) {
            if (ctx != null) {
                ctx.addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR,
                        "Error al eliminar", e.getMessage()));
            }
        }
    }

    private Long obtenerIdInstructorActual() {
        return sesionBean != null ? sesionBean.getIdUsuario() : null;
    }

    public String getFechaTexto() { return fechaTexto; }
    public void setFechaTexto(String fechaTexto) { this.fechaTexto = fechaTexto; }
    public String getHoraInicioTexto() { return horaInicioTexto; }
    public void setHoraInicioTexto(String horaInicioTexto) { this.horaInicioTexto = horaInicioTexto; }
    public String getHoraFinTexto() { return horaFinTexto; }
    public void setHoraFinTexto(String horaFinTexto) { this.horaFinTexto = horaFinTexto; }
    public String getModalidad() { return modalidad; }
    public void setModalidad(String modalidad) { this.modalidad = modalidad; }
    public Integer getIdVehiculo() { return idVehiculo; }
    public void setIdVehiculo(Integer idVehiculo) { this.idVehiculo = idVehiculo; }
    public List<Vehiculo> getVehiculosDisponibles() { return vehiculosDisponibles; }
    public List<BloqueHorarioVista> getMisBloques() { return misBloques; }
}