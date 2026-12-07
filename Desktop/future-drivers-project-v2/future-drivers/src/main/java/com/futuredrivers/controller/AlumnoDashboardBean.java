
package com.futuredrivers.controller;

import com.futuredrivers.dao.AlumnoDAO;
import com.futuredrivers.dao.AlumnoDAO.Resumen;

import jakarta.annotation.PostConstruct;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import java.io.Serializable;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

@Named
@ViewScoped
public class AlumnoDashboardBean implements Serializable {

    private static final long serialVersionUID = 1L;

    private static final Logger LOGGER =
            Logger.getLogger(AlumnoDashboardBean.class.getName());

    @Inject
    private AlumnoDAO alumnoDAO;

    @Inject
    private SesionBean sesionBean;

    private Resumen resumen = new Resumen(0, 0, 0, 0);

    @PostConstruct
    public void init() {
        cargarResumen();
    }

    public void cargarResumen() {

        if (sesionBean == null
                || !sesionBean.isEsAlumno()
                || sesionBean.getIdUsuario() == null) {
            resumen = new Resumen(0, 0, 0, 0);
            return;
        }

        try {
            resumen = alumnoDAO.obtenerResumen(
                    sesionBean.getIdUsuario()
            );

        } catch (SQLException e) {
            LOGGER.log(
                    Level.SEVERE,
                    "Error al cargar el resumen del alumno",
                    e
            );

            resumen = new Resumen(0, 0, 0, 0);
        }
    }

    public Resumen getResumen() {
        return resumen;
    }
}
