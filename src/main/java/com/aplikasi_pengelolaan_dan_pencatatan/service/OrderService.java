package com.aplikasi_pengelolaan_dan_pencatatan.service;

import com.aplikasi_pengelolaan_dan_pencatatan.Database;
import com.aplikasi_pengelolaan_dan_pencatatan.model.OrderItem;
import com.aplikasi_pengelolaan_dan_pencatatan.model.OrderItemRequest;
import com.aplikasi_pengelolaan_dan_pencatatan.model.OrderReceipt;
import com.aplikasi_pengelolaan_dan_pencatatan.model.OrderStatus;
import com.aplikasi_pengelolaan_dan_pencatatan.repository.OrderRepository;
import com.aplikasi_pengelolaan_dan_pencatatan.repository.ProductRepository;

import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class OrderService {

    public List<OrderReceipt> listOrders() {
        return listOrders(null);
    }

    public List<OrderReceipt> listOrders(OrderStatus status) {
        try (var connection = Database.getConnection()) {
            return OrderRepository.findAll(connection, status);
        } catch (SQLException exception) {
            throw new IllegalStateException("Gagal memuat daftar pesanan.", exception);
        }
    }

    public List<OrderItem> getOrderItems(long orderId) {
        if (orderId <= 0) {
            throw new IllegalArgumentException("Pesanan tidak valid.");
        }
        try (var connection = Database.getConnection()) {
            if (OrderRepository.findById(connection, orderId).isEmpty()) {
                throw new IllegalArgumentException("Pesanan tidak ditemukan.");
            }
            return OrderRepository.findItems(connection, orderId);
        } catch (SQLException exception) {
            throw new IllegalStateException("Gagal memuat rincian pesanan.", exception);
        }
    }

    public OrderReceipt createOrder(List<OrderItemRequest> requestedItems) {
        if (requestedItems == null || requestedItems.isEmpty()) {
            throw new IllegalArgumentException("Pesanan harus memiliki minimal satu barang.");
        }
        Map<Long, Integer> quantities = new LinkedHashMap<>();
        for (OrderItemRequest requestedItem : requestedItems) {
            if (requestedItem == null || requestedItem.productId() <= 0) {
                throw new IllegalArgumentException("Barang pada pesanan tidak valid.");
            }
            if (requestedItem.quantity() <= 0) {
                throw new IllegalArgumentException("Jumlah barang harus lebih dari 0.");
            }
            try {
                quantities.merge(requestedItem.productId(), requestedItem.quantity(), Math::addExact);
            } catch (ArithmeticException exception) {
                throw new IllegalArgumentException("Jumlah barang pada pesanan terlalu besar.", exception);
            }
        }

        try {
            return Database.inTransaction(connection -> {
                List<OrderItem> items = new java.util.ArrayList<>();
                long total = 0;
                for (Map.Entry<Long, Integer> entry : quantities.entrySet()) {
                    var product = ProductRepository.findById(connection, entry.getKey())
                            .orElseThrow(() -> new IllegalArgumentException("Barang tidak ditemukan."));
                    int quantity = entry.getValue();
                    if (quantity > product.stock()) {
                        throw new IllegalArgumentException(
                                "Stok " + product.name() + " tidak mencukupi. Sisa stok: " + product.stock() + ".");
                    }
                    long subtotal;
                    try {
                        subtotal = Math.multiplyExact(product.sellingPrice(), quantity);
                        total = Math.addExact(total, subtotal);
                    } catch (ArithmeticException exception) {
                        throw new IllegalArgumentException("Total pesanan melebihi batas yang didukung.", exception);
                    }
                    items.add(new OrderItem(
                            product.id(), product.name(), product.sellingPrice(), quantity, subtotal));
                }

                String createdAt = Database.timestampNow();
                String orderNumber = "ORD-" + UUID.randomUUID().toString().toUpperCase(java.util.Locale.ROOT);
                OrderReceipt order = OrderRepository.insert(connection, orderNumber, total, createdAt);
                for (OrderItem item : items) {
                    OrderRepository.insertItem(connection, order.id(), item);
                }
                return order;
            });
        } catch (SQLException exception) {
            throw new IllegalStateException("Gagal menyimpan pesanan.", exception);
        }
    }

    public OrderReceipt cancelOrder(long orderId) {
        if (orderId <= 0) {
            throw new IllegalArgumentException("Pesanan tidak valid.");
        }
        try {
            return Database.inTransaction(connection -> {
                if (!OrderRepository.cancel(connection, orderId)) {
                    var existing = OrderRepository.findById(connection, orderId)
                            .orElseThrow(() -> new IllegalArgumentException("Pesanan tidak ditemukan."));
                    throw new IllegalStateException(
                            "Pesanan berstatus " + existing.status() + " dan tidak dapat dibatalkan.");
                }
                return OrderRepository.findById(connection, orderId).orElseThrow(
                        () -> new SQLException("Pesanan yang dibatalkan tidak ditemukan."));
            });
        } catch (SQLException exception) {
            throw new IllegalStateException("Gagal membatalkan pesanan.", exception);
        }
    }
}
