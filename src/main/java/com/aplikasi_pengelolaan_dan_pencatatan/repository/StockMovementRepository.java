package com.aplikasi_pengelolaan_dan_pencatatan.repository;

import com.aplikasi_pengelolaan_dan_pencatatan.model.MovementType;
import com.aplikasi_pengelolaan_dan_pencatatan.model.StockMovement;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public final class StockMovementRepository {

    private StockMovementRepository() {
    }

    public static void insert(
            Connection connection,
            long productId,
            MovementType type,
            int quantity,
            String reference,
            String note,
            String createdAt) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                INSERT INTO stock_movements
                    (product_id, movement_type, quantity, reference, note, created_at)
                VALUES (?, ?, ?, ?, ?, ?)
                """)) {
            statement.setLong(1, productId);
            statement.setString(2, type.name());
            statement.setInt(3, quantity);
            statement.setString(4, reference);
            statement.setString(5, note);
            statement.setString(6, createdAt);
            statement.executeUpdate();
        }
    }

    public static List<StockMovement> findRecent(Connection connection, int limit) throws SQLException {
        List<StockMovement> movements = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT m.id, m.product_id, p.name, m.movement_type, m.quantity,
                       m.reference, m.note, m.created_at
                FROM stock_movements m
                JOIN products p ON p.id = m.product_id
                ORDER BY m.created_at DESC, m.id DESC
                LIMIT ?
                """)) {
            statement.setInt(1, limit);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    movements.add(new StockMovement(
                            result.getLong("id"),
                            result.getLong("product_id"),
                            result.getString("name"),
                            MovementType.valueOf(result.getString("movement_type")),
                            result.getInt("quantity"),
                            result.getString("reference"),
                            result.getString("note"),
                            result.getString("created_at")));
                }
            }
        }
        return movements;
    }
}
