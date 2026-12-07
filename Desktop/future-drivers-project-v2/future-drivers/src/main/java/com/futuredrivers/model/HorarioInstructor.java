
package com.futuredrivers.model;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class HorarioInstructor implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long idClase;
    private String nombreAlumno;
    private String nombreInstructor;
    private String categoriaLicencia;
    private String nombrePaquete;
    private String modalidad;
    private LocalDateTime fechaHoraInicio;
    private LocalDateTime fechaHoraFin;
    private String estado;
    private String placaVehiculo;

    private static final Locale LOCALE_ES =
            new Locale("es", "PE");

    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy", LOCALE_ES);

    private static final DateTimeFormatter FORMATO_DIA =
            DateTimeFormatter.ofPattern("EEEE", LOCALE_ES);

    private static final DateTimeFormatter FORMATO_HORA =
            DateTimeFormatter.ofPattern("HH:mm", LOCALE_ES);

    // =========================================
    // GETTERS Y SETTERS
    // =========================================

    public Long getIdClase() {
        return idClase;
    }

    public void setIdClase(Long idClase) {
        this.idClase = idClase;
    }

    public String getNombreAlumno() {
        return nombreAlumno;
    }

    public void setNombreAlumno(String nombreAlumno) {
        this.nombreAlumno = nombreAlumno;
    }

    public String getNombreInstructor() {
        return nombreInstructor;
    }

    public void setNombreInstructor(String nombreInstructor) {
        this.nombreInstructor = nombreInstructor;
    }

    public String getCategoriaLicencia() {
        return categoriaLicencia;
    }

    public void setCategoriaLicencia(String categoriaLicencia) {
        this.categoriaLicencia = categoriaLicencia;
    }

    public String getNombrePaquete() {
        return nombrePaquete;
    }

    public void setNombrePaquete(String nombrePaquete) {
        this.nombrePaquete = nombrePaquete;
    }

    public String getModalidad() {
        return modalidad;
    }

    public void setModalidad(String modalidad) {
        this.modalidad = modalidad;
    }

    public LocalDateTime getFechaHoraInicio() {
        return fechaHoraInicio;
    }

    public void setFechaHoraInicio(LocalDateTime fechaHoraInicio) {
        this.fechaHoraInicio = fechaHoraInicio;
    }

    public LocalDateTime getFechaHoraFin() {
        return fechaHoraFin;
    }

    public void setFechaHoraFin(LocalDateTime fechaHoraFin) {
        this.fechaHoraFin = fechaHoraFin;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public String getPlacaVehiculo() {
        return placaVehiculo;
    }

    public void setPlacaVehiculo(String placaVehiculo) {
        this.placaVehiculo = placaVehiculo;
    }

    // =========================================
    // FORMATO DE FECHA Y HORA
    // =========================================

    public String getFecha() {

        if (fechaHoraInicio == null) {
            return "";
        }

        return fechaHoraInicio.format(FORMATO_FECHA);
    }

    public String getDiaSemana() {

        if (fechaHoraInicio == null) {
            return "";
        }

        String dia = fechaHoraInicio.format(FORMATO_DIA);

        return dia.substring(0, 1).toUpperCase(LOCALE_ES)
                + dia.substring(1);
    }

    public String getHoraInicio() {

        if (fechaHoraInicio == null) {
            return "";
        }

        return fechaHoraInicio.format(FORMATO_HORA);
    }

    public String getHoraFin() {

        if (fechaHoraFin == null) {
            return "";
        }

        return fechaHoraFin.format(FORMATO_HORA);
    }

    // =========================================
    // ETIQUETA DE MODALIDAD
    // =========================================

    public String getModalidadEtiqueta() {

        if (modalidad == null) {
            return "";
        }

        return switch (modalidad.toUpperCase(Locale.ROOT)) {
            case "PRACTICA" -> "Clase práctica";
            case "TEORICA" -> "Clase teórica";
            default -> modalidad;
        };
    }

    // =========================================
    // ETIQUETA DE ESTADO
    // =========================================

    public String getEstadoEtiqueta() {

        if (estado == null) {
            return "";
        }

        return switch (estado.toUpperCase(Locale.ROOT)) {
            case "PROGRAMADA" -> "Programada";
            case "EN_CURSO" -> "En curso";
            case "COMPLETADA" -> "Completada";
            case "CANCELADA" -> "Cancelada";
            case "REPROGRAMADA" -> "Reprogramada";
            default -> estado;
        };
    }
}
