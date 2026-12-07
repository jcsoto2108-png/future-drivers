package com.futuredrivers.config;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.Locale;

@WebFilter("/*")
public class AuthFilter implements Filter {

    @Override
    public void doFilter(
            ServletRequest request,
            ServletResponse response,
            FilterChain chain
    ) throws IOException, ServletException {

        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;

        String contextPath = req.getContextPath();
        String uri = req.getRequestURI();
        String path = uri.substring(contextPath.length());

        // 1. Permitir recursos públicos.
        if (esRutaPublica(path)) {
            chain.doFilter(request, response);
            return;
        }

        // 2. Obtener sesión existente.
        HttpSession session = req.getSession(false);

        // 3. Comprobar autenticación.
        boolean autenticado = session != null
                && Boolean.TRUE.equals(
                        session.getAttribute("usuarioAutenticado")
                )
                && session.getAttribute("idUsuario") != null
                && session.getAttribute("rolUsuario") != null;

        if (!autenticado) {
            res.sendRedirect(contextPath + "/login.xhtml");
            return;
        }

        // 4. Obtener rol.
        String rol = session.getAttribute("rolUsuario")
                .toString()
                .trim()
                .toUpperCase(Locale.ROOT);

        // 5. Comprobar permisos.
        if (!tienePermiso(path, rol)) {

            res.sendError(
                    HttpServletResponse.SC_FORBIDDEN,
                    "No tienes permiso para acceder a este módulo."
            );

            return;
        }

        // 6. Evitar guardar páginas privadas en caché.
        res.setHeader(
                "Cache-Control",
                "no-cache, no-store, must-revalidate"
        );
        res.setHeader("Pragma", "no-cache");
        res.setDateHeader("Expires", 0);

        // 7. Continuar con la solicitud.
        chain.doFilter(request, response);
    }

    // RUTAS PÚBLICAS.
    private boolean esRutaPublica(String path) {

        return path.equals("/")
                || path.equals("/login.xhtml")
                || path.startsWith("/jakarta.faces.resource/")
                || path.startsWith("/resources/")
                || path.equals("/favicon.ico");
    }

    // AUTORIZACIÓN POR ROL.
    private boolean tienePermiso(String path, String rol) {

        boolean esAdmin = rol.equals("ADMIN")
                || rol.equals("ADMINISTRADOR");

        // REGISTRAR RECEPCIONISTA: SOLO ADMINISTRADOR.
        if (path.equals("/recepcionista/registrar.xhtml")) {
            return esAdmin;
        }

        // PANEL Y MÓDULOS DEL ADMINISTRADOR.
        if (path.equals("/dashboard.xhtml")
                || path.startsWith("/admin/")) {
            return esAdmin;
        }

        // MÓDULOS DEL RECEPCIONISTA.
        if (path.startsWith("/recepcionista/")) {
            return rol.equals("RECEPCIONISTA") || esAdmin;
        }

        // MÓDULOS DEL INSTRUCTOR.
        if (path.startsWith("/instructor/")) {
            return rol.equals("INSTRUCTOR");
        }

        // MÓDULOS DEL ALUMNO.
        if (path.startsWith("/alumno/")) {
            return rol.equals("ALUMNO");
        }

        // OTRAS RUTAS AUTENTICADAS.
        return true;
    }
}
