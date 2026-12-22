package com.victorvsi.stockmanager.category.dto;

import static com.victorvsi.stockmanager.common.text.TextPatterns.OPTIONAL_TEXT;
import static com.victorvsi.stockmanager.common.text.TextPatterns.OPTIONAL_TEXT_MESSAGE;
import static com.victorvsi.stockmanager.common.text.TextPatterns.REQUIRED_TEXT;
import static com.victorvsi.stockmanager.common.text.TextPatterns.REQUIRED_TEXT_MESSAGE;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CategoryRequest(
        @NotBlank @Size(max = 100) @Pattern(regexp = REQUIRED_TEXT, message = REQUIRED_TEXT_MESSAGE)
        String name,

        @Size(max = 255) @Pattern(regexp = OPTIONAL_TEXT, message = OPTIONAL_TEXT_MESSAGE)
        String description) {}
