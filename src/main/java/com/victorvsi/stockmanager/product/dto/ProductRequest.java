package com.victorvsi.stockmanager.product.dto;

import static com.victorvsi.stockmanager.common.text.TextPatterns.OPTIONAL_TEXT;
import static com.victorvsi.stockmanager.common.text.TextPatterns.OPTIONAL_TEXT_MESSAGE;
import static com.victorvsi.stockmanager.common.text.TextPatterns.REQUIRED_TEXT;
import static com.victorvsi.stockmanager.common.text.TextPatterns.REQUIRED_TEXT_MESSAGE;

import com.victorvsi.stockmanager.common.quantity.Quantities;
import com.victorvsi.stockmanager.product.entity.Unit;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.UUID;

public record ProductRequest(
        @NotBlank @Size(max = 150) @Pattern(regexp = REQUIRED_TEXT, message = REQUIRED_TEXT_MESSAGE) String name,
        @Size(max = 500) @Pattern(regexp = OPTIONAL_TEXT, message = OPTIONAL_TEXT_MESSAGE) String description,
        @NotBlank
                @Size(max = 50)
                @Pattern(
                        regexp = "^\\s*[A-Za-z0-9._-]+\\s*$",
                        message = "must contain only letters, digits, '.', '_' or '-'")
                String sku,
        @NotNull Unit unit,
        @NotNull
                @DecimalMin("0")
                @DecimalMax(Quantities.MAX_VALUE)
                @Digits(integer = Quantities.INTEGER_DIGITS, fraction = Quantities.SCALE)
                BigDecimal minimumStock,
        @NotNull UUID categoryId) {}
