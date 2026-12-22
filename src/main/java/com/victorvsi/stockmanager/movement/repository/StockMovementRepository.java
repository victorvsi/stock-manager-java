package com.victorvsi.stockmanager.movement.repository;

import com.victorvsi.stockmanager.movement.entity.StockMovement;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.repository.Repository;

// Extends Repository instead of JpaRepository to leave out update and delete methods.
public interface StockMovementRepository extends Repository<StockMovement, UUID> {

    StockMovement saveAndFlush(StockMovement movement);

    @EntityGraph(attributePaths = {"product", "supplier"})
    Optional<StockMovement> findById(UUID id);

    @EntityGraph(attributePaths = {"product", "supplier"})
    Page<StockMovement> findAll(Specification<StockMovement> specification, Pageable pageable);
}
