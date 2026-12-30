package com.aplikasi_pengelolaan_dan_pencatatan.service;

import com.aplikasi_pengelolaan_dan_pencatatan.Database;
import com.aplikasi_pengelolaan_dan_pencatatan.model.MonthlyIncomeReport;
import com.aplikasi_pengelolaan_dan_pencatatan.model.OrderReceipt;
import com.aplikasi_pengelolaan_dan_pencatatan.repository.OrderRepository;

import java.sql.SQLException;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;

public final class IncomeReportService {

    public MonthlyIncomeReport getMonthlyReport(YearMonth period) {
        validatePeriod(period);
        var start = periodStart(period);
        var end = periodStart(period.plusMonths(1));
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

    public List<OrderReceipt> getPaidOrders(YearMonth period) {
        validatePeriod(period);
        try (var connection = Database.getConnection()) {
            return OrderRepository.findPaidInPeriod(
                    connection, periodStart(period), periodStart(period.plusMonths(1)));
        } catch (SQLException exception) {
            throw new IllegalStateException("Gagal memuat transaksi lunas bulanan.", exception);
        }
    }

    private static String periodStart(YearMonth period) {
        return period.atDay(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toString();
    }

    private static void validatePeriod(YearMonth period) {
        if (period == null) {
            throw new IllegalArgumentException("Bulan dan tahun laporan wajib dipilih.");
        }
    }
}
