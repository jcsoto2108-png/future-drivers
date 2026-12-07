
package com.futuredrivers.controller;

import com.futuredrivers.dao.VehiculoDAO;
import com.futuredrivers.model.Vehiculo;

import jakarta.annotation.PostConstruct;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

@Named("vehiculosBean")
@ViewScoped
public class VehiculosBean implements Serializable {

    private static final long serialVersionUID = 1L;

    private static final Logger LOGGER =
            Logger.getLogger(VehiculosBean.class.getName());

    @Inject
    private VehiculoDAO vehiculoDAO;

    // ==========================================
    // DATOS DEL FORMULARIO
    // ==========================================

    private Vehiculo nuevoVehiculo;

    private String fechaSoatTexto;
    private String fechaRevTexto;

    // ==========================================
    // LISTAS DE VEHÍCULOS
    // ==========================================

    // Todos los vehículos registrados
    private List<Vehiculo> flota = new ArrayList<>();

    // Vehículos disponibles y con documentos vigentes
    private List<Vehiculo> disponibles = new ArrayList<>();

    // ==========================================
    // INICIALIZACIÓN
    // ==========================================

    @PostConstruct
    public void init() {
        inicializarVehiculo();
        cargarListas();
    }

    private void inicializarVehiculo() {

        nuevoVehiculo = new Vehiculo();

        nuevoVehiculo.setTipoVehiculo("MOTOCICLETA");
        nuevoVehiculo.setTipoTransmision("MECANICO");
        nuevoVehiculo.setCategoriaRequerida("A-I");
        nuevoVehiculo.setEstado("DISPONIBLE");

        fechaSoatTexto = "";
        fechaRevTexto = "";
    }

    // ==========================================
    // CARGAR LISTAS DE VEHÍCULOS
    // ==========================================

    public void cargarListas() {

        try {

            // CARGAR TODOS LOS VEHÍCULOS
            List<Vehiculo> listaFlota = vehiculoDAO.listarTodos();

            flota = listaFlota != null
                    ? listaFlota
                    : new ArrayList<>();

            // CARGAR SOLAMENTE LOS DISPONIBLES Y VIGENTES
            List<Vehiculo> listaDisponibles =
                    vehiculoDAO.listarDisponiblesVigentes();

            disponibles = listaDisponibles != null
                    ? listaDisponibles
                    : new ArrayList<>();

            LOGGER.info(
                    "Listas actualizadas. Total: "
                    + flota.size()
                    + " | Disponibles: "
                    + disponibles.size()
            );

        } catch (Exception e) {

            LOGGER.log(
                    Level.SEVERE,
                    "Error al cargar la lista de vehículos",
                    e
            );

            flota = new ArrayList<>();
            disponibles = new ArrayList<>();

            agregarMensaje(
                    FacesMessage.SEVERITY_ERROR,
                    "Error al cargar vehículos",
                    "No se pudo recuperar la información de la flota."
            );
        }
    }

    // ==========================================
    // REGISTRAR VEHÍCULO
    // ==========================================

    public void registrarVehiculo() {

        try {

            validarVehiculo();

            // NORMALIZAR PLACA
            nuevoVehiculo.setPlaca(
                    nuevoVehiculo.getPlaca().trim().toUpperCase()
            );

            // NORMALIZAR MARCA
            nuevoVehiculo.setMarca(
                    nuevoVehiculo.getMarca().trim()
            );

            // NORMALIZAR MODELO
            nuevoVehiculo.setModelo(
                    nuevoVehiculo.getModelo().trim()
            );

            // NORMALIZAR COLOR
            nuevoVehiculo.setColor(
                    nuevoVehiculo.getColor().trim()
            );

            // VIN OPCIONAL
            if (nuevoVehiculo.getNumeroVin() != null) {

                String vin = nuevoVehiculo.getNumeroVin().trim();

                nuevoVehiculo.setNumeroVin(
                        vin.isEmpty() ? null : vin.toUpperCase()
                );
            }

            // OBSERVACIONES OPCIONALES
            if (nuevoVehiculo.getObservaciones() != null) {

                String observaciones =
                        nuevoVehiculo.getObservaciones().trim();

                nuevoVehiculo.setObservaciones(
                        observaciones.isEmpty() ? null : observaciones
                );
            }

            // NORMALIZAR TIPO DE VEHÍCULO
            nuevoVehiculo.setTipoVehiculo(
                    nuevoVehiculo.getTipoVehiculo().trim().toUpperCase()
            );

            // NORMALIZAR TRANSMISIÓN
            nuevoVehiculo.setTipoTransmision(
                    nuevoVehiculo.getTipoTransmision().trim().toUpperCase()
            );

            // NORMALIZAR CATEGORÍA
            nuevoVehiculo.setCategoriaRequerida(
                    nuevoVehiculo.getCategoriaRequerida().trim()
            );

            // NORMALIZAR ESTADO
            nuevoVehiculo.setEstado(
                    nuevoVehiculo.getEstado().trim().toUpperCase()
            );

            // CONVERTIR FECHA SOAT
            nuevoVehiculo.setVencimientoSoat(
                    LocalDate.parse(fechaSoatTexto.trim())
            );

            // CONVERTIR FECHA REVISIÓN TÉCNICA
            nuevoVehiculo.setVencimientoRevTecnica(
                    LocalDate.parse(fechaRevTexto.trim())
            );

            // GUARDAR EN BASE DE DATOS
            vehiculoDAO.registrar(nuevoVehiculo);

            LOGGER.info(
                    "Vehículo registrado correctamente: "
                    + nuevoVehiculo.getPlaca()
            );

            // REINICIAR FORMULARIO
            inicializarVehiculo();

            // ACTUALIZAR AMBAS LISTAS
            cargarListas();

            agregarMensaje(
                    FacesMessage.SEVERITY_INFO,
                    "Vehículo registrado",
                    "El vehículo se registró correctamente."
            );

        } catch (DateTimeParseException e) {

            agregarMensaje(
                    FacesMessage.SEVERITY_ERROR,
                    "Fecha inválida",
                    "Verifica las fechas del SOAT y de la revisión técnica."
            );

        } catch (IllegalArgumentException e) {

            agregarMensaje(
                    FacesMessage.SEVERITY_ERROR,
                    "Datos incorrectos",
                    e.getMessage()
            );

        } catch (Exception e) {

            LOGGER.log(
                    Level.SEVERE,
                    "Error al registrar vehículo",
                    e
            );

            String detalle = e.getMessage();

            if (detalle == null || detalle.isBlank()) {
                detalle = "No se pudo registrar el vehículo. Revisa los registros de Tomcat.";
            }

            agregarMensaje(
                    FacesMessage.SEVERITY_ERROR,
                    "Error al registrar vehículo",
                    detalle
            );
        }
    }

    // ==========================================
    // VALIDAR VEHÍCULO
    // ==========================================

    private void validarVehiculo() {

        if (nuevoVehiculo == null) {
            throw new IllegalArgumentException(
                    "No se recibieron los datos del vehículo."
            );
        }

        // PLACA
        if (estaVacio(nuevoVehiculo.getPlaca())) {
            throw new IllegalArgumentException(
                    "Ingrese la placa del vehículo."
            );
        }

        if (nuevoVehiculo.getPlaca().trim().length() < 5
                || nuevoVehiculo.getPlaca().trim().length() > 15) {
            throw new IllegalArgumentException(
                    "La placa debe tener entre 5 y 15 caracteres."
            );
        }

        // MARCA
        if (estaVacio(nuevoVehiculo.getMarca())) {
            throw new IllegalArgumentException(
                    "Ingrese la marca del vehículo."
            );
        }

        // MODELO
        if (estaVacio(nuevoVehiculo.getModelo())) {
            throw new IllegalArgumentException(
                    "Ingrese el modelo del vehículo."
            );
        }

        // AÑO
        if (nuevoVehiculo.getAnio() == null) {
            throw new IllegalArgumentException(
                    "Ingrese el año de fabricación."
            );
        }

        if (nuevoVehiculo.getAnio() < 1990
                || nuevoVehiculo.getAnio() > 2035) {
            throw new IllegalArgumentException(
                    "El año de fabricación no es válido."
            );
        }

        // COLOR
        if (estaVacio(nuevoVehiculo.getColor())) {
            throw new IllegalArgumentException(
                    "Ingrese el color del vehículo."
            );
        }

        // TIPO DE VEHÍCULO
        if (estaVacio(nuevoVehiculo.getTipoVehiculo())) {
            throw new IllegalArgumentException(
                    "Seleccione el tipo de vehículo."
            );
        }

        // TRANSMISIÓN
        if (estaVacio(nuevoVehiculo.getTipoTransmision())) {
            throw new IllegalArgumentException(
                    "Seleccione el tipo de transmisión."
            );
        }

        // CATEGORÍA
        if (estaVacio(nuevoVehiculo.getCategoriaRequerida())) {
            throw new IllegalArgumentException(
                    "Seleccione la categoría de licencia."
            );
        }

        // ESTADO
        if (estaVacio(nuevoVehiculo.getEstado())) {
            throw new IllegalArgumentException(
                    "Seleccione el estado del vehículo."
            );
        }

        // VIN Y OBSERVACIONES SON OPCIONALES

        // FECHA SOAT
        if (estaVacio(fechaSoatTexto)) {
            throw new IllegalArgumentException(
                    "Ingrese la fecha de vencimiento del SOAT."
            );
        }

        // FECHA REVISIÓN TÉCNICA
        if (estaVacio(fechaRevTexto)) {
            throw new IllegalArgumentException(
                    "Ingrese la fecha de vencimiento de la revisión técnica."
            );
        }

        // VALIDAR FORMATO DE FECHAS
        LocalDate.parse(fechaSoatTexto.trim());
        LocalDate.parse(fechaRevTexto.trim());
    }

    // ==========================================
    // LIMPIAR FORMULARIO
    // ==========================================

    public void limpiarFormulario() {

        inicializarVehiculo();

        agregarMensaje(
                FacesMessage.SEVERITY_INFO,
                "Formulario limpio",
                "Se limpiaron los campos del formulario."
        );
    }

    // ==========================================
    // CONTADORES DE FLOTA
    // ==========================================

    public int getCantidadTotal() {
        return flota != null ? flota.size() : 0;
    }

    public int getCantidadDisponibles() {
        return contarPorEstado("DISPONIBLE");
    }

    public int getCantidadAsignados() {
        return contarPorEstado("ASIGNADO");
    }

    public int getCantidadMantenimiento() {
        return contarPorEstado("MANTENIMIENTO");
    }

    public int getCantidadInactivos() {
        return contarPorEstado("INACTIVO");
    }

    private int contarPorEstado(String estado) {

        if (flota == null) {
            return 0;
        }

        return (int) flota.stream()
                .filter(v -> v != null
                        && v.getEstado() != null
                        && v.getEstado().equalsIgnoreCase(estado))
                .count();
    }

    // ==========================================
    // VALIDAR TEXTO
    // ==========================================

    private boolean estaVacio(String texto) {
        return texto == null || texto.trim().isEmpty();
    }

    // ==========================================
    // MENSAJES JSF
    // ==========================================

    private void agregarMensaje(
            FacesMessage.Severity severidad,
            String titulo,
            String detalle) {

        FacesContext context = FacesContext.getCurrentInstance();

        if (context != null) {
            context.addMessage(
                    null,
                    new FacesMessage(severidad, titulo, detalle)
            );
        }
    }

    // ==========================================
    // GETTERS Y SETTERS
    // ==========================================

    public Vehiculo getNuevoVehiculo() {
        return nuevoVehiculo;
    }

    public void setNuevoVehiculo(Vehiculo nuevoVehiculo) {
        this.nuevoVehiculo = nuevoVehiculo;
    }

    public String getFechaSoatTexto() {
        return fechaSoatTexto;
    }

    public void setFechaSoatTexto(String fechaSoatTexto) {
        this.fechaSoatTexto = fechaSoatTexto;
    }

    public String getFechaRevTexto() {
        return fechaRevTexto;
    }

    public void setFechaRevTexto(String fechaRevTexto) {
        this.fechaRevTexto = fechaRevTexto;
    }

    public List<Vehiculo> getFlota() {
        return flota;
    }

    public void setFlota(List<Vehiculo> flota) {
        this.flota = flota;
    }

    public List<Vehiculo> getDisponibles() {
        return disponibles;
    }

    public void setDisponibles(List<Vehiculo> disponibles) {
        this.disponibles = disponibles;
    }
}
