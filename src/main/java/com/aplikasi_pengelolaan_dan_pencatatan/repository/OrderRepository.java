package com.aplikasi_pengelolaan_dan_pencatatan.repository;

import com.aplikasi_pengelolaan_dan_pencatatan.model.OrderItem;
import com.aplikasi_pengelolaan_dan_pencatatan.model.OrderReceipt;
import com.aplikasi_pengelolaan_dan_pencatatan.model.OrderStatus;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class OrderRepository {

    private OrderRepository() {
    }

    public static OrderReceipt insert(Connection connection, String orderNumber, long total, String createdAt)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                INSERT INTO orders (order_number, status, total_amount, created_at)
                VALUES (?, 'MENUNGGU_PEMBAYARAN', ?, ?)
                """)) {
            statement.setString(1, orderNumber);
            statement.setLong(2, total);
            statement.setString(3, createdAt);
            statement.executeUpdate();
        }
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("SELECT last_insert_rowid()")) {
            if (!result.next()) {
                throw new SQLException("ID pesanan yang baru dibuat tidak ditemukan.");
            }
            return new OrderReceipt(
                    result.getLong(1),
                    orderNumber,
                    OrderStatus.MENUNGGU_PEMBAYARAN,
                    total,
                    createdAt,
                    null);
        }
    }

    public static Optional<OrderReceipt> findById(Connection connection, long id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT id, order_number, status, total_amount, created_at, paid_at
                FROM orders WHERE id = ?
                """)) {
            statement.setLong(1, id);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    return Optional.empty();
                }
                return Optional.of(new OrderReceipt(
                        result.getLong("id"),
                        result.getString("order_number"),
                        OrderStatus.valueOf(result.getString("status")),
                        result.getLong("total_amount"),
                        result.getString("created_at"),
                        result.getString("paid_at")));
            }
        }
    }

    public static List<OrderReceipt> findAll(Connection connection, OrderStatus status) throws SQLException {
        List<OrderReceipt> orders = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT id, order_number, status, total_amount, created_at, paid_at
                FROM orders
                WHERE (? IS NULL OR status = ?)
                ORDER BY created_at DESC, id DESC
                """)) {
            String statusValue = status == null ? null : status.name();
            statement.setString(1, statusValue);
            statement.setString(2, statusValue);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    orders.add(new OrderReceipt(
                            result.getLong("id"),
                            result.getString("order_number"),
                            OrderStatus.valueOf(result.getString("status")),
                            result.getLong("total_amount"),
                            result.getString("created_at"),
                            result.getString("paid_at")));
                }
            }
        }
        return orders;
    }

    public static List<OrderReceipt> findPaidInPeriod(
            Connection connection, String start, String end) throws SQLException {
        List<OrderReceipt> orders = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT id, order_number, status, total_amount, created_at, paid_at
                FROM orders
                WHERE status = 'LUNAS' AND paid_at >= ? AND paid_at < ?
                ORDER BY paid_at DESC, id DESC
                """)) {
            statement.setString(1, start);
            statement.setString(2, end);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    orders.add(new OrderReceipt(
                            result.getLong("id"),
                            result.getString("order_number"),
                            OrderStatus.valueOf(result.getString("status")),
                            result.getLong("total_amount"),
                            result.getString("created_at"),
                            result.getString("paid_at")));
                }
            }
        }
        return orders;
    }

    public static void insertItem(Connection connection, long orderId, OrderItem item) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                INSERT INTO order_items (order_id, product_id, product_name, unit_price, quantity, subtotal)
                VALUES (?, ?, ?, ?, ?, ?)
                """)) {
            statement.setLong(1, orderId);
            statement.setLong(2, item.productId());
            statement.setString(3, item.productName());
            statement.setLong(4, item.unitPrice());
            statement.setInt(5, item.quantity());
            statement.setLong(6, item.subtotal());
            statement.executeUpdate();
        }
    }

    public static List<OrderItem> findItems(Connection connection, long orderId) throws SQLException {
        List<OrderItem> items = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT product_id, product_name, unit_price, quantity, subtotal
                FROM order_items WHERE order_id = ? ORDER BY id
                """)) {
            statement.setLong(1, orderId);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    items.add(new OrderItem(
                            result.getLong("product_id"),
                            result.getString("product_name"),
                            result.getLong("unit_price"),
                            result.getInt("quantity"),
                            result.getLong("subtotal")));
                }
            }
        }
        return items;
    }

    public static boolean markPaid(Connection connection, long orderId, String paidAt) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                UPDATE orders SET status = 'LUNAS', paid_at = ?
                WHERE id = ? AND status = 'MENUNGGU_PEMBAYARAN'
                """)) {
            statement.setString(1, paidAt);
            statement.setLong(2, orderId);
            return statement.executeUpdate() == 1;
        }
    }

    public static boolean cancel(Connection connection, long orderId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                UPDATE orders SET status = 'BATAL'
                WHERE id = ? AND status = 'MENUNGGU_PEMBAYARAN'
                """)) {
            statement.setLong(1, orderId);
            return statement.executeUpdate() == 1;
        }
    }
}
