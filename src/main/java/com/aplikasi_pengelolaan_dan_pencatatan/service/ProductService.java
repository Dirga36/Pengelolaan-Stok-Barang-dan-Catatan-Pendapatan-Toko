package com.aplikasi_pengelolaan_dan_pencatatan.service;

import com.aplikasi_pengelolaan_dan_pencatatan.Database;
import com.aplikasi_pengelolaan_dan_pencatatan.model.MovementType;
import com.aplikasi_pengelolaan_dan_pencatatan.model.Product;
import com.aplikasi_pengelolaan_dan_pencatatan.repository.ProductRepository;
import com.aplikasi_pengelolaan_dan_pencatatan.repository.StockMovementRepository;

import java.sql.SQLException;
import java.util.List;

public final class ProductService {

    public Product registerNewProduct(String code, String name, long sellingPrice, int openingStock) {
        String normalizedCode = requireText(code, "Kode barang wajib diisi.").toUpperCase(java.util.Locale.ROOT);
        String normalizedName = requireText(name, "Nama barang wajib diisi.");
        if (sellingPrice <= 0) {
            throw new IllegalArgumentException("Harga jual harus lebih dari Rp 0.");
        }
        requirePositive(openingStock);

        try {
            return Database.inTransaction(connection -> {
                if (ProductRepository.findByCode(connection, normalizedCode).isPresent()) {
                    throw new IllegalArgumentException("Kode barang sudah terdaftar.");
                }
                String timestamp = Database.timestampNow();
                Product product = ProductRepository.insert(
                        connection, normalizedCode, normalizedName, sellingPrice, openingStock, timestamp);
                StockMovementRepository.insert(
                        connection, product.id(), MovementType.MASUK, openingStock,
                        "RESTOK", "Stok awal barang", timestamp);
                return product;
            });
        } catch (SQLException exception) {
            throw new IllegalStateException("Gagal mendaftarkan barang.", exception);
        }
    }

    public Product restock(long productId, int quantity) {
        if (productId <= 0) {
            throw new IllegalArgumentException("Barang tidak valid.");
        }
        requirePositive(quantity);

        try {
            return Database.inTransaction(connection -> {
                Product product = ProductRepository.findById(connection, productId)
                        .orElseThrow(() -> new IllegalArgumentException("Barang tidak ditemukan."));
                String timestamp = Database.timestampNow();
                if (!ProductRepository.increaseStock(connection, productId, quantity, timestamp)) {
                    throw new IllegalArgumentException("Jumlah stok melebihi batas yang didukung.");
                }
                StockMovementRepository.insert(
                        connection, productId, MovementType.MASUK, quantity,
                        "RESTOK", "Penambahan stok barang", timestamp);
                return ProductRepository.findById(connection, productId).orElseThrow(
                        () -> new SQLException("Barang yang baru diperbarui tidak ditemukan."));
            });
        } catch (SQLException exception) {
            throw new IllegalStateException("Gagal menambahkan stok barang.", exception);
        }
    }

    public List<Product> listProducts() {
        try (var connection = Database.getConnection()) {
            return ProductRepository.findAll(connection);
        } catch (SQLException exception) {
            throw new IllegalStateException("Gagal memuat daftar barang.", exception);
        }
    }

    private static String requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }

    private static void requirePositive(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Jumlah barang harus lebih dari 0.");
        }
    }
}
