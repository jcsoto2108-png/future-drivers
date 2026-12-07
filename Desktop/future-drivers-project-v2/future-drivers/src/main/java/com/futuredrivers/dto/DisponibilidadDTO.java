
package com.futuredrivers.dto;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public record DisponibilidadDTO(
        Long idDisponibilidad,
        Long idInstructor,
        String nombreInstructor,
        Integer idVehiculo,
        String placaVehiculo,
        LocalDate fecha,
        LocalTime horaInicio,
        LocalTime horaFin,
        String modalidad,
        String estado
) implements Serializable {

    public String getNombreInstructor() {
        return nombreInstructor != null
                ? nombreInstructor
                : "";
    }

    public String getPlacaVehiculo() {
        return placaVehiculo != null
                ? placaVehiculo
                : "Sin vehículo";
    }

    public String getFechaTexto() {
        if (fecha == null) {
            return "";
        }

        return fecha.format(
                DateTimeFormatter.ofPattern("dd/MM/yyyy")
        );
    }

    public String getHoraInicioTexto() {
        if (horaInicio == null) {
            return "";
        }

        return horaInicio.format(
                DateTimeFormatter.ofPattern("HH:mm")
        );
    }

    public String getHoraFinTexto() {
        if (horaFin == null) {
            return "";
        }

        return horaFin.format(
                DateTimeFormatter.ofPattern("HH:mm")
        );
    }

    public String getModalidadTexto() {
        if (modalidad == null) {
            return "";
        }

        return switch (modalidad) {
            case "PRACTICA" -> "Práctica";
            case "TEORICA" -> "Teórica";
            default -> modalidad;
        };
    }

    public String getEstadoTexto() {
        if (estado == null) {
            return "";
        }

        return switch (estado) {
            case "PENDIENTE" -> "Pendiente de revisión";
            case "DISPONIBLE" -> "Aprobada";
            case "RECHAZADO" -> "Rechazada";
            case "RESERVADO" -> "Reservada";
            case "BLOQUEADO" -> "Bloqueada";
            default -> estado;
        };
    }

    public boolean isPendiente() {
        return "PENDIENTE".equals(estado);
    }

    public boolean isDisponible() {
        return "DISPONIBLE".equals(estado);
    }

    public boolean isRechazado() {
        return "RECHAZADO".equals(estado);
    }

    public boolean isReservado() {
        return "RESERVADO".equals(estado);
    }
}
