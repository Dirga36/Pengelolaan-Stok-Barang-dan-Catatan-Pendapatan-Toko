package com.aplikasi_pengelolaan_dan_pencatatan.service;

import com.aplikasi_pengelolaan_dan_pencatatan.Database;
import com.aplikasi_pengelolaan_dan_pencatatan.model.StockMovement;
import com.aplikasi_pengelolaan_dan_pencatatan.repository.StockMovementRepository;

import java.sql.SQLException;
import java.time.YearMonth;
import java.time.ZoneId;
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

    public List<StockMovement> getRecentStockIns(int limit) {
        if (limit <= 0) {
            throw new IllegalArgumentException("Batas riwayat harus lebih dari 0.");
        }
        try (var connection = Database.getConnection()) {
            return StockMovementRepository.findRecentStockIns(connection, limit);
        } catch (SQLException exception) {
            throw new IllegalStateException("Gagal memuat riwayat barang masuk.", exception);
        }
    }

    public List<StockMovement> getMovements(YearMonth period) {
        if (period == null) {
            throw new IllegalArgumentException("Bulan dan tahun pemeriksaan wajib dipilih.");
        }
        String start = periodStart(period);
        String end = periodStart(period.plusMonths(1));
        try (var connection = Database.getConnection()) {
            return StockMovementRepository.findInPeriod(connection, start, end);
        } catch (SQLException exception) {
            throw new IllegalStateException("Gagal memuat riwayat mutasi stok bulanan.", exception);
        }
    }

    private static String periodStart(YearMonth period) {
        return period.atDay(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toString();
    }
}
