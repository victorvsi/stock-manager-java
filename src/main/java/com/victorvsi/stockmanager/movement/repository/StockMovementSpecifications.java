package com.victorvsi.stockmanager.movement.repository;

import com.victorvsi.stockmanager.common.time.PeriodQuery.Period;
import com.victorvsi.stockmanager.movement.dto.StockMovementFilter;
import com.victorvsi.stockmanager.movement.entity.StockMovement;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

public final class StockMovementSpecifications {

    private StockMovementSpecifications() {}

    /** {@code productId} may be {@code null} to include every product. */
    public static Specification<StockMovement> matching(UUID productId, StockMovementFilter filter, Period period) {
        return (movement, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(builder.greaterThanOrEqualTo(movement.get("createdAt"), period.start()));
            predicates.add(builder.lessThan(movement.get("createdAt"), period.end()));
            if (productId != null) {
                predicates.add(builder.equal(movement.get("product").get("id"), productId));
            }
            if (filter.type() != null) {
                predicates.add(builder.equal(movement.get("type"), filter.type()));
            }
            if (filter.supplierId() != null) {
                predicates.add(builder.equal(movement.get("supplier").get("id"), filter.supplierId()));
            }
            return builder.and(predicates.toArray(Predicate[]::new));
        };
    }
}
