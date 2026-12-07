package com.futuredrivers.controller;

import com.futuredrivers.dao.PagoDAO;
import com.futuredrivers.dao.PagoDAO.MatriculaCuentaDTO;
import com.futuredrivers.dao.PagoDAO.PagoDetalleDTO;
import com.futuredrivers.model.Pago;
import com.futuredrivers.service.CajaService;
import jakarta.annotation.PostConstruct;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Named
@ViewScoped
public class PagosBean implements Serializable {

    @Inject
    private PagoDAO pagoDAO;

    @Inject
    private CajaService cajaService;

    @Inject
    private SesionBean sesionBean;

    private Long idMatriculaSeleccionada;
    private BigDecimal montoPago = BigDecimal.ZERO;
    private String metodoPago = "EFECTIVO";
    private String tipoComprobante = "BOLETA";
    private String numeroComprobante;
    private BigDecimal cajaDia = BigDecimal.ZERO;
    private List<MatriculaCuentaDTO> cuentas = new ArrayList<>();
    private List<PagoDetalleDTO> historialPagos = new ArrayList<>();

    @PostConstruct
    public void init() {
        prepararComprobanteSugerido();
        cargarDatos();
    }

    public void prepararComprobanteSugerido() {
        this.numeroComprobante = cajaService.generarNumeroComprobante(tipoComprobante);
    }

    public void cargarDatos() {
        Long filtroAlumno = sesionBean.isEsAlumno() ? sesionBean.getIdUsuario() : null;
        try {
            cuentas = pagoDAO.listarCuentas(filtroAlumno);
            historialPagos = pagoDAO.listarPagos(filtroAlumno);
            cajaDia = pagoDAO.obtenerCajaDelDia();
            if (!cuentas.isEmpty() && idMatriculaSeleccionada == null) {
                idMatriculaSeleccionada = cuentas.get(0).idMatricula();
                montoPago = cuentas.get(0).saldoPendiente();
            }
        } catch (Exception e) {
            cuentas = new ArrayList<>();
            historialPagos = new ArrayList<>();
            cajaDia = BigDecimal.ZERO;
        }
    }

    public void registrarPago() {
        try {
            Long idRecepcionista = sesionBean.getIdUsuario() != null ? sesionBean.getIdUsuario() : 1L;
            Pago pago = new Pago();
            pago.setIdMatricula(idMatriculaSeleccionada);
            pago.setIdRecepcionista(idRecepcionista);
            pago.setMonto(montoPago);
            pago.setMetodoPago(metodoPago);
            pago.setTipoComprobante(tipoComprobante);
            pago.setNumeroComprobante(numeroComprobante);
            cajaService.procesarPago(pago);
            prepararComprobanteSugerido();
            cargarDatos();
            FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_INFO, "Pago registrado",
                    "Comprobante " + pago.getNumeroComprobante() + " emitido correctamente."));
        } catch (Exception e) {
            FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error al registrar pago", e.getMessage()));
        }
    }

    public Long getIdMatriculaSeleccionada() { return idMatriculaSeleccionada; }
    public void setIdMatriculaSeleccionada(Long idMatriculaSeleccionada) { this.idMatriculaSeleccionada = idMatriculaSeleccionada; }
    public BigDecimal getMontoPago() { return montoPago; }
    public void setMontoPago(BigDecimal montoPago) { this.montoPago = montoPago; }
    public String getMetodoPago() { return metodoPago; }
    public void setMetodoPago(String metodoPago) { this.metodoPago = metodoPago; }
    public String getTipoComprobante() { return tipoComprobante; }
    public void setTipoComprobante(String tipoComprobante) { this.tipoComprobante = tipoComprobante; }
    public String getNumeroComprobante() { return numeroComprobante; }
    public void setNumeroComprobante(String numeroComprobante) { this.numeroComprobante = numeroComprobante; }
    public BigDecimal getCajaDia() { return cajaDia; }
    public List<MatriculaCuentaDTO> getCuentas() { return cuentas; }
    public List<PagoDetalleDTO> getHistorialPagos() { return historialPagos; }
}
