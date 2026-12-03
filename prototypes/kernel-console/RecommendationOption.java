import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/** One option from the recommendation engine, e.g. "Balanced". This is the contract your real engine should return. */
class RecommendationOption {
    final String name;
    final List<RecommendedItem> items;
    String reason = "";   // filled in by Gemini (or the fallback text)

    RecommendationOption(String name, List<RecommendedItem> items) {
        this.name = name;
        this.items = items;
    }

    BigDecimal total() {
        BigDecimal t = BigDecimal.ZERO;
        for (RecommendedItem i : items) t = t.add(i.amount());
        return t;
    }

    /** Amount-weighted average risk, 1 to 10. */
    BigDecimal riskScore() {
        BigDecimal total = total();
        if (total.signum() == 0) return BigDecimal.ZERO;
        BigDecimal w = BigDecimal.ZERO;
        for (RecommendedItem i : items) w = w.add(i.amount().multiply(BigDecimal.valueOf(i.investment().risk)));
        return w.divide(total, 1, RoundingMode.HALF_UP);
    }
}
