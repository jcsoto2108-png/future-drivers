package com.futuredrivers.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Pago {
    private Long idPago;
    private Long idMatricula;
    private Long idRecepcionista;
    private BigDecimal monto;
    private String metodoPago;
    private String tipoComprobante;
    private String numeroComprobante;
    private LocalDateTime fechaPago;

    public Long getIdPago() { return idPago; }
    public void setIdPago(Long idPago) { this.idPago = idPago; }
    public Long getIdMatricula() { return idMatricula; }
    public void setIdMatricula(Long idMatricula) { this.idMatricula = idMatricula; }
    public Long getIdRecepcionista() { return idRecepcionista; }
    public void setIdRecepcionista(Long idRecepcionista) { this.idRecepcionista = idRecepcionista; }
    public BigDecimal getMonto() { return monto; }
    public void setMonto(BigDecimal monto) { this.monto = monto; }
    public String getMetodoPago() { return metodoPago; }
    public void setMetodoPago(String metodoPago) { this.metodoPago = metodoPago; }
    public String getTipoComprobante() { return tipoComprobante; }
    public void setTipoComprobante(String tipoComprobante) { this.tipoComprobante = tipoComprobante; }
    public String getNumeroComprobante() { return numeroComprobante; }
    public void setNumeroComprobante(String numeroComprobante) { this.numeroComprobante = numeroComprobante; }
    public LocalDateTime getFechaPago() { return fechaPago; }
    public void setFechaPago(LocalDateTime fechaPago) { this.fechaPago = fechaPago; }
}
