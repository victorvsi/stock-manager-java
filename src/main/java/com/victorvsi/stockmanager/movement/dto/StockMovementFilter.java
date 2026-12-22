package com.victorvsi.stockmanager.movement.dto;

import com.victorvsi.stockmanager.movement.entity.MovementType;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;
import org.springframework.data.domain.Sort;

public record StockMovementFilter(
        MovementType type,
        UUID supplierId,

        @Schema(defaultValue = "DESC", description = "Order by date")
        Sort.Direction direction) {

    public StockMovementFilter {
        direction = direction == null ? Sort.Direction.DESC : direction;
    }
}
