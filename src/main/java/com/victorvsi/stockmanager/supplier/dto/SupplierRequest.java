package com.victorvsi.stockmanager.supplier.dto;

import static com.victorvsi.stockmanager.common.text.TextPatterns.REQUIRED_TEXT;
import static com.victorvsi.stockmanager.common.text.TextPatterns.REQUIRED_TEXT_MESSAGE;

import com.victorvsi.stockmanager.common.text.TextNormalizer;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SupplierRequest(
        @NotBlank @Size(max = 150) @Pattern(regexp = REQUIRED_TEXT, message = REQUIRED_TEXT_MESSAGE) String name,
        @Size(max = 20)
                @Pattern(
                        regexp = " *|[./ -]*[A-Za-z0-9][A-Za-z0-9./ -]*",
                        message = "must contain letters or digits, optionally separated by spaces, '.', '/' or '-'")
                String document,
        @Size(max = 254) @Email String email,
        @Size(max = 30)
                @Pattern(regexp = "[0-9+() -]*", message = "must contain only digits, spaces, '+', '(', ')' or '-'")
                String phone) {

    // Runs before validation: @Email rejects surrounding spaces.
    public SupplierRequest {
        email = TextNormalizer.optional(email);
    }
}
