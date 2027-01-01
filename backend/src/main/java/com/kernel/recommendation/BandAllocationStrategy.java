package com.kernel.recommendation;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Simple first engine: keeps 20% of the cash back, splits the rest across low, medium and high risk
 * bands (risk 1-3, 4-6, 7-10) using three fixed profiles, and puts equal amounts into the best-paying
 * few assets of each band. On a small budget it uses fewer assets rather than leaving money unspent, and
 * it keeps back less than 20% only when that is the one way to afford a single purchase.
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
        BigDecimal budget = budgetFrom(candidates, cash);
        List<RecommendationOption> options = new ArrayList<>();
        for (Profile profile : PROFILES) {
            RecommendationOption option = build(profile, candidates, budget);
            // On a tiny budget two profiles can end up identical. Showing the same mix under two names would mislead.
            boolean repeated = options.stream().anyMatch(o -> o.items().equals(option.items()));
            if (!option.items().isEmpty() && !repeated) options.add(option);
        }
        return options;
    }

    /** The cash minus the reserve, or one smallest purchase when the reserve would leave less than that. */
    private static BigDecimal budgetFrom(List<Candidate> candidates, BigDecimal cash) {
        BigDecimal budget = cash.multiply(BigDecimal.ONE.subtract(RESERVE_FRACTION))
                .setScale(0, RoundingMode.DOWN);
        BigDecimal smallest = candidates.stream().map(Candidate::minAmount).min(Comparator.naturalOrder())
                .orElse(BigDecimal.ZERO);
        return budget.compareTo(smallest) < 0 && cash.compareTo(smallest) >= 0 ? smallest : budget;
    }

    private static int band(int risk) {
        return risk <= 3 ? 0 : risk <= 6 ? 1 : 2;
    }

    private RecommendationOption build(Profile profile, List<Candidate> candidates, BigDecimal budget) {
        List<BigDecimal> weights = List.of(profile.low(), profile.mid(), profile.high());
        List<List<Candidate>> bands = List.of(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
        for (Candidate c : candidates) {
            int b = band(c.risk());
            if (weights.get(b).signum() > 0) bands.get(b).add(c);
        }

        // Only bands that have assets share the budget, so nothing is left unspent because a band is empty.
        BigDecimal used = BigDecimal.ZERO;
        for (int b = 0; b < 3; b++) {
            if (!bands.get(b).isEmpty()) used = used.add(weights.get(b));
        }
        if (used.signum() == 0) return new RecommendationOption(profile.name(), List.of());

        BigDecimal[] slices = new BigDecimal[3];
        for (int b = 0; b < 3; b++) {
            slices[b] = bands.get(b).isEmpty() ? BigDecimal.ZERO
                    : budget.multiply(weights.get(b)).divide(used, 2, RoundingMode.DOWN);
        }
        moveSlicesTooSmallToBuy(bands, slices);

        List<RecommendedItem> items = new ArrayList<>();
        for (int b = 0; b < 3; b++) items.addAll(pick(bands.get(b), slices[b]));
        return new RecommendationOption(profile.name(), items);
    }

    /**
     * A slice that cannot buy even one asset joins a neighbouring band instead of sitting as cash. It goes to the
     * safer side first, so a small budget is never pushed into more risk than the profile asks for unless there is
     * nothing safer it can buy.
     */
    private void moveSlicesTooSmallToBuy(List<List<Candidate>> bands, BigDecimal[] slices) {
        for (int b = 2; b >= 1; b--) {
            for (int safer = b - 1; safer >= 0 && isStuck(bands, slices, b); safer--) move(bands, slices, b, safer);
        }
        for (int b = 0; b <= 1; b++) {
            for (int riskier = b + 1; riskier < 3 && isStuck(bands, slices, b); riskier++) move(bands, slices, b, riskier);
        }
    }

    private boolean isStuck(List<List<Candidate>> bands, BigDecimal[] slices, int b) {
        return slices[b].signum() > 0 && pick(bands.get(b), slices[b]).isEmpty();
    }

    private static void move(List<List<Candidate>> bands, BigDecimal[] slices, int from, int to) {
        if (bands.get(to).isEmpty()) return;
        slices[to] = slices[to].add(slices[from]);
        slices[from] = BigDecimal.ZERO;
    }

    /** Splits one band's slice equally over its best-paying assets: as many as it can afford, up to the limit. */
    private List<RecommendedItem> pick(List<Candidate> band, BigDecimal slice) {
        for (int count = Math.min(maxPerBand, band.size()); count >= 1; count--) {
            BigDecimal each = slice.divide(BigDecimal.valueOf(count), 0, RoundingMode.DOWN);
            List<Candidate> affordable = band.stream()
                    .filter(c -> each.signum() > 0 && each.compareTo(c.minAmount()) >= 0)
                    .sorted(BEST_PAYING_FIRST).limit(count).toList();
            if (affordable.size() == count) {
                return affordable.stream().map(c -> new RecommendedItem(c, each)).toList();
            }
        }
        return List.of();
    }
}
