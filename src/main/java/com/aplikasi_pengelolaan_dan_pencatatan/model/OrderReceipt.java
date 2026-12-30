package com.aplikasi_pengelolaan_dan_pencatatan.model;

public record OrderReceipt(
        long id,
        String orderNumber,
        OrderStatus status,
        long totalAmount,
        String createdAt,
        String paidAt) {
}
