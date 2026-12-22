package com.victorvsi.stockmanager.common.text;

public final class TextNormalizer {

    private TextNormalizer() {}

    public static String required(String value) {
        return value.strip();
    }

    /** Returns {@code null} for {@code null} or blank input. */
    public static String optional(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.strip();
    }
}
