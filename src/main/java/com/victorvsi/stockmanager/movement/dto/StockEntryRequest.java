package com.victorvsi.stockmanager.movement.dto;

import static com.victorvsi.stockmanager.common.text.TextPatterns.REQUIRED_TEXT;
import static com.victorvsi.stockmanager.common.text.TextPatterns.REQUIRED_TEXT_MESSAGE;

import com.victorvsi.stockmanager.common.quantity.Quantities;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.UUID;

public record StockEntryRequest(
        @NotNull UUID productId,
        @NotNull
                @Positive
                @DecimalMax(Quantities.MAX_VALUE)
                @Digits(integer = Quantities.INTEGER_DIGITS, fraction = Quantities.SCALE)
                BigDecimal quantity,
        @NotBlank @Size(max = 255) @Pattern(regexp = REQUIRED_TEXT, message = REQUIRED_TEXT_MESSAGE) String reason,
        UUID supplierId) {}
