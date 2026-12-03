package com.kernel.recommendation;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** One line of a recommendation: "put this amount in this asset". */
public record RecommendedItem(Candidate candidate, BigDecimal amount) {

    /** How many units of the asset the amount buys at today's price. */
    public BigDecimal units() {
        return amount.divide(candidate.price(), 6, RoundingMode.HALF_DOWN);
    }
}
