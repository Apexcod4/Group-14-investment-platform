import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/**
 * A simple stand-in engine so the rest of Kernel can be tested.
 * Replace recommend() with your real engine. Just return a List of RecommendationOption.
 */
class RecommendationEngine {

    List<RecommendationOption> recommend(List<Investment> catalog, BigDecimal cash) {
        BigDecimal budget = cash.multiply(new BigDecimal("0.80")).setScale(0, RoundingMode.DOWN); // keep 20% as cash
        List<RecommendationOption> options = new ArrayList<>();
        options.add(build("Conservative", catalog, budget, 0.8, 0.2, 0.0));
        options.add(build("Balanced",     catalog, budget, 0.5, 0.3, 0.2));
        options.add(build("Growth",       catalog, budget, 0.2, 0.3, 0.5));
        options.removeIf(o -> o.items.isEmpty());
        return options;
    }

    /** Splits the budget across low (risk 1-3), medium (4-6) and high (7-10) risk bands. */
    private RecommendationOption build(String name, List<Investment> catalog, BigDecimal budget,
                                       double low, double mid, double high) {
        double[] weight = {low, mid, high};
        List<List<Investment>> bands = List.of(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
        for (Investment i : catalog) bands.get(i.risk <= 3 ? 0 : i.risk <= 6 ? 1 : 2).add(i);

        double used = 0;
        for (int b = 0; b < 3; b++) if (!bands.get(b).isEmpty()) used += weight[b];

        List<RecommendedItem> items = new ArrayList<>();
        if (used > 0) {
            for (int b = 0; b < 3; b++) {
                List<Investment> band = bands.get(b);
                if (band.isEmpty() || weight[b] == 0) continue;
                BigDecimal bandAmount = budget.multiply(BigDecimal.valueOf(weight[b] / used));
                for (Investment inv : band) {
                    BigDecimal amount = bandAmount.divide(BigDecimal.valueOf(band.size()), 0, RoundingMode.DOWN);
                    if (amount.compareTo(inv.minAmount) >= 0) items.add(new RecommendedItem(inv, amount));
                }
            }
        }
        return new RecommendationOption(name, items);
    }
}
