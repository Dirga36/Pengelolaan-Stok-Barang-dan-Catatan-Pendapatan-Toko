package com.aplikasi_pengelolaan_dan_pencatatan;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public final class Database {

    private static final Path DATABASE_PATH = Path.of("database.db").toAbsolutePath();
    private static final String JDBC_URL = "jdbc:sqlite:" + DATABASE_PATH;

    private Database() {
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(JDBC_URL);
    }

    public static void verifyConnection() throws SQLException {
        try (Connection connection = getConnection();
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("SELECT 1")) {
            if (!result.next() || result.getInt(1) != 1) {
                throw new SQLException("SQLite connection check returned an unexpected result.");
            }
        }

        System.out.println("SQLite connected successfully: " + DATABASE_PATH);
    }
}
