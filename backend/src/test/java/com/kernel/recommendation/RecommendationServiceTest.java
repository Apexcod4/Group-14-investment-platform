package com.kernel.recommendation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kernel.asset.Asset;
import com.kernel.asset.AssetRepository;
import com.kernel.common.FxRates;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RecommendationServiceTest {

    private AssetRepository assets;
    private ReasonProvider reasons;
    private RecommendationService service;

    private static Asset asset(String symbol, int rating, String yield, String price) {
        return new Asset(symbol, symbol + " name", "NG_STOCK", "Sector", "NGX", "NGN",
                new BigDecimal(price), new BigDecimal(yield), rating);
    }

    @BeforeEach
    void setUp() {
        assets = mock(AssetRepository.class);
        reasons = mock(ReasonProvider.class);
        when(assets.findAll()).thenReturn(List.of(
                asset("SAFE", 1, "0.10", "1"), asset("MIDDLE", 3, "0.05", "100"), asset("RISKY", 5, "0.02", "50"),
                asset("BROKEN", 3, "0.05", "0")));
        service = new RecommendationService(assets, new BandAllocationStrategy(), reasons, new FxRates(new BigDecimal("1500")), new BigDecimal("1000"));
    }

    @Test
    void usesTheBuiltInTextWhenNoAiKeyIsSet() throws Exception {
        when(reasons.isConfigured()).thenReturn(false);

        List<RecommendationOption> options = service.recommend(new BigDecimal("50000"));

        assertThat(options).isNotEmpty();
        assertThat(options).allSatisfy(o -> assertThat(o.reason()).startsWith("Spreads NGN"));
        verify(reasons, times(0)).explain(any(), any());
    }

    @Test
    void usesTheAiTextWhenItIsAvailable() throws Exception {
        when(reasons.isConfigured()).thenReturn(true);
        when(reasons.explain(any(), any())).thenReturn("Plain words from the AI.");

        List<RecommendationOption> options = service.recommend(new BigDecimal("50000"));

        assertThat(options).allSatisfy(o -> assertThat(o.reason()).isEqualTo("Plain words from the AI."));
    }

    @Test
    void fallsBackAndStopsCallingTheAiAfterOneFailure() throws Exception {
        when(reasons.isConfigured()).thenReturn(true);
        when(reasons.explain(any(), any())).thenThrow(new IllegalStateException("AI service returned HTTP 503"));

        List<RecommendationOption> options = service.recommend(new BigDecimal("50000"));

        assertThat(options.size()).isGreaterThan(1);
        assertThat(options).allSatisfy(o -> assertThat(o.reason()).startsWith("Spreads NGN"));
        verify(reasons, times(1)).explain(any(), any());
    }

    @Test
    void ratingsAreDoubledOntoTheOneToTenScale() {
        when(reasons.isConfigured()).thenReturn(false);

        List<RecommendationOption> options = service.recommend(new BigDecimal("50000"));

        List<Integer> risks = options.stream().flatMap(o -> o.items().stream())
                .map(i -> i.candidate().risk()).distinct().toList();
        assertThat(risks).isSubsetOf(2, 6, 10);
    }

    @Test
    void assetsWithoutAPriceAreLeftOut() {
        when(reasons.isConfigured()).thenReturn(false);

        List<RecommendationOption> options = service.recommend(new BigDecimal("50000"));

        assertThat(options.stream().flatMap(o -> o.items().stream()))
                .noneMatch(i -> i.candidate().symbol().equals("BROKEN"));
    }

    @Test
    void refusesAnAmountOfZeroOrLess() {
        assertThatThrownBy(() -> service.recommend(BigDecimal.ZERO)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.recommend(null)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void refusesAnAmountAboveTheCeiling() {
        assertThatThrownBy(() -> service.recommend(new BigDecimal("1000000001"))).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("1,000,000,000.00");
        assertThatThrownBy(() -> service.recommendWithoutAi(new BigDecimal("1e1000000"))).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void riskLimitLeavesOutRiskierAssets() {
        when(reasons.isConfigured()).thenReturn(false);

        List<RecommendationOption> options = service.recommend(new BigDecimal("50000"), 4);

        assertThat(options).isNotEmpty();
        assertThat(options).allSatisfy(o -> assertThat(o.items())
                .allSatisfy(i -> assertThat(i.candidate().risk()).isLessThanOrEqualTo(4)));
    }

    @Test
    void riskLimitOutsideOneToTenOrTooLowForAnyAssetIsRejected() {
        assertThatThrownBy(() -> service.recommend(new BigDecimal("50000"), 0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.recommend(new BigDecimal("50000"), 11)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.recommend(new BigDecimal("50000"), 1)).isInstanceOf(IllegalArgumentException.class); // lowest asset is 2
    }

    @Test
    void dollarAssetsAreConvertedToNairaBeforeUnitsAreWorkedOut() {
        when(reasons.isConfigured()).thenReturn(false);
        when(assets.findAll()).thenReturn(List.of(
                new Asset("USTK", "US stock", "US_STOCK", "Tech", "NASDAQ", "USD",
                        new BigDecimal("200"), new BigDecimal("0.01"), 3)));

        List<RecommendationOption> options = service.recommend(new BigDecimal("300000"));

        RecommendedItem item = options.get(0).items().get(0);
        assertThat(item.candidate().price()).isEqualByComparingTo("300000"); // 200 USD x 1500
        // units come from the naira amount and the naira price, not from the dollar price
        assertThat(item.units()).isEqualByComparingTo(item.amount().divide(new BigDecimal("300000"), 6, java.math.RoundingMode.HALF_DOWN));
    }
}
