package com.futuredrivers.controller;

import com.futuredrivers.dao.RecepcionistaDAO;
import com.futuredrivers.dao.RecepcionistaDAO.DatosRegistro;

import jakarta.enterprise.context.SessionScoped;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

@Named
@SessionScoped
public class RecepcionistaBean implements Serializable {

    private static final long serialVersionUID = 1L;

    @Inject
    private RecepcionistaDAO recepcionistaDAO;

    @Inject
    private SesionBean sesionBean;

    // ==========================================
    // DATOS GENERALES DEL USUARIO
    // ==========================================

    private String dni;
    private String nombres;
    private String apellidos;
    private String telefono;
    private String email;
    private String password;

    // ==========================================
    // DATOS PERSONALES
    // ==========================================

    private String tipoDocumento = "DNI";
    private String fechaNacimiento;
    private String genero;
    private String estadoCivil;

    // ==========================================
    // DIRECCIÓN
    // ==========================================

    private String direccion;
    private String departamento;
    private String provincia;
    private String distrito;

    // ==========================================
    // CONTACTO DE EMERGENCIA
    // ==========================================

    private String contactoEmergencia;
    private String telefonoEmergencia;

    // ==========================================
    // INFORMACIÓN ACADÉMICA
    // ==========================================

    private String nivelEstudios;
    private String especialidad;
    private String institucionEgreso;
    private String herramientasSistemas;
    private int experienciaAnios;

    // ==========================================
    // INFORMACIÓN LABORAL
    // ==========================================

    private String codigoFicha;
    private String fechaIngreso;
    private String area;
    private String turno;
    private String funciones;
    private String modalidadContrato;

    // ==========================================
    // INFORMACIÓN BANCARIA
    // ==========================================

    private String banco;
    private String numeroCuenta;
    private String cci;

    // ==========================================
    // SISTEMA PENSIONARIO
    // ==========================================

    private String sistemaPension;
    private String nombreAfp;
    private String cuspp;

    // ==========================================
    // DOCUMENTACIÓN
    // ==========================================

    private String cvArchivo;

    // ==========================================
    // REGISTRAR RECEPCIONISTA
    // ==========================================

    public String registrar() {

        // 1. Verificar permisos
        if (sesionBean == null || !sesionBean.isEsAdmin()) {

            mostrarMensaje(
                    FacesMessage.SEVERITY_ERROR,
                    "Acceso denegado",
                    "Solo el administrador puede registrar recepcionistas."
            );

            return null;
        }

        // 2. Validar campos obligatorios
        if (vacio(dni)
                || vacio(nombres)
                || vacio(apellidos)
                || vacio(email)
                || vacio(password)) {

            mostrarMensaje(
                    FacesMessage.SEVERITY_WARN,
                    "Datos incompletos",
                    "Complete los campos obligatorios."
            );

            return null;
        }

        // 3. Validar contraseña
        if (password.length() < 8 || password.length() > 100) {

            mostrarMensaje(
                    FacesMessage.SEVERITY_WARN,
                    "Contraseña inválida",
                    "La contraseña debe tener entre 8 y 100 caracteres."
            );

            return null;
        }

        // 4. Validar experiencia
        if (experienciaAnios < 0 || experienciaAnios > 60) {

            mostrarMensaje(
                    FacesMessage.SEVERITY_WARN,
                    "Experiencia inválida",
                    "Los años de experiencia deben estar entre 0 y 60."
            );

            return null;
        }

        try {

            // 5. Preparar datos
            DatosRegistro datos = new DatosRegistro();

            // Datos de usuario
            datos.dni = dni;
            datos.nombres = nombres;
            datos.apellidos = apellidos;
            datos.email = email;
            datos.telefono = telefono;
            datos.password = password;

            // Datos personales
            datos.tipoDocumento = tipoDocumento;
            datos.fechaNacimiento = convertirFecha(
                    fechaNacimiento, "Fecha de nacimiento"
            );
            datos.genero = genero;
            datos.estadoCivil = estadoCivil;

            // Dirección
            datos.direccion = direccion;
            datos.departamento = departamento;
            datos.provincia = provincia;
            datos.distrito = distrito;

            // Contacto de emergencia
            datos.contactoEmergencia = contactoEmergencia;
            datos.telefonoEmergencia = telefonoEmergencia;

            // Información académica
            datos.nivelEstudios = nivelEstudios;
            datos.especialidad = especialidad;
            datos.institucionEgreso = institucionEgreso;
            datos.herramientasSistemas = herramientasSistemas;
            datos.experienciaAnios = experienciaAnios;

            // Información laboral
            datos.codigoFicha = codigoFicha;
            datos.fechaIngreso = convertirFecha(
                    fechaIngreso, "Fecha de ingreso"
            );
            datos.area = area;
            datos.turno = turno;
            datos.funciones = funciones;
            datos.modalidadContrato = modalidadContrato;

            // Información bancaria
            datos.banco = banco;
            datos.numeroCuenta = numeroCuenta;
            datos.cci = cci;

            // Sistema pensionario
            datos.sistemaPension = sistemaPension;
            datos.nombreAfp = nombreAfp;
            datos.cuspp = cuspp;

            // Documento CV
            datos.cvArchivo = cvArchivo;

            // 6. Registrar en la base de datos
            recepcionistaDAO.registrar(datos);

            // 7. Mostrar confirmación
            mostrarMensaje(
                    FacesMessage.SEVERITY_INFO,
                    "Registro exitoso",
                    "El recepcionista fue registrado correctamente."
            );

            // 8. Limpiar formulario
            limpiarFormulario();

        } catch (IllegalArgumentException e) {

            mostrarMensaje(
                    FacesMessage.SEVERITY_WARN,
                    "No se pudo registrar",
                    e.getMessage()
            );

        } catch (DateTimeParseException e) {

            mostrarMensaje(
                    FacesMessage.SEVERITY_WARN,
                    "Fecha inválida",
                    "Verifique las fechas ingresadas."
            );

        } catch (Exception e) {

            e.printStackTrace();

            mostrarMensaje(
                    FacesMessage.SEVERITY_ERROR,
                    "Error al registrar",
                    "Ocurrió un problema al guardar el recepcionista. Revise los registros del servidor."
            );
        }

        return null;
    }

    // ==========================================
    // CONVERSIÓN DE FECHAS
    // ==========================================

    private LocalDate convertirFecha(
            String valor,
            String nombreCampo) {

        if (vacio(valor)) {
            return null;
        }

        try {
            LocalDate fecha = LocalDate.parse(valor.trim());

            if ("Fecha de nacimiento".equals(nombreCampo)
                    && !fecha.isBefore(LocalDate.now())) {

                throw new IllegalArgumentException(
                        "La fecha de nacimiento debe ser anterior a hoy."
                );
            }

            return fecha;

        } catch (DateTimeParseException e) {

            throw new IllegalArgumentException(
                    "La " + nombreCampo.toLowerCase()
                    + " no tiene un formato válido."
            );
        }
    }

    private boolean vacio(String valor) {
        return valor == null || valor.isBlank();
    }

    // ==========================================
    // MENSAJES JSF
    // ==========================================

    private void mostrarMensaje(
            FacesMessage.Severity severidad,
            String titulo,
            String detalle) {

        FacesContext.getCurrentInstance().addMessage(
                null,
                new FacesMessage(severidad, titulo, detalle)
        );
    }

    // ==========================================
    // LIMPIAR FORMULARIO
    // ==========================================

    public void limpiarFormulario() {

        dni = null;
        nombres = null;
        apellidos = null;
        telefono = null;
        email = null;
        password = null;

        tipoDocumento = "DNI";
        fechaNacimiento = null;
        genero = null;
        estadoCivil = null;

        direccion = null;
        departamento = null;
        provincia = null;
        distrito = null;

        contactoEmergencia = null;
        telefonoEmergencia = null;

        nivelEstudios = null;
        especialidad = null;
        institucionEgreso = null;
        herramientasSistemas = null;
        experienciaAnios = 0;

        codigoFicha = null;
        fechaIngreso = null;
        area = null;
        turno = null;
        funciones = null;
        modalidadContrato = null;

        banco = null;
        numeroCuenta = null;
        cci = null;

        sistemaPension = null;
        nombreAfp = null;
        cuspp = null;

        cvArchivo = null;
    }

    // ==========================================
    // GETTERS Y SETTERS
    // ==========================================

    public String getDni() { return dni; }
    public void setDni(String dni) { this.dni = dni; }

    public String getNombres() { return nombres; }
    public void setNombres(String nombres) { this.nombres = nombres; }

    public String getApellidos() { return apellidos; }
    public void setApellidos(String apellidos) { this.apellidos = apellidos; }

    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getTipoDocumento() { return tipoDocumento; }
    public void setTipoDocumento(String tipoDocumento) {
        this.tipoDocumento = tipoDocumento;
    }

    public String getFechaNacimiento() { return fechaNacimiento; }
    public void setFechaNacimiento(String fechaNacimiento) {
        this.fechaNacimiento = fechaNacimiento;
    }

    public String getGenero() { return genero; }
    public void setGenero(String genero) { this.genero = genero; }

    public String getEstadoCivil() { return estadoCivil; }
    public void setEstadoCivil(String estadoCivil) {
        this.estadoCivil = estadoCivil;
    }

    public String getDireccion() { return direccion; }
    public void setDireccion(String direccion) {
        this.direccion = direccion;
    }

    public String getDepartamento() { return departamento; }
    public void setDepartamento(String departamento) {
        this.departamento = departamento;
    }

    public String getProvincia() { return provincia; }
    public void setProvincia(String provincia) {
        this.provincia = provincia;
    }

    public String getDistrito() { return distrito; }
    public void setDistrito(String distrito) {
        this.distrito = distrito;
    }

    public String getContactoEmergencia() { return contactoEmergencia; }
    public void setContactoEmergencia(String contactoEmergencia) {
        this.contactoEmergencia = contactoEmergencia;
    }

    public String getTelefonoEmergencia() { return telefonoEmergencia; }
    public void setTelefonoEmergencia(String telefonoEmergencia) {
        this.telefonoEmergencia = telefonoEmergencia;
    }

    public String getNivelEstudios() { return nivelEstudios; }
    public void setNivelEstudios(String nivelEstudios) {
        this.nivelEstudios = nivelEstudios;
    }

    public String getEspecialidad() { return especialidad; }
    public void setEspecialidad(String especialidad) {
        this.especialidad = especialidad;
    }

    public String getInstitucionEgreso() { return institucionEgreso; }
    public void setInstitucionEgreso(String institucionEgreso) {
        this.institucionEgreso = institucionEgreso;
    }

    public String getHerramientasSistemas() { return herramientasSistemas; }
    public void setHerramientasSistemas(String herramientasSistemas) {
        this.herramientasSistemas = herramientasSistemas;
    }

    public int getExperienciaAnios() { return experienciaAnios; }
    public void setExperienciaAnios(int experienciaAnios) {
        this.experienciaAnios = experienciaAnios;
    }

    public String getCodigoFicha() { return codigoFicha; }
    public void setCodigoFicha(String codigoFicha) {
        this.codigoFicha = codigoFicha;
    }

    public String getFechaIngreso() { return fechaIngreso; }
    public void setFechaIngreso(String fechaIngreso) {
        this.fechaIngreso = fechaIngreso;
    }

    public String getArea() { return area; }
    public void setArea(String area) { this.area = area; }

    public String getTurno() { return turno; }
    public void setTurno(String turno) { this.turno = turno; }

    public String getFunciones() { return funciones; }
    public void setFunciones(String funciones) {
        this.funciones = funciones;
    }

    public String getModalidadContrato() { return modalidadContrato; }
    public void setModalidadContrato(String modalidadContrato) {
        this.modalidadContrato = modalidadContrato;
    }

    public String getBanco() { return banco; }
    public void setBanco(String banco) { this.banco = banco; }

    public String getNumeroCuenta() { return numeroCuenta; }
    public void setNumeroCuenta(String numeroCuenta) {
        this.numeroCuenta = numeroCuenta;
    }

    public String getCci() { return cci; }
    public void setCci(String cci) { this.cci = cci; }

    public String getSistemaPension() { return sistemaPension; }
    public void setSistemaPension(String sistemaPension) {
        this.sistemaPension = sistemaPension;
    }

    public String getNombreAfp() { return nombreAfp; }
    public void setNombreAfp(String nombreAfp) {
        this.nombreAfp = nombreAfp;
    }

    public String getCuspp() { return cuspp; }
    public void setCuspp(String cuspp) { this.cuspp = cuspp; }

    public String getCvArchivo() { return cvArchivo; }
    public void setCvArchivo(String cvArchivo) {
        this.cvArchivo = cvArchivo;
    }
}
