package com.victorvsi.stockmanager.report.dto;

import java.util.List;

public record StockSummaryResponse(
        long activeProducts,
        long lowStockProducts,
        MovementCounts movements,
        List<ProductBalance> lowestStockProducts) {

    public record MovementCounts(long total, long entries, long exits) {

        public static MovementCounts of(long entries, long exits) {
            return new MovementCounts(entries + exits, entries, exits);
        }
    }
}
