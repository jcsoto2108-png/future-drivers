package com.futuredrivers.dto;

import java.io.Serializable;
import java.math.BigDecimal;

public class DashboardKpiDTO implements Serializable {

    private long totalAlumnos;
    private long matriculasMes;
    private long instructoresActivos;
    private long vehiculosDisponibles;
    private long clasesProgramadasHoy;
    private BigDecimal ingresosMes = BigDecimal.ZERO;

    public DashboardKpiDTO() {
    }

    public DashboardKpiDTO(long totalAlumnos, long matriculasMes, long instructoresActivos, long vehiculosDisponibles) {
        this.totalAlumnos = totalAlumnos;
        this.matriculasMes = matriculasMes;
        this.instructoresActivos = instructoresActivos;
        this.vehiculosDisponibles = vehiculosDisponibles;
    }

    public long getTotalAlumnos() {
        return totalAlumnos;
    }

    public void setTotalAlumnos(long totalAlumnos) {
        this.totalAlumnos = totalAlumnos;
    }

    public long getMatriculasMes() {
        return matriculasMes;
    }

    public void setMatriculasMes(long matriculasMes) {
        this.matriculasMes = matriculasMes;
    }

    public long getInstructoresActivos() {
        return instructoresActivos;
    }

    public void setInstructoresActivos(long instructoresActivos) {
        this.instructoresActivos = instructoresActivos;
    }

    public long getVehiculosDisponibles() {
        return vehiculosDisponibles;
    }

    public void setVehiculosDisponibles(long vehiculosDisponibles) {
        this.vehiculosDisponibles = vehiculosDisponibles;
    }

    public long getClasesProgramadasHoy() {
        return clasesProgramadasHoy;
    }

    public void setClasesProgramadasHoy(long clasesProgramadasHoy) {
        this.clasesProgramadasHoy = clasesProgramadasHoy;
    }

    public BigDecimal getIngresosMes() {
        return ingresosMes;
    }

    public void setIngresosMes(BigDecimal ingresosMes) {
        this.ingresosMes = ingresosMes != null ? ingresosMes : BigDecimal.ZERO;
    }
}