package com.kernel.automation;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kernel.asset.Asset;
import com.kernel.asset.AssetRepository;
import com.kernel.common.FxRates;
import com.kernel.portfolio.Holding;
import com.kernel.portfolio.HoldingRepository;
import com.kernel.portfolio.Portfolio;
import com.kernel.portfolio.PortfolioRepository;
import com.kernel.wallet.WalletService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * The real purchase for one plan run (simulated trading): takes the plan amount from the owner's wallet,
 * splits it by the portfolio's target weights, and adds the bought units to the holdings.
 *
 * <p>Runs inside the scheduler's per-plan transaction, so the wallet debit and the holdings change
 * succeed or fail together. A wallet that cannot cover the amount returns INSUFFICIENT_FUNDS; anything
 * unexpected (a portfolio without weights, an asset with no price) throws, which rolls the run back.
 */
@Component
public class PortfolioPlanExecutor implements PlanExecutor {

    private static final TypeReference<Map<String, BigDecimal>> WEIGHTS = new TypeReference<>() {};

    private final PortfolioRepository portfolios;
    private final HoldingRepository holdings;
    private final AssetRepository assets;
    private final WalletService wallet;
    private final FxRates fx;
    private final ObjectMapper json;

    public PortfolioPlanExecutor(PortfolioRepository portfolios, HoldingRepository holdings, AssetRepository assets,
                                 WalletService wallet, FxRates fx, ObjectMapper json) {
        this.portfolios = portfolios;
        this.holdings = holdings;
        this.assets = assets;
        this.wallet = wallet;
        this.fx = fx;
        this.json = json;
    }

    @Override
    public ExecutionResult execute(InvestPlan plan) {
        Portfolio portfolio = portfolios.findById(plan.getPortfolioId())
                .orElseThrow(() -> new IllegalStateException("Plan " + plan.getId() + " has no portfolio"));
        Map<String, BigDecimal> split = split(plan.getAmount(), weightsOf(portfolio));

        if (!wallet.canAfford(portfolio.getUserId(), plan.getAmount())) {
            return ExecutionResult.INSUFFICIENT_FUNDS;
        }
        // One reference per scheduled run, so a repeat of the same run can never charge twice.
        wallet.debit(portfolio.getUserId(), plan.getAmount(), "PLAN-" + plan.getId() + "-" + plan.getNextRun());

        split.forEach((symbol, amount) -> {
            Asset asset = assets.findBySymbol(symbol)
                    .orElseThrow(() -> new IllegalStateException("Unknown asset " + symbol));
            BigDecimal price = fx.toNaira(asset.getCurrency(), asset.getLastPrice());
            if (price.signum() <= 0) {
                throw new IllegalStateException(symbol + " has no price");
            }
            BigDecimal units = amount.divide(price, 6, RoundingMode.DOWN);
            holdings.findByPortfolioIdAndAssetId(portfolio.getId(), asset.getId()).ifPresentOrElse(
                    h -> {
                        h.add(units, price);
                        holdings.save(h);
                    },
                    () -> holdings.save(new Holding(portfolio.getId(), asset.getId(), units, price)));
        });
        return ExecutionResult.SUCCESS;
    }

    private Map<String, BigDecimal> weightsOf(Portfolio portfolio) {
        try {
            Map<String, BigDecimal> weights = json.readValue(portfolio.getTargetWeights(), WEIGHTS);
            if (weights == null || weights.isEmpty()) {
                throw new IllegalStateException("Portfolio " + portfolio.getId() + " has no target weights");
            }
            return weights;
        } catch (JsonProcessingException | IllegalArgumentException e) {
            throw new IllegalStateException("Portfolio " + portfolio.getId() + " has unreadable target weights", e);
        }
    }

    /** Splits an amount in kobo-exact pieces by weight; the rounding remainder goes to the largest weight. */
    static Map<String, BigDecimal> split(BigDecimal amount, Map<String, BigDecimal> weights) {
        BigDecimal totalWeight = weights.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        Map<String, BigDecimal> parts = new LinkedHashMap<>();
        String largest = null;
        BigDecimal assigned = BigDecimal.ZERO;
        for (Map.Entry<String, BigDecimal> e : weights.entrySet()) {
            BigDecimal part = amount.multiply(e.getValue()).divide(totalWeight, 2, RoundingMode.DOWN);
            parts.put(e.getKey(), part);
            assigned = assigned.add(part);
            if (largest == null || e.getValue().compareTo(weights.get(largest)) > 0) {
                largest = e.getKey();
            }
        }
        parts.merge(largest, amount.subtract(assigned), BigDecimal::add);
        parts.values().removeIf(v -> v.signum() <= 0);
        return parts;
    }
}
