package com.kernel.recommendation;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Simple first engine: keeps 20% of the cash back, splits the rest across low, medium and high risk
 * bands (risk 1-3, 4-6, 7-10) using three fixed profiles, and puts equal amounts into the best-paying
 * few assets of each band. Lines below an asset's minimum are dropped and stay as cash.
 */
public final class BandAllocationStrategy implements AllocationStrategy {

    static final BigDecimal RESERVE_FRACTION = new BigDecimal("0.20");

    private record Profile(String name, BigDecimal low, BigDecimal mid, BigDecimal high) {}

    private static final List<Profile> PROFILES = List.of(
            new Profile("Conservative", new BigDecimal("0.8"), new BigDecimal("0.2"), BigDecimal.ZERO),
            new Profile("Balanced", new BigDecimal("0.5"), new BigDecimal("0.3"), new BigDecimal("0.2")),
            new Profile("Growth", new BigDecimal("0.2"), new BigDecimal("0.3"), new BigDecimal("0.5")));

    private static final Comparator<Candidate> BEST_PAYING_FIRST =
            Comparator.comparing(Candidate::incomeRatePercent, Comparator.reverseOrder())
                    .thenComparing(Candidate::symbol);

    private final int maxPerBand;

    /** @param maxPerBand most assets used from any one band, so a big catalogue does not shred the budget */
    public BandAllocationStrategy(int maxPerBand) {
        if (maxPerBand < 1) throw new IllegalArgumentException("maxPerBand must be at least 1");
        this.maxPerBand = maxPerBand;
    }

    public BandAllocationStrategy() {
        this(3);
    }

    @Override
    public List<RecommendationOption> recommend(List<Candidate> candidates, BigDecimal cash) {
        BigDecimal budget = cash.multiply(BigDecimal.ONE.subtract(RESERVE_FRACTION))
                .setScale(0, RoundingMode.DOWN);
        List<RecommendationOption> options = new ArrayList<>();
        for (Profile profile : PROFILES) {
            RecommendationOption option = build(profile, candidates, budget);
            if (!option.items().isEmpty()) options.add(option);
        }
        return options;
    }

    private static int band(int risk) {
        return risk <= 3 ? 0 : risk <= 6 ? 1 : 2;
    }

    private RecommendationOption build(Profile profile, List<Candidate> candidates, BigDecimal budget) {
        List<BigDecimal> weights = List.of(profile.low(), profile.mid(), profile.high());
        List<List<Candidate>> bands = List.of(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
        for (Candidate c : candidates) bands.get(band(c.risk())).add(c);

        // Only bands that have assets share the budget, so nothing is left unspent because a band is empty.
        BigDecimal used = BigDecimal.ZERO;
        for (int b = 0; b < 3; b++) {
            if (!bands.get(b).isEmpty()) used = used.add(weights.get(b));
        }

        List<RecommendedItem> items = new ArrayList<>();
        if (used.signum() > 0) {
            for (int b = 0; b < 3; b++) {
                List<Candidate> band = bands.get(b);
                BigDecimal weight = weights.get(b);
                if (band.isEmpty() || weight.signum() == 0) continue;

                List<Candidate> chosen = band.stream().sorted(BEST_PAYING_FIRST).limit(maxPerBand).toList();
                BigDecimal bandAmount = budget.multiply(weight).divide(used, 2, RoundingMode.DOWN);
                BigDecimal each = bandAmount.divide(BigDecimal.valueOf(chosen.size()), 0, RoundingMode.DOWN);
                for (Candidate c : chosen) {
                    if (each.compareTo(c.minAmount()) >= 0) items.add(new RecommendedItem(c, each));
                }
            }
        }
        return new RecommendationOption(profile.name(), items);
    }
}
