package com.kernel.recommendation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class BandAllocationStrategyTest {

    private static Candidate asset(String symbol, int risk, String income) {
        return new Candidate(1L, symbol, symbol + " name", risk, BigDecimal.ONE, new BigDecimal(income),
                new BigDecimal("1000"));
    }

    private final List<Candidate> catalogue = List.of(
            asset("LOW1", 2, "10"), asset("LOW2", 2, "12"),
            asset("MID1", 4, "6"), asset("MID2", 6, "5"),
            asset("HIGH1", 8, "3"), asset("HIGH2", 10, "2"));

    private final BandAllocationStrategy strategy = new BandAllocationStrategy();

    @Test
    void givesThreeOptionsForAHealthyBudget() {
        List<RecommendationOption> options = strategy.recommend(catalogue, new BigDecimal("50000"));

        assertThat(options).extracting(RecommendationOption::name)
                .containsExactly("Conservative", "Balanced", "Growth");
    }

    @Test
    void neverSpendsMoreThanEightyPercentOfTheCash() {
        BigDecimal cash = new BigDecimal("50000");
        for (RecommendationOption o : strategy.recommend(catalogue, cash)) {
            assertThat(o.total()).isLessThanOrEqualTo(new BigDecimal("40000"));
        }
    }

    @Test
    void everyLineMeetsTheAssetsMinimum() {
        for (RecommendationOption o : strategy.recommend(catalogue, new BigDecimal("10000"))) {
            for (RecommendedItem i : o.items()) {
                assertThat(i.amount()).isGreaterThanOrEqualTo(i.candidate().minAmount());
            }
        }
    }

    @Test
    void riskRisesFromConservativeToGrowth() {
        List<RecommendationOption> options = strategy.recommend(catalogue, new BigDecimal("50000"));

        assertThat(options.get(0).riskScore()).isLessThan(options.get(1).riskScore());
        assertThat(options.get(1).riskScore()).isLessThan(options.get(2).riskScore());
    }

    @Test
    void conservativeOptionHoldsNothingFromTheHighRiskBand() {
        RecommendationOption conservative = strategy.recommend(catalogue, new BigDecimal("50000")).get(0);

        assertThat(conservative.items()).allMatch(i -> i.candidate().risk() <= 6);
    }

    @Test
    void returnsNothingWhenTheCashCannotCoverAnyMinimum() {
        assertThat(strategy.recommend(catalogue, new BigDecimal("900"))).isEmpty();
    }

    @Test
    void returnsNothingForAnEmptyCatalogue() {
        assertThat(strategy.recommend(List.of(), new BigDecimal("50000"))).isEmpty();
    }

    @Test
    void usesOnlyTheBestPayingAssetsFromACrowdedBand() {
        List<Candidate> crowded = new ArrayList<>();
        for (int i = 1; i <= 10; i++) crowded.add(asset("LOW" + i, 2, String.valueOf(i)));

        RecommendationOption option = new BandAllocationStrategy(3)
                .recommend(crowded, new BigDecimal("100000")).get(0);

        assertThat(option.items()).extracting(i -> i.candidate().symbol())
                .containsExactlyInAnyOrder("LOW10", "LOW9", "LOW8");
    }

    @Test
    void aBandThatIsEmptyDoesNotLeaveMoneyUnspent() {
        List<Candidate> lowOnly = List.of(asset("LOW1", 2, "10"));

        RecommendationOption option = strategy.recommend(lowOnly, new BigDecimal("10000")).get(0);

        assertThat(option.total()).isEqualByComparingTo("8000");
    }

    @Test
    void rejectsAZeroBandLimit() {
        assertThatThrownBy(() -> new BandAllocationStrategy(0)).isInstanceOf(IllegalArgumentException.class);
    }

    /** Three assets in every band, like the real catalogue. */
    private static List<Candidate> fullCatalogue() {
        List<Candidate> all = new ArrayList<>();
        for (int i = 1; i <= 4; i++) {
            all.add(asset("LOW" + i, 2, "1" + i));
            all.add(asset("MID" + i, 6, String.valueOf(i)));
            all.add(asset("HIGH" + i, 8, "0." + i));
        }
        return all;
    }

    @Test
    void smallBudgetsAreStillInvestedAndRiskStillRises() {
        for (int cash = 1250; cash <= 60000; cash += 50) {
            List<RecommendationOption> options = strategy.recommend(fullCatalogue(), BigDecimal.valueOf(cash));

            assertThat(options).as("NGN %d", cash).isNotEmpty();
            BigDecimal previousRisk = BigDecimal.ZERO;
            for (RecommendationOption o : options) {
                double share = o.total().doubleValue() / cash;
                assertThat(share).as("%s invests its share of NGN %d", o.name(), cash).isBetween(0.79, 0.8001);
                assertThat(o.items()).allMatch(i -> i.amount().compareTo(i.candidate().minAmount()) >= 0);
                assertThat(o.riskScore()).as("%s at NGN %d", o.name(), cash).isGreaterThan(previousRisk);
                previousRisk = o.riskScore();
            }
        }
    }

    @Test
    void tenThousandNairaGivesABalancedOptionThatIsNotAllBonds() {
        RecommendationOption balanced = strategy.recommend(fullCatalogue(), new BigDecimal("10000")).get(1);

        assertThat(balanced.name()).isEqualTo("Balanced");
        assertThat(balanced.items()).extracting(i -> i.candidate().risk()).contains(2, 6, 8);
    }

    @Test
    void theSmallestBudgetBuysOneSafeAssetAndIsOfferedOnce() {
        List<RecommendationOption> options = strategy.recommend(fullCatalogue(), new BigDecimal("1000"));

        assertThat(options).hasSize(1);
        assertThat(options.get(0).items()).hasSize(1);
        assertThat(options.get(0).items().get(0).candidate().risk()).isEqualTo(2);
        assertThat(options.get(0).total()).isEqualByComparingTo("1000");
    }
}
