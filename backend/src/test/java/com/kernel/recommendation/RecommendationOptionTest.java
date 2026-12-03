package com.kernel.recommendation;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class RecommendationOptionTest {

    private static RecommendedItem item(int risk, String price, String amount) {
        return new RecommendedItem(new Candidate(1L, "X", "X", risk, new BigDecimal(price), BigDecimal.ONE,
                new BigDecimal("1000")), new BigDecimal(amount));
    }

    @Test
    void totalAddsTheLines() {
        RecommendationOption o = new RecommendationOption("Balanced",
                List.of(item(2, "1", "3000"), item(8, "1", "1000")));

        assertThat(o.total()).isEqualByComparingTo("4000");
    }

    @Test
    void riskScoreIsWeightedByAmount() {
        // (3000 x 2 + 1000 x 8) / 4000 = 3.5
        RecommendationOption o = new RecommendationOption("Balanced",
                List.of(item(2, "1", "3000"), item(8, "1", "1000")));

        assertThat(o.riskScore()).isEqualByComparingTo("3.5");
    }

    @Test
    void anEmptyOptionHasZeroRisk() {
        assertThat(new RecommendationOption("Empty", List.of()).riskScore()).isEqualByComparingTo("0");
    }

    @Test
    void unitsAreAmountDividedByPrice() {
        assertThat(item(2, "145.70", "1457").units()).isEqualByComparingTo("10");
    }

    @Test
    void withReasonKeepsTheLinesAndChangesTheText() {
        RecommendationOption o = new RecommendationOption("Balanced", List.of(item(2, "1", "1000")));

        RecommendationOption explained = o.withReason("Because.");

        assertThat(explained.reason()).isEqualTo("Because.");
        assertThat(explained.items()).isEqualTo(o.items());
        assertThat(o.reason()).isEmpty();
    }
}
