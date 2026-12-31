package com.aplikasi_pengelolaan_dan_pencatatan;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.time.format.DateTimeFormatterBuilder;

public final class Database {

    private static final int SCHEMA_VERSION = 1;
    private static final String SCHEMA_RESOURCE = "/db/migration/V1__initial_schema.sql";
    private static final java.time.format.DateTimeFormatter TIMESTAMP_FORMAT =
            new DateTimeFormatterBuilder().appendInstant(3).toFormatter();

    private Database() {
    }

    public static Path getDatabasePath() {
        String configuredPath = System.getProperty("app.database.path");
        if (configuredPath == null || configuredPath.isBlank()) {
            configuredPath = System.getenv("APP_DATABASE_PATH");
        }
        if (configuredPath == null || configuredPath.isBlank()) {
            String localAppData = System.getenv("LOCALAPPDATA");
            if (localAppData == null || localAppData.isBlank()) {
                throw new IllegalStateException(
                        "LOCALAPPDATA tidak tersedia. Atur app.database.path atau APP_DATABASE_PATH.");
            }
            return Path.of(localAppData, "KelolaToko", "database.db").toAbsolutePath();
        }
        return Path.of(configuredPath).toAbsolutePath();
    }

    public static String timestampNow() {
        return TIMESTAMP_FORMAT.format(Instant.now());
    }

    public static Connection getConnection() throws SQLException {
        Path databasePath = getDatabasePath();
        try {
            Path parent = databasePath.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
        } catch (IOException exception) {
            throw new SQLException("Tidak dapat membuat direktori database.", exception);
        }

        Connection connection = DriverManager.getConnection("jdbc:sqlite:" + databasePath);
        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");
            statement.execute("PRAGMA busy_timeout = 5000");
            return connection;
        } catch (SQLException exception) {
            connection.close();
            throw exception;
        }
    }

    public static void initializeSchema() throws SQLException {
        try (Connection connection = getConnection()) {
            connection.setAutoCommit(false);
            try {
                int currentVersion;
                try (Statement statement = connection.createStatement();
                     ResultSet result = statement.executeQuery("PRAGMA user_version")) {
                    if (!result.next()) {
                        throw new SQLException("Versi skema SQLite tidak dapat dibaca.");
                    }
                    currentVersion = result.getInt(1);
                }

                if (currentVersion > SCHEMA_VERSION) {
                    throw new SQLException("Versi database lebih baru daripada versi aplikasi.");
                }
                if (currentVersion < 1) {
                    executeMigration(connection);
                    try (Statement statement = connection.createStatement()) {
                        statement.execute("PRAGMA user_version = 1");
                    }
                }
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackException) {
                    exception.addSuppressed(rollbackException);
                }
                throw exception;
            }
        }
    }

    private static void executeMigration(Connection connection) throws SQLException {
        try (InputStream input = Database.class.getResourceAsStream(SCHEMA_RESOURCE)) {
            if (input == null) {
                throw new SQLException("File migrasi database tidak ditemukan: " + SCHEMA_RESOURCE);
            }
            String sql = new String(input.readAllBytes(), StandardCharsets.UTF_8);
            try (Statement statement = connection.createStatement()) {
                for (String command : sql.split(";")) {
                    if (!command.isBlank()) {
                        statement.execute(command);
                    }
                }
            }
        } catch (IOException exception) {
            throw new SQLException("File migrasi database tidak dapat dibaca.", exception);
        }
    }

    public static void verifyConnection() throws SQLException {
        try (Connection connection = getConnection();
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("SELECT 1")) {
            if (!result.next() || result.getInt(1) != 1) {
                throw new SQLException("SQLite connection check returned an unexpected result.");
            }
        }

        System.out.println("SQLite connected successfully: " + getDatabasePath());
    }

    @FunctionalInterface
    public interface SqlWork<T> {
        T execute(Connection connection) throws SQLException;
    }

    public static <T> T inTransaction(SqlWork<T> work) throws SQLException {
        try (Connection connection = getConnection()) {
            connection.setAutoCommit(false);
            try {
                T result = work.execute(connection);
                connection.commit();
                return result;
            } catch (SQLException | RuntimeException exception) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackException) {
                    exception.addSuppressed(rollbackException);
                }
                throw exception;
            }
        }
    }
}
