package com.aplikasi_pengelolaan_dan_pencatatan.service;

import com.aplikasi_pengelolaan_dan_pencatatan.Database;
import com.aplikasi_pengelolaan_dan_pencatatan.model.StockMovement;
import com.aplikasi_pengelolaan_dan_pencatatan.repository.StockMovementRepository;

import java.sql.SQLException;
import java.util.List;

public final class StockMovementService {

    public List<StockMovement> getRecentMovements(int limit) {
        if (limit <= 0) {
            throw new IllegalArgumentException("Batas riwayat harus lebih dari 0.");
        }
        try (var connection = Database.getConnection()) {
            return StockMovementRepository.findRecent(connection, limit);
        } catch (SQLException exception) {
            throw new IllegalStateException("Gagal memuat riwayat mutasi stok.", exception);
        }
    }
}
