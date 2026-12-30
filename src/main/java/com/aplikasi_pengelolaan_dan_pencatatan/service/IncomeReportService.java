package com.aplikasi_pengelolaan_dan_pencatatan.service;

import com.aplikasi_pengelolaan_dan_pencatatan.Database;
import com.aplikasi_pengelolaan_dan_pencatatan.model.MonthlyIncomeReport;

import java.sql.SQLException;
import java.time.YearMonth;
import java.time.ZoneId;

public final class IncomeReportService {

    public MonthlyIncomeReport getMonthlyReport(YearMonth period) {
        if (period == null) {
            throw new IllegalArgumentException("Bulan dan tahun laporan wajib dipilih.");
        }
        var start = period.atDay(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toString();
        var end = period.plusMonths(1).atDay(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toString();
        try (var connection = Database.getConnection();
             var statement = connection.prepareStatement("""
                     SELECT COALESCE(SUM(total_amount), 0), COUNT(*)
                     FROM orders
                     WHERE status = 'LUNAS' AND paid_at >= ? AND paid_at < ?
                     """)) {
            statement.setString(1, start);
            statement.setString(2, end);
            try (var result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new SQLException("Hasil laporan pendapatan tidak ditemukan.");
                }
                return new MonthlyIncomeReport(period, result.getLong(1), result.getLong(2));
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Gagal memuat laporan pendapatan bulanan.", exception);
        }
    }
}
