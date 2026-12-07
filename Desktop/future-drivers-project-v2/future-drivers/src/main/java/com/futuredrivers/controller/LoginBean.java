package com.futuredrivers.controller;

import com.futuredrivers.dao.UsuarioDAO;
import com.futuredrivers.model.Usuario;

import jakarta.enterprise.context.RequestScoped;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import java.io.Serializable;
import java.util.Locale;

@Named
@RequestScoped
public class LoginBean implements Serializable {

    private static final long serialVersionUID = 1L;

    @Inject
    private UsuarioDAO usuarioDAO;

    @Inject
    private SesionBean sesionBean;

    private String email;
    private String password;
    private String rolSeleccionado = "ADMIN";

    // =========================================
    // INICIAR SESIÓN
    // =========================================

    public String iniciarSesion() {

        FacesContext context = FacesContext.getCurrentInstance();

        try {

            // 1. VALIDAR CAMPOS
            if (email == null || email.isBlank()
                    || password == null || password.isEmpty()) {

                mostrarMensaje(
                        FacesMessage.SEVERITY_WARN,
                        "Campos obligatorios",
                        "Ingresa tu correo electrónico y contraseña."
                );

                return null;
            }

            // 2. AUTENTICAR USUARIO
            Usuario usuario = usuarioDAO.autenticar(
                    email.trim(),
                    password
            );

            if (usuario == null) {

                mostrarMensaje(
                        FacesMessage.SEVERITY_ERROR,
                        "Acceso denegado",
                        "Correo o contraseña incorrectos, o cuenta desactivada."
                );

                return null;
            }

            // 3. OBTENER EL ROL REAL
            String rol = normalizarRol(usuario.getRol());

            if (!rolValido(rol)) {

                mostrarMensaje(
                        FacesMessage.SEVERITY_ERROR,
                        "Rol no válido",
                        "El usuario no tiene un rol autorizado para ingresar."
                );

                return null;
            }

            // 4. OBTENER PETICIÓN HTTP
            HttpServletRequest request =
                    (HttpServletRequest) context
                            .getExternalContext()
                            .getRequest();

            // 5. RENOVAR SESIÓN
            HttpSession session = request.getSession(false);

            if (session != null) {
                request.changeSessionId();
            } else {
                session = request.getSession(true);
            }

            // 6. GUARDAR DATOS DE SESIÓN
            session.setAttribute("usuarioAutenticado", true);
            session.setAttribute("idUsuario", usuario.getIdUsuario());
            session.setAttribute("rolUsuario", rol);

            // 7. ACTUALIZAR SESIONBEAN
            sesionBean.setIdUsuario(usuario.getIdUsuario());
            sesionBean.setNombres(usuario.getNombres());
            sesionBean.setApellidos(usuario.getApellidos());
            sesionBean.setEmail(usuario.getEmail());
            sesionBean.setRol(rol);

            // 8. REDIRIGIR SEGÚN EL ROL
            return obtenerDestino(rol);

        } catch (Exception e) {

            e.printStackTrace();

            mostrarMensaje(
                    FacesMessage.SEVERITY_ERROR,
                    "Error de inicio de sesión",
                    "Ocurrió un problema al validar tus credenciales."
            );

            return null;
        }
    }

    // =========================================
    // NORMALIZAR ROL
    // =========================================

    private String normalizarRol(String rol) {

        if (rol == null || rol.isBlank()) {
            return "";
        }

        String resultado = rol.trim()
                .toUpperCase(Locale.ROOT)
                .replace("Á", "A")
                .replace("É", "E")
                .replace("Í", "I")
                .replace("Ó", "O")
                .replace("Ú", "U");

        if ("ADMINISTRADOR".equals(resultado)) {
            return "ADMIN";
        }

        return resultado;
    }

    // =========================================
    // VALIDAR ROLES
    // =========================================

    private boolean rolValido(String rol) {

        return "ADMIN".equals(rol)
                || "RECEPCIONISTA".equals(rol)
                || "INSTRUCTOR".equals(rol)
                || "ALUMNO".equals(rol);
    }

    // =========================================
    // DESTINO SEGÚN EL ROL
    // =========================================

    private String obtenerDestino(String rol) {

        switch (rol) {

            case "ADMIN":
                return "/administrador/dashboard.xhtml?faces-redirect=true";

            case "RECEPCIONISTA":
                return "/recepcionista/dashboard.xhtml?faces-redirect=true";

            case "INSTRUCTOR":
                return "/instructor/instructor.xhtml?faces-redirect=true";

            case "ALUMNO":
                return "/alumno/dashboard.xhtml?faces-redirect=true";

            default:
                return null;
        }
    }

    // =========================================
    // MOSTRAR MENSAJES
    // =========================================

    private void mostrarMensaje(
            FacesMessage.Severity severidad,
            String resumen,
            String detalle) {

        FacesContext context = FacesContext.getCurrentInstance();

        if (context != null) {

            context.addMessage(
                    null,
                    new FacesMessage(severidad, resumen, detalle)
            );
        }
    }

    // =========================================
    // GETTERS Y SETTERS
    // =========================================

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getRolSeleccionado() {
        return rolSeleccionado;
    }

    public void setRolSeleccionado(String rolSeleccionado) {
        this.rolSeleccionado = rolSeleccionado;
    }
}
