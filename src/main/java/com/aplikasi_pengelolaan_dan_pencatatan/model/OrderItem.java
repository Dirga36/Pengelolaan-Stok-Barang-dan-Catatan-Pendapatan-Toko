package com.aplikasi_pengelolaan_dan_pencatatan.model;

public record OrderItem(
        long productId,
        String productName,
        long unitPrice,
        int quantity,
        long subtotal) {
}
