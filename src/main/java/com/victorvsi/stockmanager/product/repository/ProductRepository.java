package com.victorvsi.stockmanager.product.repository;

import com.victorvsi.stockmanager.product.entity.Product;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<Product, UUID> {

    // Fetches categories in the same query (avoids N+1).
    @EntityGraph(attributePaths = "category")
    List<Product> findAllByOrderByNameAsc();

    boolean existsBySku(String sku);

    boolean existsBySkuAndIdNot(String sku, UUID id);
}
