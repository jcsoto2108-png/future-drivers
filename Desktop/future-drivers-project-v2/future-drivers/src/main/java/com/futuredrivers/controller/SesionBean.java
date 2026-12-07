package com.futuredrivers.controller;

import jakarta.enterprise.context.SessionScoped;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Named;
import jakarta.servlet.http.HttpSession;

import java.io.Serializable;
import java.util.Locale;

@Named
@SessionScoped
public class SesionBean implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long idUsuario;
    private String nombres;
    private String apellidos;
    private String email;
    private String rol;

    // Normalizar el rol para evitar errores por espacios o mayúsculas.
    private String getRolNormalizado() {
        return rol == null
                ? ""
                : rol.trim().toUpperCase(Locale.ROOT);
    }

    // Verificar si el usuario está autenticado.
    public boolean isAutenticado() {
        return idUsuario != null
                && !getRolNormalizado().isBlank();
    }

    // Obtener nombre completo.
    public String getNombreCompleto() {
        String nombre = nombres != null ? nombres.trim() : "";
        String apellido = apellidos != null ? apellidos.trim() : "";

        return (nombre + " " + apellido).trim();
    }

    // Obtener inicial del usuario.
    public String getInicialUsuario() {
        if (nombres != null && !nombres.isBlank()) {
            return nombres.trim()
                    .substring(0, 1)
                    .toUpperCase(Locale.ROOT);
        }

        return "U";
    }

    // Obtener etiqueta del rol.
    public String getRolEtiqueta() {
        return switch (getRolNormalizado()) {
            case "ADMIN", "ADMINISTRADOR" -> "Administrador";
            case "RECEPCIONISTA" -> "Recepcionista";
            case "INSTRUCTOR" -> "Instructor";
            case "ALUMNO" -> "Alumno";
            default -> "Usuario";
        };
    }

    // Verificar administrador.
    public boolean isEsAdmin() {
        return "ADMIN".equals(getRolNormalizado())
                || "ADMINISTRADOR".equals(getRolNormalizado());
    }

    // Verificar recepcionista.
    public boolean isEsRecepcionista() {
        return "RECEPCIONISTA".equals(getRolNormalizado());
    }

    // Verificar instructor.
    public boolean isEsInstructor() {
        return "INSTRUCTOR".equals(getRolNormalizado());
    }

    // Verificar alumno.
    public boolean isEsAlumno() {
        return "ALUMNO".equals(getRolNormalizado());
    }

    // Cerrar sesión.
    public String cerrarSesion() {
        FacesContext context = FacesContext.getCurrentInstance();

        if (context != null) {
            HttpSession session = (HttpSession)
                    context.getExternalContext().getSession(false);

            if (session != null) {
                session.invalidate();
            }
        }

        limpiarDatos();

        return "/login.xhtml?faces-redirect=true";
    }

    // Limpiar datos del usuario.
    public void limpiarDatos() {
        idUsuario = null;
        nombres = null;
        apellidos = null;
        email = null;
        rol = null;
    }

    // GETTERS Y SETTERS.

    public Long getIdUsuario() {
        return idUsuario;
    }

    public void setIdUsuario(Long idUsuario) {
        this.idUsuario = idUsuario;
    }

    public String getNombres() {
        return nombres;
    }

    public void setNombres(String nombres) {
        this.nombres = nombres;
    }

    public String getApellidos() {
        return apellidos;
    }

    public void setApellidos(String apellidos) {
        this.apellidos = apellidos;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getRol() {
        return rol;
    }

    public void setRol(String rol) {
        this.rol = rol;
    }
}
