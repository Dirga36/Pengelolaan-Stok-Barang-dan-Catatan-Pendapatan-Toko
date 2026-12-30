package com.aplikasi_pengelolaan_dan_pencatatan.model;

public record StockMovement(
        long id,
        long productId,
        String productCode,
        String productName,
        MovementType type,
        int quantity,
        String reference,
        String note,
        String createdAt) {
}
