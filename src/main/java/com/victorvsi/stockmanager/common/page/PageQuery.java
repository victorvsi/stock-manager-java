package com.victorvsi.stockmanager.common.page;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

public record PageQuery(
        @Schema(defaultValue = "0", description = "Zero-based page number") @Min(0) @Max(MAX_PAGE)
        Integer page,

        @Schema(defaultValue = "20") @Min(1) @Max(MAX_SIZE) Integer size) {

    // Keeps page * size within the int offset supported by JPA.
    private static final int MAX_PAGE = 1_000_000;
    private static final int MAX_SIZE = 100;
    private static final int DEFAULT_SIZE = 20;

    public PageQuery {
        page = page == null ? 0 : page;
        size = size == null ? DEFAULT_SIZE : size;
    }

    /** The {@code id} is appended to the sort so that equal values keep the same order on every page. */
    public Pageable sortedBy(Sort.Direction direction, String property) {
        return PageRequest.of(page, size, Sort.by(direction, property).and(Sort.by(direction, "id")));
    }

    /** For queries that define their own order. */
    public Pageable unsorted() {
        return PageRequest.of(page, size);
    }
}
