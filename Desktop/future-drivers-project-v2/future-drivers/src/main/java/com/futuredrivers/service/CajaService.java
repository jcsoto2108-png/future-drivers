package com.futuredrivers.service;

import com.futuredrivers.dao.PagoDAO;
import com.futuredrivers.model.Pago;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ThreadLocalRandom;

@ApplicationScoped
public class CajaService {

    @Inject
    private PagoDAO pagoDAO;

    public String generarNumeroComprobante(String tipoComprobante) {
        String serie = "FACTURA".equalsIgnoreCase(tipoComprobante) ? "F001-" : "B001-";
        String fecha = LocalDate.now().format(DateTimeFormatter.ofPattern("yyMMdd"));
        int correlativo = ThreadLocalRandom.current().nextInt(100, 999);
        return serie + fecha + "-" + correlativo;
    }

    public void procesarPago(Pago pago) throws Exception {
        if (pago.getIdMatricula() == null) throw new IllegalArgumentException("Debe seleccionar una matrícula.");
        if (pago.getMonto() == null || pago.getMonto().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("El monto del pago debe ser mayor a S/ 0.00.");
        }
        if (pago.getNumeroComprobante() == null || pago.getNumeroComprobante().isBlank()) {
            pago.setNumeroComprobante(generarNumeroComprobante(pago.getTipoComprobante()));
        }
        pagoDAO.registrarPagoYActualizarMatricula(pago);
    }
}
