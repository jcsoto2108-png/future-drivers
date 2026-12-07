package com.futuredrivers.service;

import com.futuredrivers.dao.DisponibilidadDAO;
import com.futuredrivers.dao.VehiculoDAO;
import com.futuredrivers.model.DisponibilidadInstructor;
import com.futuredrivers.model.Vehiculo;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.time.LocalDate;

@ApplicationScoped
public class AsignacionFlotaService {

    @Inject
    private VehiculoDAO vehiculoDAO;

    @Inject
    private DisponibilidadDAO disponibilidadDAO;

    public void registrarHorarioConVehiculo(DisponibilidadInstructor bloque) throws Exception {
        if ("PRACTICA".equals(bloque.getModalidad())) {
            if (bloque.getIdVehiculo() == null) {
                throw new IllegalArgumentException("Debe seleccionar un vehículo disponible para clases prácticas.");
            }
            Vehiculo vehiculo = vehiculoDAO.buscarPorId(bloque.getIdVehiculo());
            LocalDate hoy = LocalDate.now();
            if (vehiculo == null || !"DISPONIBLE".equals(vehiculo.getEstado())) {
                throw new IllegalStateException("El vehículo seleccionado no está disponible.");
            }
            if (vehiculo.getVencimientoSoat().isBefore(hoy) || vehiculo.getVencimientoRevTecnica().isBefore(hoy)) {
                throw new IllegalStateException("El vehículo tiene SOAT o Revisión Técnica vencida.");
            }
            if (disponibilidadDAO.existeCruceVehiculo(bloque.getIdVehiculo(), bloque.getFecha(), bloque.getHoraInicio(), bloque.getHoraFin())) {
                throw new IllegalStateException("El vehículo ya fue asignado por otro instructor en ese horario.");
            }
        }
        disponibilidadDAO.guardar(bloque);
    }
}
