package com.futuredrivers.model;

import java.time.LocalDateTime;

public class BitacoraEvaluacion {
    private Long idEvaluacion;
    private Long idClase;
    private Integer puntajeEstacionamiento;
    private Integer puntajeTrafico;
    private Integer puntajeSenales;
    private String observaciones;
    private LocalDateTime registradoEn;

    public Long getIdEvaluacion() { return idEvaluacion; }
    public void setIdEvaluacion(Long idEvaluacion) { this.idEvaluacion = idEvaluacion; }
    public Long getIdClase() { return idClase; }
    public void setIdClase(Long idClase) { this.idClase = idClase; }
    public Integer getPuntajeEstacionamiento() { return puntajeEstacionamiento; }
    public void setPuntajeEstacionamiento(Integer puntajeEstacionamiento) { this.puntajeEstacionamiento = puntajeEstacionamiento; }
    public Integer getPuntajeTrafico() { return puntajeTrafico; }
    public void setPuntajeTrafico(Integer puntajeTrafico) { this.puntajeTrafico = puntajeTrafico; }
    public Integer getPuntajeSenales() { return puntajeSenales; }
    public void setPuntajeSenales(Integer puntajeSenales) { this.puntajeSenales = puntajeSenales; }
    public String getObservaciones() { return observaciones; }
    public void setObservaciones(String observaciones) { this.observaciones = observaciones; }
    public LocalDateTime getRegistradoEn() { return registradoEn; }
    public void setRegistradoEn(LocalDateTime registradoEn) { this.registradoEn = registradoEn; }
}
