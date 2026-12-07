package com.futuredrivers.model;

import java.io.Serializable;
import java.math.BigDecimal;

public class PaqueteCurso implements Serializable {

    private static final long serialVersionUID = 1L;

    private Integer idPaquete;

    // Datos comerciales
    private String codigoPaquete;
    private String nombre;
    private String categoriaLicencia;
    private String modalidad;
    private String estado;
    private String etiquetaComercial;
    private String descripcion;

    // Carga horaria
    private Integer horasTeoricas = 0;
    private Integer horasCircuito = 0;
    private Integer horasViaPublica = 0;
    private Integer horasPracticas = 0;

    // Características
    private String tipoTransmision;
    private String incluyeSimulador;
    private String incluyeExamenMedico;

    // Precio
    private BigDecimal precioTotal = BigDecimal.ZERO;

    // Estado compatible con la estructura anterior
    private Boolean activo = true;

    public Integer getIdPaquete() {
        return idPaquete;
    }

    public void setIdPaquete(Integer idPaquete) {
        this.idPaquete = idPaquete;
    }

    public String getCodigoPaquete() {
        return codigoPaquete;
    }

    public void setCodigoPaquete(String codigoPaquete) {
        this.codigoPaquete = codigoPaquete;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getCategoriaLicencia() {
        return categoriaLicencia;
    }

    public void setCategoriaLicencia(String categoriaLicencia) {
        this.categoriaLicencia = categoriaLicencia;
    }

    public String getModalidad() {
        return modalidad;
    }

    public void setModalidad(String modalidad) {
        this.modalidad = modalidad;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
        this.activo = "Activo".equalsIgnoreCase(estado);
    }

    public String getEtiquetaComercial() {
        return etiquetaComercial;
    }

    public void setEtiquetaComercial(String etiquetaComercial) {
        this.etiquetaComercial = etiquetaComercial;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public Integer getHorasTeoricas() {
        return horasTeoricas;
    }

    public void setHorasTeoricas(Integer horasTeoricas) {
        this.horasTeoricas = horasTeoricas;
    }

    public Integer getHorasCircuito() {
        return horasCircuito;
    }

    public void setHorasCircuito(Integer horasCircuito) {
        this.horasCircuito = horasCircuito;
    }

    public Integer getHorasViaPublica() {
        return horasViaPublica;
    }

    public void setHorasViaPublica(Integer horasViaPublica) {
        this.horasViaPublica = horasViaPublica;
    }

    public Integer getHorasPracticas() {
        return horasPracticas;
    }

    public void setHorasPracticas(Integer horasPracticas) {
        this.horasPracticas = horasPracticas;
    }

    public Integer getTotalHoras() {
        return valor(horasTeoricas)
                + valor(horasCircuito)
                + valor(horasViaPublica);
    }

    public String getTipoTransmision() {
        return tipoTransmision;
    }

    public void setTipoTransmision(String tipoTransmision) {
        this.tipoTransmision = tipoTransmision;
    }

    public String getIncluyeSimulador() {
        return incluyeSimulador;
    }

    public void setIncluyeSimulador(String incluyeSimulador) {
        this.incluyeSimulador = incluyeSimulador;
    }

    public String getIncluyeExamenMedico() {
        return incluyeExamenMedico;
    }

    public void setIncluyeExamenMedico(String incluyeExamenMedico) {
        this.incluyeExamenMedico = incluyeExamenMedico;
    }

    public BigDecimal getPrecioTotal() {
        return precioTotal;
    }

    public void setPrecioTotal(BigDecimal precioTotal) {
        this.precioTotal = precioTotal;
    }

    public Boolean getActivo() {
        return activo;
    }

    public void setActivo(Boolean activo) {
        this.activo = activo;

        if (activo != null) {
            this.estado = activo ? "Activo" : "Inactivo";
        }
    }

    private int valor(Integer numero) {
        return numero != null ? numero : 0;
    }
}
