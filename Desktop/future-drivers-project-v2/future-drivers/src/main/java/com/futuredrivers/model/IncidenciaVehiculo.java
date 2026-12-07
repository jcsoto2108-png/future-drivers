package com.futuredrivers.model;

import java.time.LocalDateTime;

public class IncidenciaVehiculo {
    private Long idIncidencia;
    private Integer idVehiculo;
    private Long idInstructor;
    private String descripcion;
    private String nivelCombustible;
    private Boolean resuelta;
    private LocalDateTime reportadoEn;

    public Long getIdIncidencia() { return idIncidencia; }
    public void setIdIncidencia(Long idIncidencia) { this.idIncidencia = idIncidencia; }
    public Integer getIdVehiculo() { return idVehiculo; }
    public void setIdVehiculo(Integer idVehiculo) { this.idVehiculo = idVehiculo; }
    public Long getIdInstructor() { return idInstructor; }
    public void setIdInstructor(Long idInstructor) { this.idInstructor = idInstructor; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public String getNivelCombustible() { return nivelCombustible; }
    public void setNivelCombustible(String nivelCombustible) { this.nivelCombustible = nivelCombustible; }
    public Boolean getResuelta() { return resuelta; }
    public void setResuelta(Boolean resuelta) { this.resuelta = resuelta; }
    public LocalDateTime getReportadoEn() { return reportadoEn; }
    public void setReportadoEn(LocalDateTime reportadoEn) { this.reportadoEn = reportadoEn; }
}
