package com.aplikasi_pengelolaan_dan_pencatatan.repository;

import com.aplikasi_pengelolaan_dan_pencatatan.model.Product;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class ProductRepository {

    private ProductRepository() {
    }

    public static Optional<Product> findById(Connection connection, long id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT id, code, name, selling_price, stock FROM products WHERE id = ?")) {
            statement.setLong(1, id);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(readProduct(result)) : Optional.empty();
            }
        }
    }

    public static Optional<Product> findByCode(Connection connection, String code) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT id, code, name, selling_price, stock FROM products WHERE code = ?")) {
            statement.setString(1, code);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(readProduct(result)) : Optional.empty();
            }
        }
    }

    public static List<Product> findAll(Connection connection) throws SQLException {
        List<Product> products = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT id, code, name, selling_price, stock FROM products ORDER BY name COLLATE NOCASE, id");
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                products.add(readProduct(result));
            }
        }
        return products;
    }

    public static Product insert(
            Connection connection,
            String code,
            String name,
            long sellingPrice,
            int stock,
            String timestamp) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                INSERT INTO products (code, name, selling_price, stock, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?)
                """)) {
            statement.setString(1, code);
            statement.setString(2, name);
            statement.setLong(3, sellingPrice);
            statement.setInt(4, stock);
            statement.setString(5, timestamp);
            statement.setString(6, timestamp);
            statement.executeUpdate();
        }
        return findByCode(connection, code).orElseThrow(
                () -> new SQLException("Barang yang baru dibuat tidak ditemukan."));
    }

    public static boolean increaseStock(Connection connection, long id, int quantity, String timestamp)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                UPDATE products
                SET stock = stock + ?, updated_at = ?
                WHERE id = ? AND stock <= 2147483647 - ?
                """)) {
            statement.setInt(1, quantity);
            statement.setString(2, timestamp);
            statement.setLong(3, id);
            statement.setInt(4, quantity);
            return statement.executeUpdate() == 1;
        }
    }

    public static boolean decreaseStock(Connection connection, long id, int quantity, String timestamp)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                UPDATE products
                SET stock = stock - ?, updated_at = ?
                WHERE id = ? AND stock >= ?
                """)) {
            statement.setInt(1, quantity);
            statement.setString(2, timestamp);
            statement.setLong(3, id);
            statement.setInt(4, quantity);
            return statement.executeUpdate() == 1;
        }
    }

    private static Product readProduct(ResultSet result) throws SQLException {
        return new Product(
                result.getLong("id"),
                result.getString("code"),
                result.getString("name"),
                result.getLong("selling_price"),
                result.getInt("stock"));
    }
}
