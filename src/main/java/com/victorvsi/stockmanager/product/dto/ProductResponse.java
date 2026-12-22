package com.victorvsi.stockmanager.product.dto;

import com.victorvsi.stockmanager.category.entity.Category;
import com.victorvsi.stockmanager.product.entity.Product;
import com.victorvsi.stockmanager.product.entity.Unit;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ProductResponse(
        UUID id,
        String name,
        String description,
        String sku,
        Unit unit,
        BigDecimal currentStock,
        BigDecimal minimumStock,
        CategorySummary category,
        boolean active,
        Instant createdAt,
        Instant updatedAt) {

    public static ProductResponse from(Product product) {
        return new ProductResponse(
                product.getId(),
                product.getName(),
                product.getDescription(),
                product.getSku(),
                product.getUnit(),
                product.getCurrentStock(),
                product.getMinimumStock(),
                CategorySummary.from(product.getCategory()),
                product.isActive(),
                product.getCreatedAt(),
                product.getUpdatedAt());
    }

    public record CategorySummary(UUID id, String name) {

        static CategorySummary from(Category category) {
            return new CategorySummary(category.getId(), category.getName());
        }
    }
}
