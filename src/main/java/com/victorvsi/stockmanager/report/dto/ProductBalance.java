package com.victorvsi.stockmanager.report.dto;

import com.victorvsi.stockmanager.product.entity.Unit;
import java.math.BigDecimal;
import java.util.UUID;

public record ProductBalance(UUID productId, String name, String sku, Unit unit, BigDecimal currentStock) {}
