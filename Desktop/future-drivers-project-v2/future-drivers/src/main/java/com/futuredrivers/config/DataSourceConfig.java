package com.futuredrivers.config;

import jakarta.enterprise.context.ApplicationScoped;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

@ApplicationScoped
public class DataSourceConfig {

    private final String url;
    private final String user;
    private final String password;
    private final String initError;

    public DataSourceConfig() {
        Properties props = new Properties();
        String errorMessage = null;

        try (InputStream in = getClass().getClassLoader().getResourceAsStream("db.properties")) {
            if (in != null) {
                props.load(in);
            }
        } catch (IOException e) {
            errorMessage = "No se pudo cargar db.properties: " + e.getMessage();
        }

        this.url = envOrDefault(
                "DB_URL",
                props.getProperty("db.url", "jdbc:mysql://localhost:3306/future_drivers?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=America/Lima")
        );
        this.user = envOrDefault("DB_USER", props.getProperty("db.user", "root"));
        this.password = envOrDefault("DB_PASSWORD", props.getProperty("db.password", ""));

        if (errorMessage == null) {
            try {
                Class.forName("com.mysql.cj.jdbc.Driver");
            } catch (ClassNotFoundException e) {
                errorMessage = "Driver JDBC de MySQL (com.mysql.cj.jdbc.Driver) no encontrado: " + e.getMessage();
            }
        }

        this.initError = errorMessage;
    }

    private String envOrDefault(String envKey, String fallback) {
        String val = System.getenv(envKey);
        return (val != null && !val.isBlank()) ? val.trim() : fallback;
    }

    public Connection getConnection() throws SQLException {
        if (initError != null) {
            throw new SQLException(initError);
        }
        if (url == null || url.isBlank()) {
            throw new SQLException("La URL de conexión JDBC (DB_URL o db.url) no está configurada.");
        }
        return DriverManager.getConnection(url, user, password);
    }

    public String getUrl() {
        return url;
    }

    public String getUser() {
        return user;
    }
}