package com.victorvsi.stockmanager.supplier.dto;

import com.victorvsi.stockmanager.supplier.entity.Supplier;
import java.time.Instant;
import java.util.UUID;

public record SupplierResponse(
        UUID id,
        String name,
        String document,
        String email,
        String phone,
        boolean active,
        Instant createdAt,
        Instant updatedAt) {

    public static SupplierResponse from(Supplier supplier) {
        return new SupplierResponse(
                supplier.getId(),
                supplier.getName(),
                supplier.getDocument(),
                supplier.getEmail(),
                supplier.getPhone(),
                supplier.isActive(),
                supplier.getCreatedAt(),
                supplier.getUpdatedAt());
    }
}
