package com.victorvsi.stockmanager.product.repository;

import com.victorvsi.stockmanager.product.dto.ProductFilter;
import com.victorvsi.stockmanager.product.entity.Product;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

public final class ProductSpecifications {

    private static final char ESCAPE = '\\';

    private ProductSpecifications() {}

    public static Specification<Product> matching(ProductFilter filter) {
        return (product, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (filter.search() != null) {
                String pattern = containsPattern(filter.search());
                predicates.add(builder.or(
                        builder.like(builder.lower(product.get("name")), pattern, ESCAPE),
                        builder.like(builder.lower(product.get("sku")), pattern, ESCAPE)));
            }
            if (filter.categoryId() != null) {
                predicates.add(builder.equal(product.get("category").get("id"), filter.categoryId()));
            }
            if (filter.active() != null) {
                predicates.add(builder.equal(product.get("active"), filter.active()));
            }
            return builder.and(predicates.toArray(Predicate[]::new));
        };
    }

    private static String containsPattern(String text) {
        String escaped = text.toLowerCase(Locale.ROOT).replaceAll("[\\\\%_]", "\\\\$0");
        return "%" + escaped + "%";
    }
}
