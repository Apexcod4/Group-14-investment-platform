package com.kernel.recommendation;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * One option from the engine, for example "Balanced". The "Why this?" text lives in {@code reason}.
 */
public record RecommendationOption(String name, List<RecommendedItem> items, String reason) {

    public RecommendationOption {
        items = List.copyOf(items);
        reason = reason == null ? "" : reason;
    }

    public RecommendationOption(String name, List<RecommendedItem> items) {
        this(name, items, "");
    }

    public RecommendationOption withReason(String newReason) {
        return new RecommendationOption(name, items, newReason);
    }

    public BigDecimal total() {
        return items.stream().map(RecommendedItem::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** Amount-weighted average risk, 1 to 10. */
    public BigDecimal riskScore() {
        BigDecimal total = total();
        if (total.signum() == 0) return BigDecimal.ZERO;
        BigDecimal weighted = BigDecimal.ZERO;
        for (RecommendedItem i : items) {
            weighted = weighted.add(i.amount().multiply(BigDecimal.valueOf(i.candidate().risk())));
        }
        return weighted.divide(total, 1, RoundingMode.HALF_UP);
    }
}
