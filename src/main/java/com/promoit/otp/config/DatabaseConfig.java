package com.promoit.otp.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.stream.Collectors;

public class DatabaseConfig {
    private static final Logger log = LoggerFactory.getLogger(DatabaseConfig.class);

    private static final String URL = AppConfig.get("db.url");
    private static final String USER = AppConfig.get("db.username");
    private static final String PASSWORD = AppConfig.get("db.password");

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    public static void initSchema() {
        log.info("Initializing database schema");
        try (var is = DatabaseConfig.class.getClassLoader().getResourceAsStream("schema.sql");
             var reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
             Connection conn = getConnection();
             Statement st = conn.createStatement()) {

            String sql = reader.lines().collect(Collectors.joining("\n"));
            for (String statement : sql.split(";")) {
                String trimmed = statement.trim();
                if (!trimmed.isEmpty()) {
                    st.execute(trimmed);
                }
            }
            log.info("Database schema initialized successfully");
        } catch (Exception e) {
            throw new RuntimeException("Failed to initialize schema", e);
        }
    }
}
