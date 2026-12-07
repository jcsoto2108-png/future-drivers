package com.futuredrivers.dao;

import com.futuredrivers.config.DataSourceConfig;
import com.futuredrivers.model.Usuario;
import com.futuredrivers.util.PasswordUtil;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

@ApplicationScoped
public class UsuarioDAO {

    @Inject
    private DataSourceConfig dataSourceConfig;

    public Usuario autenticar(String email, String password) throws Exception {

        if (email == null || email.isBlank()
                || password == null || password.isEmpty()) {
            return null;
        }

        String sql = """
            SELECT u.id_usuario,
                   u.nombres,
                   u.apellidos,
                   u.email,
                   u.password_hash,
                   r.nombre AS rol
            FROM usuarios u
            INNER JOIN roles r ON u.id_rol = r.id_rol
            WHERE u.email = ?
              AND u.activo = 1
            LIMIT 1
        """;

        try (Connection conn = dataSourceConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, email.trim());

            try (ResultSet rs = ps.executeQuery()) {

                if (!rs.next()) {
                    return null;
                }

                String hashGuardado = rs.getString("password_hash");

                if (hashGuardado == null || hashGuardado.isBlank()
                        || !PasswordUtil.verificar(password, hashGuardado)) {
                    return null;
                }

                Usuario usuario = new Usuario();

                usuario.setIdUsuario(rs.getLong("id_usuario"));
                usuario.setNombres(rs.getString("nombres"));
                usuario.setApellidos(rs.getString("apellidos"));
                usuario.setEmail(rs.getString("email"));
                usuario.setRol(rs.getString("rol"));

                return usuario;
            }
        }
    }
}
