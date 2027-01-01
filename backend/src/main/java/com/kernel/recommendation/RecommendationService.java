package com.kernel.recommendation;

import com.kernel.asset.Asset;
import com.kernel.common.Formatting;
import com.kernel.common.FxRates;
import com.kernel.asset.AssetRepository;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/** Builds portfolio options for a budget and attaches a "Why this?" reason to each. */
@Service
public class RecommendationService {

    private static final Logger log = LoggerFactory.getLogger(RecommendationService.class);

    /** Assets are rated 1 to 5 in the database; the engine and its risk labels use 1 to 10. */
    static final int RISK_SCALE_FACTOR = 2;

    /** Far above any practice budget. Without a ceiling, one request could make the server write out a huge number. */
    static final BigDecimal MAX_AMOUNT = new BigDecimal("1000000000");

    private final AssetRepository assets;
    private final AllocationStrategy strategy;
    private final ReasonProvider reasons;
    private final FxRates fx;
    private final BigDecimal minAmount;

    public RecommendationService(AssetRepository assets, AllocationStrategy strategy, ReasonProvider reasons, FxRates fx,
                                 @Value("${kernel.recommendation.min-amount:1000}") BigDecimal minAmount) {
        this.assets = assets;
        this.strategy = strategy;
        this.reasons = reasons;
        this.fx = fx;
        this.minAmount = minAmount;
    }

    public List<RecommendationOption> recommend(BigDecimal cash) {
        return recommend(cash, null);
    }

    /** @param riskLimit highest asset risk to consider, 1 to 10 (for example from the member's risk quiz); null means no limit */
    public List<RecommendationOption> recommend(BigDecimal cash, Integer riskLimit) {
        requireValidAmount(cash);
        if (riskLimit != null && (riskLimit < 1 || riskLimit > 10)) {
            throw new IllegalArgumentException("Risk limit must be between 1 and 10.");
        }
        List<RecommendationOption> options = strategy.recommend(candidates(riskLimit), cash);

        // If the AI service fails once, skip it for the rest of this request instead of waiting for every option.
        boolean aiUnavailable = !reasons.isConfigured();
        List<RecommendationOption> result = new ArrayList<>();
        for (RecommendationOption option : options) {
            String reason = "";
            if (!aiUnavailable) {
                try {
                    reason = reasons.explain(option, cash);
                } catch (Exception e) {
                    aiUnavailable = true;
                    log.warn("AI explanation unavailable, using built-in text: {}", e.getMessage());
                }
            }
            result.add(option.withReason(reason == null || reason.isBlank() ? FallbackReason.of(option) : reason));
        }
        return result;
    }

    /**
     * The engine's options with the built-in explanations only. Used for visitors who have not signed in,
     * so anonymous traffic never calls the paid AI service.
     */
    public List<RecommendationOption> recommendWithoutAi(BigDecimal cash) {
        requireValidAmount(cash);
        return strategy.recommend(candidates(null), cash).stream()
                .map(o -> o.withReason(FallbackReason.of(o)))
                .toList();
    }

    private static void requireValidAmount(BigDecimal cash) {
        if (cash == null || cash.signum() <= 0) {
            throw new IllegalArgumentException("Amount must be more than zero.");
        }
        if (cash.compareTo(MAX_AMOUNT) > 0) {
            throw new IllegalArgumentException("Enter an amount up to NGN " + Formatting.money(MAX_AMOUNT) + ".");
        }
    }

    private List<Candidate> candidates(Integer riskLimit) {
        List<Candidate> candidates = assets.findAll().stream()
                .filter(a -> a.getLastPrice().signum() > 0)
                .map(this::toCandidate)
                .filter(c -> riskLimit == null || c.risk() <= riskLimit)
                .toList();
        if (candidates.isEmpty()) {
            throw new IllegalArgumentException("No assets fit that risk limit.");
        }
        return candidates;
    }

    private Candidate toCandidate(Asset a) {
        return new Candidate(a.getId(), a.getSymbol(), a.getName(), a.getRiskRating() * RISK_SCALE_FACTOR,
                fx.toNaira(a.getCurrency(), a.getLastPrice()), a.getDividendYield().multiply(BigDecimal.valueOf(100)), minAmount);
    }
}
