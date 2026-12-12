package german.dev.validation;

import java.math.BigDecimal;

public final class MoneyLimits {

    public static final String UPPER_BOUND_EXCLUSIVE_VALUE = "100000000000000000";

    /** Exclusive upper bound for amounts stored as NUMERIC(19, 2). */
    public static final BigDecimal UPPER_BOUND_EXCLUSIVE = new BigDecimal(UPPER_BOUND_EXCLUSIVE_VALUE);

    private MoneyLimits() {
    }
}
