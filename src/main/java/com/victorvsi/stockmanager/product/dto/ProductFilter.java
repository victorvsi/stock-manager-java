package com.victorvsi.stockmanager.product.dto;

import static com.victorvsi.stockmanager.common.text.TextPatterns.OPTIONAL_TEXT;
import static com.victorvsi.stockmanager.common.text.TextPatterns.OPTIONAL_TEXT_MESSAGE;

import com.victorvsi.stockmanager.common.text.TextNormalizer;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import org.springframework.data.domain.Sort;

public record ProductFilter(
        @Schema(description = "Text contained in the name or SKU, ignoring case")
                @Size(max = 150)
                @Pattern(regexp = OPTIONAL_TEXT, message = OPTIONAL_TEXT_MESSAGE)
                String search,
        UUID categoryId,
        Boolean active,
        @Schema(defaultValue = "NAME") ProductSort sort,
        @Schema(defaultValue = "ASC") Sort.Direction direction) {

    public ProductFilter {
        search = TextNormalizer.optional(search);
        sort = sort == null ? ProductSort.NAME : sort;
        direction = direction == null ? Sort.Direction.ASC : direction;
    }
}
