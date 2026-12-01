package com.smartreservation.server.db;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/** Creates JDBC connections. Settings come from environment variables, with defaults for the Docker setup. */
public final class Database {

    private static final String URL = env("SRMS_DB_URL", "jdbc:postgresql://localhost:5432/srms");
    private static final String USER = env("SRMS_DB_USER", "srms");
    private static final String PASSWORD = env("SRMS_DB_PASSWORD", "change_me_postgres");

    private Database() {
    }

    /** Each caller gets its own connection and must close it. */
    public static Connection connect() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    /** Runs schema.sql from the classpath. Safe to call more than once. */
    public static void initSchema() throws SQLException, IOException {
        try (InputStream in = Database.class.getResourceAsStream("/schema.sql")) {
            if (in == null) {
                throw new IOException("schema.sql not found on the classpath");
            }
            String sql = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            try (Connection c = connect(); Statement s = c.createStatement()) {
                s.execute(sql);
            }
        }
    }

    private static String env(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }
}