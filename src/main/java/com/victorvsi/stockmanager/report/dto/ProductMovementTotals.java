package com.victorvsi.stockmanager.report.dto;

import com.victorvsi.stockmanager.product.entity.Unit;
import java.math.BigDecimal;
import java.util.UUID;

public record ProductMovementTotals(
        UUID productId,
        String name,
        String sku,
        Unit unit,
        long entryCount,
        BigDecimal entryQuantity,
        long exitCount,
        BigDecimal exitQuantity) {}
