package com.futuredrivers.dao;

import com.futuredrivers.config.DataSourceConfig;
import com.futuredrivers.model.Pago;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

@ApplicationScoped
public class PagoDAO {

    @Inject
    private DataSourceConfig dataSourceConfig;

    public record MatriculaCuentaDTO(
        Long idMatricula,
        String alumnoNombre,
        String paqueteNombre,
        BigDecimal montoFinal,
        BigDecimal totalPagado,
        BigDecimal saldoPendiente,
        String estadoMatricula
    ) {}

    public record PagoDetalleDTO(
        Long idPago,
        Long idMatricula,
        String alumnoNombre,
        BigDecimal monto,
        String metodoPago,
        String tipoComprobante,
        String numeroComprobante,
        Timestamp fechaPago
    ) {}

    public List<MatriculaCuentaDTO> listarCuentas(Long filtroIdAlumno) throws Exception {
        List<MatriculaCuentaDTO> lista = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT m.id_matricula, CONCAT(u.nombres, ' ', u.apellidos) AS alumno_nombre, p.nombre AS paquete_nombre, m.monto_final, COALESCE(SUM(pg.monto), 0) AS total_pagado, GREATEST(m.monto_final - COALESCE(SUM(pg.monto), 0), 0) AS saldo_pendiente, m.estado_matricula FROM matriculas m JOIN usuarios u ON m.id_alumno = u.id_usuario JOIN paquetes_curso p ON m.id_paquete = p.id_paquete LEFT JOIN pagos pg ON pg.id_matricula = m.id_matricula WHERE m.estado_matricula <> 'CANCELADA' ");
        if (filtroIdAlumno != null) sql.append(" AND m.id_alumno = ? ");
        sql.append(" GROUP BY m.id_matricula, u.nombres, u.apellidos, p.nombre, m.monto_final, m.estado_matricula ORDER BY m.id_matricula DESC");

        try (Connection conn = dataSourceConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            if (filtroIdAlumno != null) ps.setLong(1, filtroIdAlumno);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new MatriculaCuentaDTO(
                        rs.getLong("id_matricula"),
                        rs.getString("alumno_nombre"),
                        rs.getString("paquete_nombre"),
                        rs.getBigDecimal("monto_final"),
                        rs.getBigDecimal("total_pagado"),
                        rs.getBigDecimal("saldo_pendiente"),
                        rs.getString("estado_matricula")
                    ));
                }
            }
        }
        return lista;
    }

    public void registrarPagoYActualizarMatricula(Pago pago) throws Exception {
        String insertSql = "INSERT INTO pagos (id_matricula, id_recepcionista, monto, metodo_pago, tipo_comprobante, numero_comprobante) VALUES (?, ?, ?, ?, ?, ?)";
        String estadoSql = "UPDATE matriculas m SET m.estado_matricula = CASE WHEN (SELECT COALESCE(SUM(p.monto), 0) FROM pagos p WHERE p.id_matricula = m.id_matricula) >= m.monto_final THEN 'ACTIVA' ELSE m.estado_matricula END WHERE m.id_matricula = ?";
        try (Connection conn = dataSourceConfig.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
                    ps.setLong(1, pago.getIdMatricula());
                    ps.setLong(2, pago.getIdRecepcionista());
                    ps.setBigDecimal(3, pago.getMonto());
                    ps.setString(4, pago.getMetodoPago());
                    ps.setString(5, pago.getTipoComprobante());
                    ps.setString(6, pago.getNumeroComprobante().trim().toUpperCase());
                    ps.executeUpdate();
                }
                try (PreparedStatement psUpdate = conn.prepareStatement(estadoSql)) {
                    psUpdate.setLong(1, pago.getIdMatricula());
                    psUpdate.executeUpdate();
                }
                conn.commit();
            } catch (Exception ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public List<PagoDetalleDTO> listarPagos(Long filtroIdAlumno) throws Exception {
        List<PagoDetalleDTO> lista = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT pg.id_pago, pg.id_matricula, CONCAT(u.nombres, ' ', u.apellidos) AS alumno_nombre, pg.monto, pg.metodo_pago, pg.tipo_comprobante, pg.numero_comprobante, pg.fecha_pago FROM pagos pg JOIN matriculas m ON pg.id_matricula = m.id_matricula JOIN usuarios u ON m.id_alumno = u.id_usuario ");
        if (filtroIdAlumno != null) sql.append(" WHERE m.id_alumno = ? ");
        sql.append(" ORDER BY pg.fecha_pago DESC, pg.id_pago DESC");

        try (Connection conn = dataSourceConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            if (filtroIdAlumno != null) ps.setLong(1, filtroIdAlumno);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new PagoDetalleDTO(
                        rs.getLong("id_pago"),
                        rs.getLong("id_matricula"),
                        rs.getString("alumno_nombre"),
                        rs.getBigDecimal("monto"),
                        rs.getString("metodo_pago"),
                        rs.getString("tipo_comprobante"),
                        rs.getString("numero_comprobante"),
                        rs.getTimestamp("fecha_pago")
                    ));
                }
            }
        }
        return lista;
    }

    public BigDecimal obtenerCajaDelDia() throws Exception {
        String sql = "SELECT COALESCE(SUM(monto), 0) FROM pagos WHERE DATE(fecha_pago) = CURDATE()";
        try (Connection conn = dataSourceConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getBigDecimal(1);
        }
        return BigDecimal.ZERO;
    }
}
