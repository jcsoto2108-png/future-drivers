package com.futuredrivers.dto;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public record AgendaClaseDTO(
        Long idClase,
        String alumnoNombre,
        String dniAlumno,
        String categoriaLicencia,
        String nombrePaquete,
        Integer idVehiculo,
        String placaVehiculo,
        String tipoClase,
        LocalDateTime fechaHoraInicio,
        LocalDateTime fechaHoraFin,
        String pinValidacion,
        String estado,
        Integer duracionMinutos,
        Double calificacion
) implements Serializable {

    public String getAlumnoNombre() {
        return alumnoNombre != null ? alumnoNombre : "";
    }

    public String getDniAlumno() {
        return dniAlumno != null ? dniAlumno : "";
    }

    public String getCategoriaLicencia() {
        return categoriaLicencia != null ? categoriaLicencia : "";
    }

    public String getNombrePaquete() {
        return nombrePaquete != null ? nombrePaquete : "Sin paquete";
    }

    public String getPlacaVehiculo() {
        return placaVehiculo != null ? placaVehiculo : "Sin vehículo";
    }

    public String getTipoClase() {
        return tipoClase != null ? tipoClase : "";
    }

    public String getEstado() {
        return estado != null ? estado : "";
    }

    public String getFechaTexto() {
        if (fechaHoraInicio == null) {
            return "";
        }

        return fechaHoraInicio.format(
                DateTimeFormatter.ofPattern("dd/MM/yyyy")
        );
    }

    public String getHoraInicioTexto() {
        if (fechaHoraInicio == null) {
            return "";
        }

        return fechaHoraInicio.format(
                DateTimeFormatter.ofPattern("HH:mm")
        );
    }

    public String getHoraFinTexto() {
        if (fechaHoraFin == null) {
            return "";
        }

        return fechaHoraFin.format(
                DateTimeFormatter.ofPattern("HH:mm")
        );
    }

    public Integer getDuracionMinutos() {
        return duracionMinutos != null ? duracionMinutos : 0;
    }

    public Double getDuracionHoras() {
        return getDuracionMinutos() / 60.0;
    }

    public Double getCalificacion() {
        return calificacion;
    }

    public boolean isProgramada() {
        return "PROGRAMADA".equals(estado);
    }

    public boolean isEnCurso() {
        return "EN_CURSO".equals(estado);
    }

    public boolean isCompletada() {
        return "COMPLETADA".equals(estado);
    }
}

