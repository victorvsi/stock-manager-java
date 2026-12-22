package com.victorvsi.stockmanager.common.text;

/** Regular expressions for {@code @Pattern} on free-text request fields. */
public final class TextPatterns {

    /**
     * At least one non-whitespace character, using Unicode whitespace ({@code @NotBlank} only checks ASCII), and no
     * NUL, which PostgreSQL rejects in text columns.
     */
    public static final String REQUIRED_TEXT = "(?U)(?s)[^\\x00]*\\S[^\\x00]*";

    /** No NUL character. */
    public static final String OPTIONAL_TEXT = "(?s)[^\\x00]*";

    public static final String REQUIRED_TEXT_MESSAGE = "must contain visible characters and no null characters";
    public static final String OPTIONAL_TEXT_MESSAGE = "must not contain null characters";

    private TextPatterns() {}
}
