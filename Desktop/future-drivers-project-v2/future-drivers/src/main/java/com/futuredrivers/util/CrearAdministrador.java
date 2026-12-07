package com.futuredrivers.util;

import com.futuredrivers.config.DataSourceConfig;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.Arrays;
import java.io.Console;

public class CrearAdministrador {

    public static void main(String[] args) throws Exception {

        Console consola = System.console();

        if (consola == null) {
            System.out.println(
                "Ejecuta esta clase desde una terminal para ingresar la contraseña."
            );
            return;
        }

        char[] caracteres = consola.readPassword(
            "Escribe la contraseña del administrador: "
        );

        String password = new String(caracteres);
        Arrays.fill(caracteres, '\0');

        String sql = """
            INSERT INTO usuarios
            (id_rol, dni, nombres, apellidos, email,
             password_hash, activo)
            VALUES (1, ?, ?, ?, ?, ?, 1)
        """;

        try (Connection conn = new DataSourceConfig().getConnection()) {

            String hash = PasswordUtil.generarHash(password);

            try (PreparedStatement ps = conn.prepareStatement(sql)) {

                ps.setString(1, "70496164");
                ps.setString(2, "Juan Carlos");
                ps.setString(3, "Soto Quispe");
                ps.setString(4, "admin@fd.com");
                ps.setString(5, hash);

                ps.executeUpdate();

                System.out.println(
                    "Administrador creado correctamente."
                );
            }

        } catch (Exception e) {
            System.err.println(
                "No se pudo crear el administrador: " + e.getMessage()
            );
            throw e;
        } finally {
            password = null;
        }
    }
}
