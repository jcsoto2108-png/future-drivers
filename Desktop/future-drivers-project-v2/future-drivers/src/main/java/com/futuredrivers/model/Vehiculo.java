package com.futuredrivers.model;

import java.time.LocalDate;

public class Vehiculo {

    private Integer idVehiculo;

    private String placa;
    private String marca;
    private String modelo;
    private Integer anio;

    private String color;
    private String tipoVehiculo;
    private String numeroVin;
    private String observaciones;

    private String categoriaRequerida;
    private String tipoTransmision;

    private LocalDate vencimientoSoat;
    private LocalDate vencimientoRevTecnica;

    private String estado;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public Vehiculo() {
    }

    // ==========================================
    // ID VEHÍCULO
    // ==========================================

    public Integer getIdVehiculo() {
        return idVehiculo;
    }

    public void setIdVehiculo(Integer idVehiculo) {
        this.idVehiculo = idVehiculo;
    }

    // ==========================================
    // PLACA
    // ==========================================

    public String getPlaca() {
        return placa;
    }

    public void setPlaca(String placa) {
        this.placa = placa;
    }

    // ==========================================
    // MARCA
    // ==========================================

    public String getMarca() {
        return marca;
    }

    public void setMarca(String marca) {
        this.marca = marca;
    }

    // ==========================================
    // MODELO
    // ==========================================

    public String getModelo() {
        return modelo;
    }

    public void setModelo(String modelo) {
        this.modelo = modelo;
    }

    // ==========================================
    // AÑO
    // ==========================================

    public Integer getAnio() {
        return anio;
    }

    public void setAnio(Integer anio) {
        this.anio = anio;
    }

    // ==========================================
    // COLOR
    // ==========================================

    public String getColor() {
        return color;
    }

    public void setColor(String color) {
        this.color = color;
    }

    // ==========================================
    // TIPO DE VEHÍCULO
    // ==========================================

    public String getTipoVehiculo() {
        return tipoVehiculo;
    }

    public void setTipoVehiculo(String tipoVehiculo) {
        this.tipoVehiculo = tipoVehiculo;
    }

    // ==========================================
    // NÚMERO VIN / CHASIS (OPCIONAL)
    // ==========================================

    public String getNumeroVin() {
        return numeroVin;
    }

    public void setNumeroVin(String numeroVin) {
        this.numeroVin = numeroVin;
    }

    // ==========================================
    // OBSERVACIONES (OPCIONAL)
    // ==========================================

    public String getObservaciones() {
        return observaciones;
    }

    public void setObservaciones(String observaciones) {
        this.observaciones = observaciones;
    }

    // ==========================================
    // CATEGORÍA REQUERIDA
    // ==========================================

    public String getCategoriaRequerida() {
        return categoriaRequerida;
    }

    public void setCategoriaRequerida(String categoriaRequerida) {
        this.categoriaRequerida = categoriaRequerida;
    }

    // ==========================================
    // TIPO DE TRANSMISIÓN
    // ==========================================

    public String getTipoTransmision() {
        return tipoTransmision;
    }

    public void setTipoTransmision(String tipoTransmision) {
        this.tipoTransmision = tipoTransmision;
    }

    // ==========================================
    // VENCIMIENTO SOAT
    // ==========================================

    public LocalDate getVencimientoSoat() {
        return vencimientoSoat;
    }

    public void setVencimientoSoat(LocalDate vencimientoSoat) {
        this.vencimientoSoat = vencimientoSoat;
    }

    // ==========================================
    // VENCIMIENTO REVISIÓN TÉCNICA
    // ==========================================

    public LocalDate getVencimientoRevTecnica() {
        return vencimientoRevTecnica;
    }

    public void setVencimientoRevTecnica(LocalDate vencimientoRevTecnica) {
        this.vencimientoRevTecnica = vencimientoRevTecnica;
    }

    // ==========================================
    // ESTADO
    // ==========================================

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }
}
