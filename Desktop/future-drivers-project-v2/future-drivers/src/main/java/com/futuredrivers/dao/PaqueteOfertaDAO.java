
package com.futuredrivers.dao;

import com.futuredrivers.config.DataSourceConfig;
import com.futuredrivers.model.Oferta;
import com.futuredrivers.model.PaqueteCurso;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@ApplicationScoped
public class PaqueteOfertaDAO {

    @Inject
    private DataSourceConfig dataSourceConfig;

    // =====================================================
    // REGISTRAR PAQUETE Y OFERTA EN UNA SOLA TRANSACCIÓN
    // =====================================================

    public void registrarPaqueteYOferta(
            PaqueteCurso paquete,
            Oferta oferta) throws Exception {

        validarPaquete(paquete);

        if (oferta != null) {
            validarOferta(oferta, paquete.getPrecioTotal());
        }

        try (Connection conn = dataSourceConfig.getConnection()) {

            boolean autoCommitOriginal = conn.getAutoCommit();
            Exception errorPrincipal = null;

            try {

                conn.setAutoCommit(false);

                // 1. Registrar paquete.
                int idPaquete = insertarPaquete(conn, paquete);

                paquete.setIdPaquete(idPaquete);

                // 2. Registrar oferta si fue activada.
                if (oferta != null) {

                    oferta.setIdPaquete(idPaquete);

                    insertarOferta(conn, oferta);
                }

                // 3. Confirmar ambas operaciones.
                conn.commit();

            } catch (Exception e) {

                errorPrincipal = e;

                try {
                    conn.rollback();
                } catch (Exception rollbackError) {
                    e.addSuppressed(rollbackError);
                }

                throw e;

            } finally {

                try {
                    conn.setAutoCommit(autoCommitOriginal);

                } catch (Exception restoreError) {

                    if (errorPrincipal != null) {
                        errorPrincipal.addSuppressed(restoreError);
                    } else {
                        throw restoreError;
                    }
                }
            }
        }
    }

    // =====================================================
    // VALIDAR PAQUETE
    // =====================================================

    private void validarPaquete(PaqueteCurso p) {

        if (p == null) {
            throw new IllegalArgumentException(
                    "El paquete no puede ser nulo.");
        }

        if (vacio(p.getCodigoPaquete())) {
            throw new IllegalArgumentException(
                    "El código del paquete es obligatorio.");
        }

        if (vacio(p.getNombre())) {
            throw new IllegalArgumentException(
                    "El nombre del paquete es obligatorio.");
        }

        if (vacio(p.getCategoriaLicencia())) {
            throw new IllegalArgumentException(
                    "Debe seleccionar una categoría de licencia.");
        }

        if (vacio(p.getModalidad())) {
            throw new IllegalArgumentException(
                    "Debe seleccionar una modalidad.");
        }

        if (vacio(p.getEstado())) {
            throw new IllegalArgumentException(
                    "Debe seleccionar el estado del paquete.");
        }

        if (vacio(p.getDescripcion())) {
            throw new IllegalArgumentException(
                    "La descripción del paquete es obligatoria.");
        }

        if (vacio(p.getTipoTransmision())) {
            throw new IllegalArgumentException(
                    "Debe seleccionar el tipo de transmisión.");
        }

        // Longitudes según la estructura de MySQL.
        validarLongitud(p.getCodigoPaquete(), 20, "Código");
        validarLongitud(p.getNombre(), 100, "Nombre");
        validarLongitud(p.getCategoriaLicencia(), 20, "Categoría");
        validarLongitud(p.getModalidad(), 100, "Modalidad");
        validarLongitud(p.getEstado(), 20, "Estado");
        validarLongitud(p.getEtiquetaComercial(), 50, "Etiqueta comercial");
        validarLongitud(p.getTipoTransmision(), 80, "Tipo de transmisión");
        validarLongitud(p.getIncluyeSimulador(), 100, "Simulador");
        validarLongitud(p.getIncluyeExamenMedico(), 100, "Examen médico");

        validarHoras(p.getHorasTeoricas(), "teóricas");
        validarHoras(p.getHorasCircuito(), "de circuito");
        validarHoras(p.getHorasViaPublica(), "de vía pública");

        if (p.getTotalHoras() <= 0) {
            throw new IllegalArgumentException(
                    "El paquete debe incluir al menos una hora de formación.");
        }

        if (p.getPrecioTotal() == null
                || p.getPrecioTotal().compareTo(BigDecimal.ZERO) <= 0) {

            throw new IllegalArgumentException(
                    "El precio del paquete debe ser mayor que cero.");
        }

        if (p.getPrecioTotal().scale() > 2) {
            throw new IllegalArgumentException(
                    "El precio del paquete admite como máximo dos decimales.");
        }

        // La columna horas_practicas almacena la suma.
        p.setHorasPracticas(
                valor(p.getHorasCircuito())
                + valor(p.getHorasViaPublica())
        );
    }

    private void validarHoras(Integer horas, String tipo) {

        if (horas == null || horas < 0 || horas > 120) {
            throw new IllegalArgumentException(
                    "Las horas " + tipo + " deben estar entre 0 y 120.");
        }
    }

    // =====================================================
    // VALIDAR OFERTA CONTRA EL PRECIO DEL PAQUETE
    // =====================================================

    private void validarOferta(
            Oferta o,
            BigDecimal precioRegular) {

        if (o == null) {
            throw new IllegalArgumentException(
                    "Los datos de la oferta no pueden ser nulos.");
        }

        if (vacio(o.getTitulo())) {
            throw new IllegalArgumentException(
                    "El nombre de la oferta es obligatorio.");
        }

        validarLongitud(o.getTitulo(), 100, "Título de la oferta");

        if (o.getTipoDescuento() == null
                || o.getTipoDescuento().trim().isEmpty()) {

            throw new IllegalArgumentException(
                    "Debe seleccionar el tipo de descuento.");
        }

        if (precioRegular == null
                || precioRegular.compareTo(BigDecimal.ZERO) <= 0) {

            throw new IllegalArgumentException(
                    "El precio regular del paquete no es válido.");
        }

        BigDecimal descuento = o.getValorDescuento();

        if (descuento == null
                || descuento.compareTo(BigDecimal.ZERO) <= 0) {

            throw new IllegalArgumentException(
                    "El valor del descuento debe ser mayor que cero.");
        }

        String tipo = normalizarTipoDescuento(o.getTipoDescuento());

        switch (tipo) {

            case "PORCENTAJE":

                if (descuento.compareTo(new BigDecimal("100")) > 0) {
                    throw new IllegalArgumentException(
                            "El descuento porcentual no puede superar el 100%.");
                }

                break;

            case "MONTO_FIJO":

                if (descuento.compareTo(precioRegular) >= 0) {
                    throw new IllegalArgumentException(
                            "El descuento fijo debe ser menor al precio regular.");
                }

                break;

            case "PRECIO_PROMO":

                if (descuento.compareTo(precioRegular) > 0) {
                    throw new IllegalArgumentException(
                            "El precio promocional no puede superar el precio regular.");
                }

                break;

            default:

                throw new IllegalArgumentException(
                        "Tipo de descuento no válido.");
        }

        if (descuento.scale() > 2) {
            throw new IllegalArgumentException(
                    "El valor del descuento admite como máximo dos decimales.");
        }

        if (o.getFechaInicio() == null
                || o.getFechaFin() == null) {

            throw new IllegalArgumentException(
                    "Las fechas de inicio y fin son obligatorias.");
        }

        if (o.getFechaFin().isBefore(o.getFechaInicio())) {
            throw new IllegalArgumentException(
                    "La fecha final no puede ser anterior a la fecha inicial.");
        }

        if (o.getCuposDisponibles() != null
                && (o.getCuposDisponibles() < 0
                || o.getCuposDisponibles() > 500)) {

            throw new IllegalArgumentException(
                    "Los cupos disponibles deben estar entre 0 y 500.");
        }

        if (o.getCodigoCupon() != null) {
            validarLongitud(o.getCodigoCupon(), 20, "Código del cupón");
        }
    }

    // =====================================================
    // NORMALIZAR TIPO DE DESCUENTO
    // =====================================================

    private String normalizarTipoDescuento(String tipo) {

        if (tipo == null) {
            throw new IllegalArgumentException(
                    "El tipo de descuento es obligatorio.");
        }

        String valor = tipo.trim().toUpperCase(Locale.ROOT);

        switch (valor) {

            case "PORCENTAJE":
                return "PORCENTAJE";

            case "MONTO":
            case "MONTO_FIJO":
                return "MONTO_FIJO";

            case "PRECIO_PROMO":
                return "PRECIO_PROMO";

            default:
                throw new IllegalArgumentException(
                        "Tipo de descuento no válido: " + tipo);
        }
    }

    // =====================================================
    // INSERTAR PAQUETE
    // =====================================================

    private int insertarPaquete(
            Connection conn,
            PaqueteCurso p) throws SQLException {

        String sql = """
            INSERT INTO paquetes_curso (
                codigo_paquete,
                nombre,
                categoria_licencia,
                modalidad,
                estado,
                etiqueta_comercial,
                descripcion,
                horas_teoricas,
                horas_practicas,
                horas_circuito,
                horas_via_publica,
                tipo_transmision,
                incluye_simulador,
                incluye_examen_medico,
                precio_total,
                activo
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

        try (PreparedStatement ps = conn.prepareStatement(
                sql,
                Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, p.getCodigoPaquete().trim());
            ps.setString(2, p.getNombre().trim());
            ps.setString(3, p.getCategoriaLicencia().trim());
            ps.setString(4, p.getModalidad().trim());
            ps.setString(5, p.getEstado().trim());

            ps.setString(6, p.getEtiquetaComercial());
            ps.setString(7, p.getDescripcion());

            ps.setInt(8, valor(p.getHorasTeoricas()));
            ps.setInt(9, valor(p.getHorasPracticas()));
            ps.setInt(10, valor(p.getHorasCircuito()));
            ps.setInt(11, valor(p.getHorasViaPublica()));

            ps.setString(12, p.getTipoTransmision());
            ps.setString(13, p.getIncluyeSimulador());
            ps.setString(14, p.getIncluyeExamenMedico());

            ps.setBigDecimal(15, p.getPrecioTotal());

            // El estado determina si el paquete está activo.
            boolean activo = "Activo".equalsIgnoreCase(
                    p.getEstado().trim());

            ps.setBoolean(16, activo);

            ps.executeUpdate();

            try (ResultSet rs = ps.getGeneratedKeys()) {

                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }

        throw new SQLException(
                "No se pudo obtener el ID del paquete registrado.");
    }

    // =====================================================
    // INSERTAR OFERTA
    // =====================================================

    private void insertarOferta(
            Connection conn,
            Oferta o) throws SQLException {

        String sql = """
            INSERT INTO ofertas (
                id_paquete,
                titulo,
                descripcion,
                tipo_descuento,
                valor_descuento,
                fecha_inicio,
                fecha_fin,
                activa,
                codigo_cupon,
                cupos_disponibles,
                condiciones
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

        try (PreparedStatement ps = conn.prepareStatement(sql)) {

            if (o.getIdPaquete() != null) {
                ps.setInt(1, o.getIdPaquete());
            } else {
                ps.setNull(1, Types.INTEGER);
            }

            ps.setString(2, o.getTitulo().trim());
            ps.setString(3, o.getDescripcion());

            ps.setString(
                    4,
                    normalizarTipoDescuento(o.getTipoDescuento())
            );

            ps.setBigDecimal(5, o.getValorDescuento());

            ps.setDate(6, Date.valueOf(o.getFechaInicio()));
            ps.setDate(7, Date.valueOf(o.getFechaFin()));

            ps.setBoolean(8, Boolean.TRUE.equals(o.getActiva()));

            if (o.getCodigoCupon() != null
                    && !o.getCodigoCupon().trim().isEmpty()) {

                ps.setString(
                        9,
                        o.getCodigoCupon().trim().toUpperCase(Locale.ROOT)
                );

            } else {
                ps.setNull(9, Types.VARCHAR);
            }

            if (o.getCuposDisponibles() != null) {
                ps.setInt(10, o.getCuposDisponibles());
            } else {
                ps.setNull(10, Types.INTEGER);
            }

            ps.setString(11, o.getCondiciones());

            ps.executeUpdate();
        }
    }

    // =====================================================
    // REGISTRAR PAQUETE INDIVIDUAL
    // =====================================================

    public void registrarPaquete(PaqueteCurso paquete) throws Exception {

        validarPaquete(paquete);

        try (Connection conn = dataSourceConfig.getConnection()) {

            int id = insertarPaquete(conn, paquete);

            paquete.setIdPaquete(id);
        }
    }

    // =====================================================
    // REGISTRAR OFERTA INDIVIDUAL
    // =====================================================

    public void registrarOferta(Oferta oferta) throws Exception {

        if (oferta == null) {
            throw new IllegalArgumentException(
                    "La oferta no puede ser nula.");
        }

        if (oferta.getIdPaquete() == null
                || oferta.getIdPaquete() <= 0) {

            throw new IllegalArgumentException(
                    "La oferta debe estar vinculada a un paquete válido.");
        }

        try (Connection conn = dataSourceConfig.getConnection()) {

            // Obtener el precio real del paquete seleccionado.
            BigDecimal precioRegular = obtenerPrecioPaquete(
                    conn,
                    oferta.getIdPaquete()
            );

            // Validar descuento contra ese precio.
            validarOferta(oferta, precioRegular);

            insertarOferta(conn, oferta);
        }
    }

    // =====================================================
    // OBTENER PRECIO DEL PAQUETE
    // =====================================================

    private BigDecimal obtenerPrecioPaquete(
            Connection conn,
            Integer idPaquete) throws SQLException {

        String sql = """
            SELECT precio_total
            FROM paquetes_curso
            WHERE id_paquete = ?
            """;

        try (PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idPaquete);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return rs.getBigDecimal("precio_total");
                }
            }
        }

        throw new IllegalArgumentException(
                "El paquete seleccionado no existe en MySQL.");
    }

    // =====================================================
    // LISTAR PAQUETES
    // =====================================================

    public List<PaqueteCurso> listarPaquetes() throws Exception {

        List<PaqueteCurso> lista = new ArrayList<>();

        String sql = """
            SELECT *
            FROM paquetes_curso
            ORDER BY id_paquete DESC
            """;

        try (Connection conn = dataSourceConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {

                PaqueteCurso p = new PaqueteCurso();

                p.setIdPaquete(rs.getInt("id_paquete"));
                p.setCodigoPaquete(rs.getString("codigo_paquete"));
                p.setNombre(rs.getString("nombre"));
                p.setCategoriaLicencia(
                        rs.getString("categoria_licencia"));

                p.setModalidad(rs.getString("modalidad"));

                p.setEtiquetaComercial(
                        rs.getString("etiqueta_comercial"));

                p.setDescripcion(rs.getString("descripcion"));

                p.setHorasTeoricas(rs.getInt("horas_teoricas"));
                p.setHorasPracticas(rs.getInt("horas_practicas"));
                p.setHorasCircuito(rs.getInt("horas_circuito"));
                p.setHorasViaPublica(rs.getInt("horas_via_publica"));

                p.setTipoTransmision(
                        rs.getString("tipo_transmision"));

                p.setIncluyeSimulador(
                        rs.getString("incluye_simulador"));

                p.setIncluyeExamenMedico(
                        rs.getString("incluye_examen_medico"));

                p.setPrecioTotal(rs.getBigDecimal("precio_total"));

                // Mantener el estado original, incluyendo Borrador.
                p.setActivo(rs.getBoolean("activo"));
                p.setEstado(rs.getString("estado"));

                lista.add(p);
            }
        }

        return lista;
    }

    // =====================================================
    // LISTAR OFERTAS
    // =====================================================

    public List<Oferta> listarOfertas() throws Exception {

        List<Oferta> lista = new ArrayList<>();

        String sql = """
            SELECT *
            FROM ofertas
            ORDER BY id_oferta DESC
            """;

        try (Connection conn = dataSourceConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {

                Oferta o = new Oferta();

                o.setIdOferta(rs.getInt("id_oferta"));

                int idPaquete = rs.getInt("id_paquete");

                o.setIdPaquete(
                        rs.wasNull() ? null : idPaquete
                );

                o.setTitulo(rs.getString("titulo"));
                o.setDescripcion(rs.getString("descripcion"));

                o.setTipoDescuento(
                        rs.getString("tipo_descuento"));

                o.setValorDescuento(
                        rs.getBigDecimal("valor_descuento"));

                Date inicio = rs.getDate("fecha_inicio");
                Date fin = rs.getDate("fecha_fin");

                o.setFechaInicio(
                        inicio != null
                        ? inicio.toLocalDate()
                        : null
                );

                o.setFechaFin(
                        fin != null
                        ? fin.toLocalDate()
                        : null
                );

                o.setActiva(rs.getBoolean("activa"));

                o.setCodigoCupon(
                        rs.getString("codigo_cupon"));

                int cupos = rs.getInt("cupos_disponibles");

                o.setCuposDisponibles(
                        rs.wasNull() ? null : cupos
                );

                o.setCondiciones(
                        rs.getString("condiciones"));

                lista.add(o);
            }
        }

        return lista;
    }

    // =====================================================
    // UTILIDADES
    // =====================================================

    private int valor(Integer numero) {
        return numero != null ? numero : 0;
    }

    private boolean vacio(String texto) {
        return texto == null || texto.trim().isEmpty();
    }

    private void validarLongitud(
            String texto,
            int maximo,
            String campo) {

        if (texto != null && texto.length() > maximo) {
            throw new IllegalArgumentException(
                    campo + " no puede superar los "
                    + maximo + " caracteres.");
        }
    }
}
