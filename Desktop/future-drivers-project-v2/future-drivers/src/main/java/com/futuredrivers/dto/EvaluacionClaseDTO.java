package com.futuredrivers.dto;

import java.io.Serializable;

public record EvaluacionClaseDTO(
        Integer puntajeEstacionamiento,
        Integer puntajeTrafico,
        Integer puntajeSenales,
        String observaciones
) implements Serializable {
}
