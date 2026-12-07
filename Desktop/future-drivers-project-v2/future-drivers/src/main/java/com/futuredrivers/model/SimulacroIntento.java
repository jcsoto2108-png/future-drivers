package com.futuredrivers.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class SimulacroIntento {
    private Long idIntento;
    private Long idAlumno;
    private String categoriaEvaluada;
    private Integer totalPreguntas;
    private Integer respuestasCorrectas;
    private BigDecimal puntajeObtenido;
    private Boolean aprobado;
    private Integer duracionSegundos;
    private LocalDateTime fechaIntento;

    public Long getIdIntento() { return idIntento; }
    public void setIdIntento(Long idIntento) { this.idIntento = idIntento; }
    public Long getIdAlumno() { return idAlumno; }
    public void setIdAlumno(Long idAlumno) { this.idAlumno = idAlumno; }
    public String getCategoriaEvaluada() { return categoriaEvaluada; }
    public void setCategoriaEvaluada(String categoriaEvaluada) { this.categoriaEvaluada = categoriaEvaluada; }
    public Integer getTotalPreguntas() { return totalPreguntas; }
    public void setTotalPreguntas(Integer totalPreguntas) { this.totalPreguntas = totalPreguntas; }
    public Integer getRespuestasCorrectas() { return respuestasCorrectas; }
    public void setRespuestasCorrectas(Integer respuestasCorrectas) { this.respuestasCorrectas = respuestasCorrectas; }
    public BigDecimal getPuntajeObtenido() { return puntajeObtenido; }
    public void setPuntajeObtenido(BigDecimal puntajeObtenido) { this.puntajeObtenido = puntajeObtenido; }
    public Boolean getAprobado() { return aprobado; }
    public void setAprobado(Boolean aprobado) { this.aprobado = aprobado; }
    public Integer getDuracionSegundos() { return duracionSegundos; }
    public void setDuracionSegundos(Integer duracionSegundos) { this.duracionSegundos = duracionSegundos; }
    public LocalDateTime getFechaIntento() { return fechaIntento; }
    public void setFechaIntento(LocalDateTime fechaIntento) { this.fechaIntento = fechaIntento; }
}
