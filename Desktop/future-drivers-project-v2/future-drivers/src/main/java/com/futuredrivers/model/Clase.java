package com.futuredrivers.model;

import java.time.LocalDateTime;

public class Clase {
    private Long idClase;
    private Long idMatricula;
    private Long idInstructor;
    private Integer idVehiculo;
    private String tipoClase;
    private LocalDateTime fechaHoraInicio;
    private LocalDateTime fechaHoraFin;
    private String pinValidacion;
    private String estado;
    private LocalDateTime horaInicioReal;
    private LocalDateTime horaFinReal;

    public Long getIdClase() { return idClase; }
    public void setIdClase(Long idClase) { this.idClase = idClase; }
    public Long getIdMatricula() { return idMatricula; }
    public void setIdMatricula(Long idMatricula) { this.idMatricula = idMatricula; }
    public Long getIdInstructor() { return idInstructor; }
    public void setIdInstructor(Long idInstructor) { this.idInstructor = idInstructor; }
    public Integer getIdVehiculo() { return idVehiculo; }
    public void setIdVehiculo(Integer idVehiculo) { this.idVehiculo = idVehiculo; }
    public String getTipoClase() { return tipoClase; }
    public void setTipoClase(String tipoClase) { this.tipoClase = tipoClase; }
    public LocalDateTime getFechaHoraInicio() { return fechaHoraInicio; }
    public void setFechaHoraInicio(LocalDateTime fechaHoraInicio) { this.fechaHoraInicio = fechaHoraInicio; }
    public LocalDateTime getFechaHoraFin() { return fechaHoraFin; }
    public void setFechaHoraFin(LocalDateTime fechaHoraFin) { this.fechaHoraFin = fechaHoraFin; }
    public String getPinValidacion() { return pinValidacion; }
    public void setPinValidacion(String pinValidacion) { this.pinValidacion = pinValidacion; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    public LocalDateTime getHoraInicioReal() { return horaInicioReal; }
    public void setHoraInicioReal(LocalDateTime horaInicioReal) { this.horaInicioReal = horaInicioReal; }
    public LocalDateTime getHoraFinReal() { return horaFinReal; }
    public void setHoraFinReal(LocalDateTime horaFinReal) { this.horaFinReal = horaFinReal; }
}
