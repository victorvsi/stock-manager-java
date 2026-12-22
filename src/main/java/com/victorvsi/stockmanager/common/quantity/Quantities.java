package com.victorvsi.stockmanager.common.quantity;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Stock quantity scale shared by the API, the entities and NUMERIC(12,3) columns. See ADR 0003. */
public final class Quantities {

    public static final int SCALE = 3;
    public static final int INTEGER_DIGITS = 9;
    public static final String MAX_VALUE = "999999999.999";
    public static final BigDecimal ZERO = BigDecimal.ZERO.setScale(SCALE);

    private Quantities() {}

    /**
     * @throws ArithmeticException if {@code value} has more than {@link #SCALE} significant decimal places
     */
    public static BigDecimal normalize(BigDecimal value) {
        return value.setScale(SCALE, RoundingMode.UNNECESSARY);
    }
}
