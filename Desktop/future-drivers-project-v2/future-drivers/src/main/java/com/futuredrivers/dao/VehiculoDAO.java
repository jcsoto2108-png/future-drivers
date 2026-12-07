package com.futuredrivers.dao;

import com.futuredrivers.config.DataSourceConfig;
import com.futuredrivers.model.Vehiculo;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@ApplicationScoped
public class VehiculoDAO {

    @Inject
    private DataSourceConfig dataSourceConfig;

    // ==========================================
    // REGISTRAR VEHÍCULO
    // ==========================================

    public void registrar(Vehiculo v) throws Exception {

        normalizarDatos(v);
        validarVehiculo(v);

        String sql = "INSERT INTO vehiculos ("
                + "placa, marca, modelo, anio, color, tipo_vehiculo, "
                + "numero_vin, observaciones, categoria_requerida, "
                + "tipo_transmision, vencimiento_soat, "
                + "vencimiento_rev_tecnica, estado"
                + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = dataSourceConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, v.getPlaca());
            ps.setString(2, v.getMarca());
            ps.setString(3, v.getModelo());
            ps.setInt(4, v.getAnio());

            ps.setString(5, v.getColor());
            ps.setString(6, v.getTipoVehiculo());

            // VIN OPCIONAL
            if (v.getNumeroVin() == null) {
                ps.setNull(7, java.sql.Types.VARCHAR);
            } else {
                ps.setString(7, v.getNumeroVin());
            }

            // OBSERVACIONES OPCIONALES
            if (v.getObservaciones() == null) {
                ps.setNull(8, java.sql.Types.VARCHAR);
            } else {
                ps.setString(8, v.getObservaciones());
            }

            ps.setString(9, v.getCategoriaRequerida());
            ps.setString(10, v.getTipoTransmision());

            ps.setDate(11, convertirFecha(v.getVencimientoSoat()));
            ps.setDate(12, convertirFecha(v.getVencimientoRevTecnica()));

            ps.setString(13, v.getEstado());

            ps.executeUpdate();

        } catch (SQLException e) {

            if ("23000".equals(e.getSQLState())) {
                throw new Exception(
                        "La placa ya está registrada o existe un dato duplicado.",
                        e
                );
            }

            throw new Exception(
                    "Error al registrar el vehículo: " + e.getMessage(),
                    e
            );
        }
    }

    // ==========================================
    // NORMALIZAR DATOS
    // ==========================================

    private void normalizarDatos(Vehiculo v) {

        if (v == null) {
            throw new IllegalArgumentException(
                    "Los datos del vehículo no pueden estar vacíos."
            );
        }

        if (v.getPlaca() != null) {
            v.setPlaca(v.getPlaca().trim().toUpperCase());
        }

        if (v.getMarca() != null) {
            v.setMarca(v.getMarca().trim());
        }

        if (v.getModelo() != null) {
            v.setModelo(v.getModelo().trim());
        }

        if (v.getColor() != null) {
            v.setColor(v.getColor().trim());
        }

        if (v.getTipoVehiculo() != null) {
            v.setTipoVehiculo(
                    v.getTipoVehiculo().trim().toUpperCase()
            );
        }

        if (v.getTipoTransmision() != null) {
            v.setTipoTransmision(
                    v.getTipoTransmision().trim().toUpperCase()
            );
        }

        if (v.getCategoriaRequerida() != null) {
            v.setCategoriaRequerida(
                    v.getCategoriaRequerida().trim()
            );
        }

        if (v.getEstado() == null || v.getEstado().isBlank()) {
            v.setEstado("DISPONIBLE");
        } else {
            v.setEstado(v.getEstado().trim().toUpperCase());
        }

        // VIN OPCIONAL
        v.setNumeroVin(limpiarTexto(v.getNumeroVin()));

        if (v.getNumeroVin() != null) {
            v.setNumeroVin(v.getNumeroVin().toUpperCase());
        }

        // OBSERVACIONES OPCIONALES
        v.setObservaciones(limpiarTexto(v.getObservaciones()));
    }

    // ==========================================
    // VALIDAR VEHÍCULO
    // ==========================================

    private void validarVehiculo(Vehiculo v) {

        if (v == null) {
            throw new IllegalArgumentException(
                    "Los datos del vehículo no pueden estar vacíos."
            );
        }

        // PLACA
        if (v.getPlaca() == null || v.getPlaca().isBlank()) {
            throw new IllegalArgumentException(
                    "La placa es obligatoria."
            );
        }

        if (v.getPlaca().length() < 5 || v.getPlaca().length() > 15) {
            throw new IllegalArgumentException(
                    "La placa debe tener entre 5 y 15 caracteres."
            );
        }

        // MARCA
        if (v.getMarca() == null || v.getMarca().isBlank()) {
            throw new IllegalArgumentException(
                    "La marca es obligatoria."
            );
        }

        // MODELO
        if (v.getModelo() == null || v.getModelo().isBlank()) {
            throw new IllegalArgumentException(
                    "El modelo es obligatorio."
            );
        }

        // AÑO
        if (v.getAnio() == null) {
            throw new IllegalArgumentException(
                    "El año de fabricación es obligatorio."
            );
        }

        if (v.getAnio() < 1990 || v.getAnio() > 2035) {
            throw new IllegalArgumentException(
                    "El año del vehículo no es válido."
            );
        }

        // COLOR
        if (v.getColor() == null || v.getColor().isBlank()) {
            throw new IllegalArgumentException(
                    "El color es obligatorio."
            );
        }

        // TIPO DE VEHÍCULO
        if (!"AUTOMOVIL".equals(v.getTipoVehiculo())
                && !"MOTOCICLETA".equals(v.getTipoVehiculo())
                && !"CAMIONETA".equals(v.getTipoVehiculo())) {

            throw new IllegalArgumentException(
                    "El tipo de vehículo no es válido."
            );
        }

        // TRANSMISIÓN
        if (!"MECANICO".equals(v.getTipoTransmision())
                && !"AUTOMATICO".equals(v.getTipoTransmision())) {

            throw new IllegalArgumentException(
                    "El tipo de transmisión no es válido."
            );
        }

        // CATEGORÍA
        if (v.getCategoriaRequerida() == null
                || v.getCategoriaRequerida().isBlank()) {

            throw new IllegalArgumentException(
                    "La categoría de licencia es obligatoria."
            );
        }

        // SOAT
        if (v.getVencimientoSoat() == null) {
            throw new IllegalArgumentException(
                    "La fecha de vencimiento del SOAT es obligatoria."
            );
        }

        // REVISIÓN TÉCNICA
        if (v.getVencimientoRevTecnica() == null) {
            throw new IllegalArgumentException(
                    "La fecha de revisión técnica es obligatoria."
            );
        }

        // ESTADO
        if (!"DISPONIBLE".equals(v.getEstado())
                && !"ASIGNADO".equals(v.getEstado())
                && !"MANTENIMIENTO".equals(v.getEstado())
                && !"INACTIVO".equals(v.getEstado())) {

            throw new IllegalArgumentException(
                    "El estado del vehículo no es válido."
            );
        }
    }

    // ==========================================
    // BUSCAR VEHÍCULO POR ID
    // ==========================================

    public Vehiculo buscarPorId(Integer idVehiculo) throws Exception {

        if (idVehiculo == null || idVehiculo <= 0) {
            return null;
        }

        String sql = "SELECT * FROM vehiculos "
                + "WHERE id_vehiculo = ?";

        try (Connection conn = dataSourceConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idVehiculo);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return mapear(rs);
                }
            }
        }

        return null;
    }

    // ==========================================
    // LISTAR TODOS LOS VEHÍCULOS
    // ==========================================

    public List<Vehiculo> listarTodos() throws Exception {

        List<Vehiculo> lista = new ArrayList<>();

        String sql = "SELECT * FROM vehiculos "
                + "ORDER BY id_vehiculo DESC";

        try (Connection conn = dataSourceConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                lista.add(mapear(rs));
            }
        }

        return lista;
    }

    // ==========================================
    // LISTAR VEHÍCULOS DISPONIBLES Y VIGENTES
    // ==========================================

    public List<Vehiculo> listarDisponiblesVigentes()
            throws Exception {

        List<Vehiculo> lista = new ArrayList<>();

        LocalDate hoy = LocalDate.now();

        String sql = "SELECT * FROM vehiculos "
                + "WHERE estado = 'DISPONIBLE' "
                + "AND vencimiento_soat >= ? "
                + "AND vencimiento_rev_tecnica >= ? "
                + "ORDER BY placa ASC";

        try (Connection conn = dataSourceConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setDate(1, Date.valueOf(hoy));
            ps.setDate(2, Date.valueOf(hoy));

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    lista.add(mapear(rs));
                }
            }
        }

        return lista;
    }

    // ==========================================
    // MAPEAR RESULTSET A VEHÍCULO
    // ==========================================

    private Vehiculo mapear(ResultSet rs) throws SQLException {

        Vehiculo v = new Vehiculo();

        v.setIdVehiculo(rs.getInt("id_vehiculo"));

        v.setPlaca(rs.getString("placa"));
        v.setMarca(rs.getString("marca"));
        v.setModelo(rs.getString("modelo"));
        v.setAnio(rs.getInt("anio"));

        v.setColor(rs.getString("color"));
        v.setTipoVehiculo(rs.getString("tipo_vehiculo"));
        v.setNumeroVin(rs.getString("numero_vin"));
        v.setObservaciones(rs.getString("observaciones"));

        v.setCategoriaRequerida(
                rs.getString("categoria_requerida")
        );

        v.setTipoTransmision(
                rs.getString("tipo_transmision")
        );

        Date soat = rs.getDate("vencimiento_soat");

        v.setVencimientoSoat(
                soat != null ? soat.toLocalDate() : null
        );

        Date revision = rs.getDate("vencimiento_rev_tecnica");

        v.setVencimientoRevTecnica(
                revision != null ? revision.toLocalDate() : null
        );

        v.setEstado(rs.getString("estado"));

        return v;
    }

    // ==========================================
    // CONVERTIR LOCALDATE A SQL DATE
    // ==========================================

    private Date convertirFecha(LocalDate fecha) {

        if (fecha == null) {
            return null;
        }

        return Date.valueOf(fecha);
    }

    // ==========================================
    // LIMPIAR TEXTO OPCIONAL
    // ==========================================

    private String limpiarTexto(String texto) {

        if (texto == null || texto.isBlank()) {
            return null;
        }

        return texto.trim();
    }
}
