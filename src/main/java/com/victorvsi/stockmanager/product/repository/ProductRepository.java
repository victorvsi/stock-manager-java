package com.victorvsi.stockmanager.product.repository;

import com.victorvsi.stockmanager.product.entity.Product;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<Product, UUID> {

    // Fetches categories in the same query (avoids N+1).
    @EntityGraph(attributePaths = "category")
    Page<Product> findAll(Specification<Product> specification, Pageable pageable);

    @EntityGraph(attributePaths = "category")
    @Query("select p from Product p where p.active = true and p.currentStock <= p.minimumStock")
    Page<Product> findLowStock(Pageable pageable);

    boolean existsBySku(String sku);

    boolean existsBySkuAndIdNot(String sku, UUID id);

    // Must be the first read of the product in the transaction: an already loaded entity is not refreshed.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Product p where p.id = :id")
    Optional<Product> findByIdForUpdate(@Param("id") UUID id);

    // JPQL avoids a compile-time dependency on the movement package.
    @Query("select count(m) > 0 from StockMovement m where m.product.id = :productId")
    boolean hasMovements(@Param("productId") UUID productId);
}
