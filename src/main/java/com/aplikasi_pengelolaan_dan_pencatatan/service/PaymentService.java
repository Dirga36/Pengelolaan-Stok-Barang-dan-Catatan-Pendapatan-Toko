package com.aplikasi_pengelolaan_dan_pencatatan.service;

import com.aplikasi_pengelolaan_dan_pencatatan.Database;
import com.aplikasi_pengelolaan_dan_pencatatan.model.MovementType;
import com.aplikasi_pengelolaan_dan_pencatatan.model.OrderReceipt;
import com.aplikasi_pengelolaan_dan_pencatatan.repository.OrderRepository;
import com.aplikasi_pengelolaan_dan_pencatatan.repository.ProductRepository;
import com.aplikasi_pengelolaan_dan_pencatatan.repository.StockMovementRepository;

import java.sql.SQLException;

public final class PaymentService {

    public OrderReceipt confirmPayment(long orderId) {
        if (orderId <= 0) {
            throw new IllegalArgumentException("Pesanan tidak valid.");
        }
        try {
            return Database.inTransaction(connection -> {
                String paidAt = Database.timestampNow();
                if (!OrderRepository.markPaid(connection, orderId, paidAt)) {
                    var existing = OrderRepository.findById(connection, orderId)
                            .orElseThrow(() -> new IllegalArgumentException("Pesanan tidak ditemukan."));
                    throw new IllegalStateException(
                            "Pesanan berstatus " + existing.status() + " dan tidak dapat dikonfirmasi.");
                }

                var items = OrderRepository.findItems(connection, orderId);
                if (items.isEmpty()) {
                    throw new IllegalStateException("Pesanan tidak memiliki barang.");
                }
                for (var item : items) {
                    if (!ProductRepository.decreaseStock(
                            connection, item.productId(), item.quantity(), paidAt)) {
                        var currentProduct = ProductRepository.findById(connection, item.productId())
                                .orElseThrow(() -> new IllegalStateException("Barang pesanan tidak ditemukan."));
                        throw new IllegalStateException(
                                "Stok " + currentProduct.name() + " tidak mencukupi saat pembayaran. "
                                        + "Sisa stok: " + currentProduct.stock() + ".");
                    }
                    StockMovementRepository.insert(
                            connection, item.productId(), MovementType.KELUAR, item.quantity(),
                            "PESANAN-" + orderId, "Pembayaran pesanan lunas", paidAt);
                }
                return OrderRepository.findById(connection, orderId).orElseThrow(
                        () -> new SQLException("Pesanan yang dibayar tidak ditemukan."));
            });
        } catch (SQLException exception) {
            throw new IllegalStateException("Gagal mengonfirmasi pembayaran.", exception);
        }
    }
}
