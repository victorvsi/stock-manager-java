package com.victorvsi.stockmanager.category.repository;

import com.victorvsi.stockmanager.category.entity.Category;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CategoryRepository extends JpaRepository<Category, UUID> {

    List<Category> findAllByOrderByNameAsc();

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, UUID id);

    // JPQL avoids a compile-time dependency on the product package.
    @Query("select count(p) > 0 from Product p where p.category.id = :categoryId")
    boolean hasProducts(@Param("categoryId") UUID categoryId);
}
