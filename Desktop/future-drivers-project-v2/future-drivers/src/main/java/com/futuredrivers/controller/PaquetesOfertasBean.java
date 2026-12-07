
package com.futuredrivers.controller;

import com.futuredrivers.dao.PaqueteOfertaDAO;
import com.futuredrivers.model.Oferta;
import com.futuredrivers.model.PaqueteCurso;

import jakarta.annotation.PostConstruct;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import java.io.Serializable;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

@Named
@ViewScoped
public class PaquetesOfertasBean implements Serializable {

    private static final long serialVersionUID = 1L;

    private static final Logger LOGGER =
            Logger.getLogger(PaquetesOfertasBean.class.getName());

    @Inject
    private PaqueteOfertaDAO paqueteOfertaDAO;

    // =====================================================
    // FORMULARIO
    // =====================================================

    private PaqueteCurso nuevoPaquete;
    private Oferta nuevaOferta;

    private boolean ofertaActiva;
    private String tipoDescuentoFormulario;

    private String fechaInicioOferta;
    private String fechaFinOferta;

    // =====================================================
    // CATÁLOGO
    // =====================================================

    private List<PaqueteCurso> paquetes = new ArrayList<>();
    private List<Oferta> ofertas = new ArrayList<>();

    // =====================================================
    // INICIALIZACIÓN
    // =====================================================

    @PostConstruct
    public void init() {
        prepararFormulario();
        cargarDatos();
    }

    private void prepararFormulario() {

        nuevoPaquete = new PaqueteCurso();

        nuevoPaquete.setCategoriaLicencia("A-I");

        nuevoPaquete.setModalidad(
                "Integral (Teoría + Circuito + Vía Pública)");

        nuevoPaquete.setEstado("Activo");
        nuevoPaquete.setEtiquetaComercial("");

        nuevoPaquete.setHorasTeoricas(10);
        nuevoPaquete.setHorasCircuito(8);
        nuevoPaquete.setHorasViaPublica(4);

        // Prácticas = circuito + vía pública.
        nuevoPaquete.setHorasPracticas(12);

        nuevoPaquete.setTipoTransmision(
                "Mecánico (Doble Comando)");

        nuevoPaquete.setIncluyeSimulador(
                "Sí (40 preguntas / 40 min)");

        nuevoPaquete.setIncluyeExamenMedico("No incluido");

        nuevoPaquete.setPrecioTotal(BigDecimal.ZERO);
        nuevoPaquete.setActivo(true);

        nuevaOferta = new Oferta();

        nuevaOferta.setTipoDescuento("PORCENTAJE");
        nuevaOferta.setValorDescuento(BigDecimal.ZERO);
        nuevaOferta.setActiva(true);

        ofertaActiva = false;
        tipoDescuentoFormulario = "PORCENTAJE";

        fechaInicioOferta = LocalDate.now().toString();
        fechaFinOferta = LocalDate.now().plusDays(30).toString();
    }

    // =====================================================
    // CARGAR DATOS
    // =====================================================

    public void cargarDatos() {

        try {

            paquetes = paqueteOfertaDAO.listarPaquetes();
            ofertas = paqueteOfertaDAO.listarOfertas();

            if (paquetes == null) {
                paquetes = new ArrayList<>();
            }

            if (ofertas == null) {
                ofertas = new ArrayList<>();
            }

        } catch (Exception e) {

            LOGGER.log(Level.SEVERE,
                    "Error al cargar paquetes y ofertas.", e);

            paquetes = new ArrayList<>();
            ofertas = new ArrayList<>();

            agregarMensaje(
                    FacesMessage.SEVERITY_ERROR,
                    "Error al cargar catálogo",
                    "No fue posible recuperar los paquetes y ofertas desde MySQL."
            );
        }
    }

    // =====================================================
    // GUARDAR PAQUETE Y OFERTA
    // =====================================================

    public void guardarPaqueteYOferta() {
        procesarRegistroPaquete();
    }

    private boolean procesarRegistroPaquete() {

        try {

            validarPaquete();

            Oferta ofertaGuardar = null;

            if (ofertaActiva) {

                validarOferta(nuevoPaquete.getPrecioTotal());

                ofertaGuardar = construirOferta();
            }

            // Calcular horas prácticas.
            int horasPracticas =
                    nuevoPaquete.getHorasCircuito()
                    + nuevoPaquete.getHorasViaPublica();

            nuevoPaquete.setHorasPracticas(horasPracticas);

            nuevoPaquete.setActivo(
                    "Activo".equalsIgnoreCase(nuevoPaquete.getEstado())
            );

            // El DAO registra ambos objetos en una transacción.
            paqueteOfertaDAO.registrarPaqueteYOferta(
                    nuevoPaquete,
                    ofertaGuardar
            );

            String nombreRegistrado = nuevoPaquete.getNombre();
            boolean seRegistroOferta = ofertaGuardar != null;

            prepararFormulario();
            cargarDatos();

            agregarMensaje(
                    FacesMessage.SEVERITY_INFO,
                    "Registro exitoso",
                    "El paquete " + nombreRegistrado
                    + (seRegistroOferta
                    ? " y su oferta fueron registrados correctamente."
                    : " fue registrado correctamente.")
            );

            return true;

        } catch (IllegalArgumentException e) {

            agregarMensaje(
                    FacesMessage.SEVERITY_WARN,
                    "Verifica los datos",
                    e.getMessage()
            );

            return false;

        } catch (Exception e) {

            LOGGER.log(Level.SEVERE,
                    "Error al registrar paquete y oferta.", e);

            agregarMensaje(
                    FacesMessage.SEVERITY_ERROR,
                    "Error de registro",
                    "No se pudo guardar el paquete y la oferta. "
                    + "Verifica la conexión con MySQL y la estructura de las tablas."
            );

            return false;
        }
    }

    // =====================================================
    // VALIDAR PAQUETE
    // =====================================================

    private void validarPaquete() {

        if (nuevoPaquete == null) {
            throw new IllegalArgumentException(
                    "No se encontraron los datos del paquete."
            );
        }

        if (estaVacio(nuevoPaquete.getCodigoPaquete())) {
            throw new IllegalArgumentException(
                    "Ingresa el código del paquete."
            );
        }

        if (nuevoPaquete.getCodigoPaquete().trim().length() > 20) {
            throw new IllegalArgumentException(
                    "El código del paquete no puede superar los 20 caracteres."
            );
        }

        if (estaVacio(nuevoPaquete.getNombre())) {
            throw new IllegalArgumentException(
                    "Ingresa el nombre comercial del paquete."
            );
        }

        if (nuevoPaquete.getNombre().trim().length() > 100) {
            throw new IllegalArgumentException(
                    "El nombre del paquete no puede superar los 100 caracteres."
            );
        }

        if (estaVacio(nuevoPaquete.getCategoriaLicencia())) {
            throw new IllegalArgumentException(
                    "Selecciona la categoría de licencia MTC."
            );
        }

        if (nuevoPaquete.getCategoriaLicencia().trim().length() > 20) {
            throw new IllegalArgumentException(
                    "La categoría de licencia no puede superar los 20 caracteres."
            );
        }

        if (estaVacio(nuevoPaquete.getModalidad())) {
            throw new IllegalArgumentException(
                    "Selecciona la modalidad de enseñanza."
            );
        }

        if (estaVacio(nuevoPaquete.getDescripcion())) {
            throw new IllegalArgumentException(
                    "Ingresa la descripción del paquete."
            );
        }

        validarHoras(nuevoPaquete.getHorasTeoricas(), "teóricas");
        validarHoras(nuevoPaquete.getHorasCircuito(), "de circuito");
        validarHoras(nuevoPaquete.getHorasViaPublica(), "de vía pública");

        if (nuevoPaquete.getTotalHoras() <= 0) {
            throw new IllegalArgumentException(
                    "El paquete debe incluir al menos una hora de formación."
            );
        }

        if (nuevoPaquete.getPrecioTotal() == null
                || nuevoPaquete.getPrecioTotal().compareTo(
                        BigDecimal.ZERO) <= 0) {

            throw new IllegalArgumentException(
                    "El precio regular debe ser mayor a S/ 0.00."
            );
        }

        if (estaVacio(nuevoPaquete.getEstado())) {
            throw new IllegalArgumentException(
                    "Selecciona el estado del paquete."
            );
        }

        if (nuevoPaquete.getEstado().trim().length() > 20) {
            throw new IllegalArgumentException(
                    "El estado no puede superar los 20 caracteres."
            );
        }

        if (estaVacio(nuevoPaquete.getTipoTransmision())) {
            throw new IllegalArgumentException(
                    "Selecciona el tipo de transmisión."
            );
        }

        if (nuevoPaquete.getTipoTransmision().length() > 80) {
            throw new IllegalArgumentException(
                    "El tipo de transmisión no puede superar los 80 caracteres."
            );
        }

        if (nuevoPaquete.getEtiquetaComercial() != null
                && nuevoPaquete.getEtiquetaComercial().length() > 50) {

            throw new IllegalArgumentException(
                    "La etiqueta comercial no puede superar los 50 caracteres."
            );
        }

        if (nuevoPaquete.getIncluyeSimulador() != null
                && nuevoPaquete.getIncluyeSimulador().length() > 100) {

            throw new IllegalArgumentException(
                    "El campo del simulador no puede superar los 100 caracteres."
            );
        }

        if (nuevoPaquete.getIncluyeExamenMedico() != null
                && nuevoPaquete.getIncluyeExamenMedico().length() > 100) {

            throw new IllegalArgumentException(
                    "El campo del examen médico no puede superar los 100 caracteres."
            );
        }
    }

    private void validarHoras(Integer horas, String tipo) {

        if (horas == null || horas < 0 || horas > 120) {
            throw new IllegalArgumentException(
                    "Las horas " + tipo + " deben estar entre 0 y 120."
            );
        }
    }

    // =====================================================
    // CONSTRUIR OFERTA PARA UN NUEVO PAQUETE
    // =====================================================

    private Oferta construirOferta() {

        Oferta oferta = new Oferta();

        oferta.setTitulo(nuevaOferta.getTitulo().trim());

        oferta.setDescripcion(
                nuevaOferta.getDescripcion() != null
                ? nuevaOferta.getDescripcion()
                : nuevoPaquete.getDescripcion()
        );

        oferta.setTipoDescuento(
                convertirTipoDescuento(tipoDescuentoFormulario)
        );

        oferta.setValorDescuento(
                nuevaOferta.getValorDescuento()
        );

        oferta.setFechaInicio(
                LocalDate.parse(fechaInicioOferta)
        );

        oferta.setFechaFin(
                LocalDate.parse(fechaFinOferta)
        );

        oferta.setCodigoCupon(
                normalizarCupon(nuevaOferta.getCodigoCupon())
        );

        oferta.setCuposDisponibles(
                nuevaOferta.getCuposDisponibles()
        );

        oferta.setCondiciones(
                nuevaOferta.getCondiciones()
        );

        oferta.setActiva(true);

        return oferta;
    }

    // =====================================================
    // VALIDAR OFERTA
    // =====================================================

    private void validarOferta(BigDecimal precioRegular) {

        if (nuevaOferta == null) {
            throw new IllegalArgumentException(
                    "No se encontraron los datos de la oferta."
            );
        }

        if (estaVacio(nuevaOferta.getTitulo())) {
            throw new IllegalArgumentException(
                    "Ingresa el nombre de la campaña promocional."
            );
        }

        if (nuevaOferta.getTitulo().trim().length() > 100) {
            throw new IllegalArgumentException(
                    "El título de la oferta no puede superar los 100 caracteres."
            );
        }

        if (precioRegular == null
                || precioRegular.compareTo(BigDecimal.ZERO) <= 0) {

            throw new IllegalArgumentException(
                    "El precio regular del paquete no es válido."
            );
        }

        BigDecimal valor = nuevaOferta.getValorDescuento();

        if (valor == null || valor.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "El valor de la oferta debe ser mayor a cero."
            );
        }

        if (tipoDescuentoFormulario == null) {
            throw new IllegalArgumentException(
                    "Selecciona un tipo de descuento válido."
            );
        }

        String tipo = tipoDescuentoFormulario.trim().toUpperCase();

        switch (tipo) {

            case "PORCENTAJE":

                if (valor.compareTo(new BigDecimal("100")) > 0) {
                    throw new IllegalArgumentException(
                            "El descuento porcentual no puede superar el 100%."
                    );
                }

                break;

            case "MONTO":
            case "MONTO_FIJO":

                if (valor.compareTo(precioRegular) >= 0) {
                    throw new IllegalArgumentException(
                            "El descuento fijo debe ser menor al precio regular."
                    );
                }

                break;

            case "PRECIO_PROMO":

                if (valor.compareTo(precioRegular) > 0) {
                    throw new IllegalArgumentException(
                            "El precio promocional no puede superar el precio regular."
                    );
                }

                break;

            default:

                throw new IllegalArgumentException(
                        "Selecciona un tipo de descuento válido."
                );
        }

        if (estaVacio(fechaInicioOferta)
                || estaVacio(fechaFinOferta)) {

            throw new IllegalArgumentException(
                    "Completa las fechas de vigencia de la oferta."
            );
        }

        LocalDate inicio;
        LocalDate fin;

        try {

            inicio = LocalDate.parse(fechaInicioOferta);
            fin = LocalDate.parse(fechaFinOferta);

        } catch (DateTimeParseException e) {

            throw new IllegalArgumentException(
                    "Las fechas de la oferta no son válidas."
            );
        }

        if (fin.isBefore(inicio)) {
            throw new IllegalArgumentException(
                    "La fecha de fin no puede ser anterior a la fecha de inicio."
            );
        }

        Integer cupos = nuevaOferta.getCuposDisponibles();

        if (cupos != null && (cupos < 0 || cupos > 500)) {
            throw new IllegalArgumentException(
                    "Los cupos deben estar entre 0 y 500."
            );
        }

        String cupon = nuevaOferta.getCodigoCupon();

        if (cupon != null && cupon.trim().length() > 20) {
            throw new IllegalArgumentException(
                    "El código del cupón no puede superar los 20 caracteres."
            );
        }
    }

    // =====================================================
    // GUARDAR PAQUETE SIN OFERTA
    // =====================================================

    public void guardarPaquete() {

        boolean estadoAnterior = ofertaActiva;

        ofertaActiva = false;

        boolean guardado = procesarRegistroPaquete();

        // Si falla, se conserva la selección anterior.
        if (!guardado) {
            ofertaActiva = estadoAnterior;
        }
    }

    // =====================================================
    // GUARDAR OFERTA PARA UN PAQUETE EXISTENTE
    // =====================================================

    public void guardarOferta() {

        try {

            if (nuevaOferta == null
                    || nuevaOferta.getIdPaquete() == null
                    || nuevaOferta.getIdPaquete() <= 0) {

                throw new IllegalArgumentException(
                        "Selecciona un paquete para asociar la oferta."
                );
            }

            // Buscar el paquete seleccionado en el catálogo.
            PaqueteCurso paqueteSeleccionado = buscarPaquete(
                    nuevaOferta.getIdPaquete()
            );

            if (paqueteSeleccionado == null) {
                throw new IllegalArgumentException(
                        "El paquete seleccionado no existe en el catálogo. "
                        + "Actualiza la lista e inténtalo nuevamente."
                );
            }

            // Validar la oferta contra el precio del paquete seleccionado,
            // no contra el precio del formulario de nuevo paquete.
            validarOferta(paqueteSeleccionado.getPrecioTotal());

            nuevaOferta.setFechaInicio(
                    LocalDate.parse(fechaInicioOferta)
            );

            nuevaOferta.setFechaFin(
                    LocalDate.parse(fechaFinOferta)
            );

            nuevaOferta.setTipoDescuento(
                    convertirTipoDescuento(tipoDescuentoFormulario)
            );

            nuevaOferta.setCodigoCupon(
                    normalizarCupon(nuevaOferta.getCodigoCupon())
            );

            nuevaOferta.setActiva(true);

            paqueteOfertaDAO.registrarOferta(nuevaOferta);

            nuevaOferta = new Oferta();
            nuevaOferta.setTipoDescuento("PORCENTAJE");
            nuevaOferta.setValorDescuento(BigDecimal.ZERO);
            nuevaOferta.setActiva(true);

            tipoDescuentoFormulario = "PORCENTAJE";

            fechaInicioOferta = LocalDate.now().toString();
            fechaFinOferta = LocalDate.now().plusDays(30).toString();

            cargarDatos();

            agregarMensaje(
                    FacesMessage.SEVERITY_INFO,
                    "Oferta registrada",
                    "La promoción fue registrada correctamente."
            );

        } catch (IllegalArgumentException e) {

            agregarMensaje(
                    FacesMessage.SEVERITY_WARN,
                    "Verifica los datos",
                    e.getMessage()
            );

        } catch (Exception e) {

            LOGGER.log(Level.SEVERE,
                    "Error al registrar oferta.", e);

            agregarMensaje(
                    FacesMessage.SEVERITY_ERROR,
                    "Error al registrar oferta",
                    "No se pudo guardar la promoción en MySQL."
            );
        }
    }

    private PaqueteCurso buscarPaquete(Integer idPaquete) {

        if (paquetes == null || idPaquete == null) {
            return null;
        }

        for (PaqueteCurso paquete : paquetes) {

            if (paquete != null
                    && paquete.getIdPaquete() != null
                    && paquete.getIdPaquete().equals(idPaquete)) {

                return paquete;
            }
        }

        return null;
    }

    // =====================================================
    // CONVERTIR TIPO DE DESCUENTO
    // =====================================================

    private String convertirTipoDescuento(String tipo) {

        if (tipo == null) {
            throw new IllegalArgumentException(
                    "Selecciona un tipo de descuento."
            );
        }

        String normalizado = tipo.trim().toUpperCase();

        if ("MONTO".equals(normalizado)
                || "MONTO_FIJO".equals(normalizado)) {

            return "MONTO_FIJO";
        }

        if ("PORCENTAJE".equals(normalizado)
                || "PRECIO_PROMO".equals(normalizado)) {

            return normalizado;
        }

        throw new IllegalArgumentException(
                "El tipo de descuento seleccionado no es válido."
        );
    }

    private String normalizarCupon(String cupon) {

        if (cupon == null || cupon.isBlank()) {
            return null;
        }

        return cupon.trim().toUpperCase();
    }

    private boolean estaVacio(String valor) {
        return valor == null || valor.isBlank();
    }

    // =====================================================
    // CALCULAR PRECIO FINAL
    // =====================================================

    public BigDecimal getPrecioFinal() {

        if (nuevoPaquete == null
                || nuevoPaquete.getPrecioTotal() == null) {

            return BigDecimal.ZERO;
        }

        BigDecimal regular = nuevoPaquete.getPrecioTotal();

        if (!ofertaActiva
                || nuevaOferta == null
                || nuevaOferta.getValorDescuento() == null) {

            return regular;
        }

        BigDecimal valor = nuevaOferta.getValorDescuento();

        if (valor.compareTo(BigDecimal.ZERO) < 0) {
            return regular;
        }

        String tipo = tipoDescuentoFormulario == null
                ? ""
                : tipoDescuentoFormulario.trim().toUpperCase();

        switch (tipo) {

            case "PORCENTAJE":

                if (valor.compareTo(new BigDecimal("100")) > 0) {
                    return regular;
                }

                return regular.subtract(
                        regular.multiply(valor)
                                .divide(
                                        new BigDecimal("100"),
                                        2,
                                        RoundingMode.HALF_UP
                                )
                );

            case "MONTO":
            case "MONTO_FIJO":

                return regular.subtract(valor)
                        .max(BigDecimal.ZERO);

            case "PRECIO_PROMO":

                return valor.min(regular);

            default:

                return regular;
        }
    }

    // =====================================================
    // CALCULAR AHORRO
    // =====================================================

    public BigDecimal getAhorro() {

        if (nuevoPaquete == null
                || nuevoPaquete.getPrecioTotal() == null) {

            return BigDecimal.ZERO;
        }

        return nuevoPaquete.getPrecioTotal()
                .subtract(getPrecioFinal())
                .max(BigDecimal.ZERO);
    }

    // =====================================================
    // PORCENTAJE DE AHORRO
    // =====================================================

    public BigDecimal getPorcentajeAhorro() {

        if (nuevoPaquete == null
                || nuevoPaquete.getPrecioTotal() == null
                || nuevoPaquete.getPrecioTotal().compareTo(
                        BigDecimal.ZERO) <= 0) {

            return BigDecimal.ZERO;
        }

        return getAhorro()
                .multiply(new BigDecimal("100"))
                .divide(
                        nuevoPaquete.getPrecioTotal(),
                        0,
                        RoundingMode.HALF_UP
                );
    }

    // =====================================================
    // TOTAL DE HORAS
    // =====================================================

    public Integer getTotalHoras() {

        if (nuevoPaquete == null) {
            return 0;
        }

        return nuevoPaquete.getTotalHoras();
    }

    // =====================================================
    // LIMPIAR FORMULARIO
    // =====================================================

    public void limpiarFormulario() {
        prepararFormulario();
    }

    // =====================================================
    // MENSAJES JSF
    // =====================================================

    private void agregarMensaje(
            FacesMessage.Severity severidad,
            String titulo,
            String detalle) {

        FacesContext.getCurrentInstance().addMessage(
                null,
                new FacesMessage(severidad, titulo, detalle)
        );
    }

    // =====================================================
    // GETTERS Y SETTERS
    // =====================================================

    public PaqueteCurso getNuevoPaquete() {
        return nuevoPaquete;
    }

    public void setNuevoPaquete(PaqueteCurso nuevoPaquete) {
        this.nuevoPaquete = nuevoPaquete;
    }

    public Oferta getNuevaOferta() {
        return nuevaOferta;
    }

    public void setNuevaOferta(Oferta nuevaOferta) {
        this.nuevaOferta = nuevaOferta;
    }

    public boolean isOfertaActiva() {
        return ofertaActiva;
    }

    public void setOfertaActiva(boolean ofertaActiva) {
        this.ofertaActiva = ofertaActiva;
    }

    public String getTipoDescuentoFormulario() {
        return tipoDescuentoFormulario;
    }

    public void setTipoDescuentoFormulario(
            String tipoDescuentoFormulario) {

        this.tipoDescuentoFormulario = tipoDescuentoFormulario;
    }

    public String getFechaInicioOferta() {
        return fechaInicioOferta;
    }

    public void setFechaInicioOferta(String fechaInicioOferta) {
        this.fechaInicioOferta = fechaInicioOferta;
    }

    public String getFechaFinOferta() {
        return fechaFinOferta;
    }

    public void setFechaFinOferta(String fechaFinOferta) {
        this.fechaFinOferta = fechaFinOferta;
    }

    public List<PaqueteCurso> getPaquetes() {
        return paquetes;
    }

    public void setPaquetes(List<PaqueteCurso> paquetes) {
        this.paquetes = paquetes;
    }

    public List<Oferta> getOfertas() {
        return ofertas;
    }

    public void setOfertas(List<Oferta> ofertas) {
        this.ofertas = ofertas;
    }
}
