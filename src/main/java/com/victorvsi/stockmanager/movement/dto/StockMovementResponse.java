package com.victorvsi.stockmanager.movement.dto;

import com.victorvsi.stockmanager.movement.entity.MovementType;
import com.victorvsi.stockmanager.movement.entity.StockMovement;
import com.victorvsi.stockmanager.product.entity.Product;
import com.victorvsi.stockmanager.supplier.entity.Supplier;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record StockMovementResponse(
        UUID id,
        MovementType type,
        BigDecimal quantity,
        String reason,
        ProductSummary product,
        SupplierSummary supplier,
        Instant createdAt) {

    public static StockMovementResponse from(StockMovement movement) {
        return new StockMovementResponse(
                movement.getId(),
                movement.getType(),
                movement.getQuantity(),
                movement.getReason(),
                ProductSummary.from(movement.getProduct()),
                movement.getSupplier() == null ? null : SupplierSummary.from(movement.getSupplier()),
                movement.getCreatedAt());
    }

    public record ProductSummary(UUID id, String name, String sku) {

        static ProductSummary from(Product product) {
            return new ProductSummary(product.getId(), product.getName(), product.getSku());
        }
    }

    public record SupplierSummary(UUID id, String name) {

        static SupplierSummary from(Supplier supplier) {
            return new SupplierSummary(supplier.getId(), supplier.getName());
        }
    }
}
