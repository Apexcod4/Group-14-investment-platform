package com.kernel.portfolio;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kernel.asset.Asset;
import com.kernel.asset.AssetRepository;
import com.kernel.common.Formatting;
import com.kernel.common.FxRates;
import com.kernel.wallet.WalletService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Everything is in naira: the wallet pays naira, and US assets are converted at the configured rate.
 * Creates a portfolio by paying for it from the member's wallet (simulated trading). The server works
 * out the units itself from current asset prices; it never trusts a price or a unit count from the client.
 */
@Service
public class PortfolioService {

    static final int MAX_ITEMS = 30;

    /**
     * Smallest amount for one asset, the same as MIN_ORDER on the screens. Units are kept to 6 decimal places,
     * so without a minimum a few kobo of an expensive share would take the money and give 0 units.
     */
    static final BigDecimal MIN_ORDER = new BigDecimal("1000");

    public record Item(String symbol, BigDecimal amount) {}

    /** currency and currentPrice are the asset's own; averageCostNaira and valueNaira are in naira. */
    public record HoldingView(String symbol, String name, String currency, BigDecimal units,
                              BigDecimal currentPrice, BigDecimal averageCostNaira, BigDecimal valueNaira) {}

    public record PortfolioView(Long id, String name, BigDecimal invested, BigDecimal value,
                                List<HoldingView> holdings) {}

    /**
     * How a portfolio is doing, in naira, from its real holdings. There is no Sharpe ratio here: it needs a
     * volatility estimate, and several assets do not have enough price history for one yet.
     */
    public record Performance(BigDecimal invested, BigDecimal value, BigDecimal gain, BigDecimal returnPercent,
                              PerformanceReport.Status status, String largestHolding,
                              BigDecimal concentrationPercent, PerformanceReport.Concentration concentration) {}

    private final PortfolioRepository portfolios;
    private final HoldingRepository holdings;
    private final AssetRepository assets;
    private final WalletService wallet;
    private final FxRates fx;
    private final ObjectMapper json;

    public PortfolioService(PortfolioRepository portfolios, HoldingRepository holdings, AssetRepository assets,
                            WalletService wallet, FxRates fx, ObjectMapper json) {
        this.portfolios = portfolios;
        this.holdings = holdings;
        this.assets = assets;
        this.wallet = wallet;
        this.fx = fx;
        this.json = json;
    }

    private static ResponseStatusException bad(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    /** @param ownPick true when the member chose the asset, so the wallet entry is not described as built by Kernel */
    @Transactional
    public PortfolioView create(Long userId, String name, List<Item> items, boolean ownPick) {
        if (name == null || name.isBlank() || name.strip().length() > 120) {
            throw bad("Give the portfolio a name of up to 120 characters.");
        }
        if (items == null || items.isEmpty() || items.size() > MAX_ITEMS) {
            throw bad("Choose between 1 and " + MAX_ITEMS + " assets.");
        }

        Map<String, BigDecimal> bySymbol = new LinkedHashMap<>();
        for (Item item : items) {
            if (item == null || item.symbol() == null || item.amount() == null
                    || item.amount().signum() <= 0 || item.amount().stripTrailingZeros().scale() > 2) {
                throw bad("Each asset needs a symbol and an amount above zero with at most 2 decimal places.");
            }
            bySymbol.merge(item.symbol().strip().toUpperCase(), item.amount(), BigDecimal::add);
        }

        bySymbol.forEach((symbol, amount) -> {
            if (amount.compareTo(MIN_ORDER) < 0) {
                throw bad("The smallest order is NGN " + Formatting.money(MIN_ORDER) + " for each asset. " + symbol + " is below that.");
            }
        });

        Map<String, Asset> found = new LinkedHashMap<>();
        for (String symbol : bySymbol.keySet()) {
            Asset asset = assets.findBySymbol(symbol).orElseThrow(() -> bad("Unknown asset: " + symbol));
            if (asset.getLastPrice().signum() <= 0) {
                throw bad(symbol + " has no price right now.");
            }
            found.put(symbol, asset);
        }

        BigDecimal total = bySymbol.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, BigDecimal> weights = new LinkedHashMap<>();
        bySymbol.forEach((symbol, amount) -> weights.put(symbol, amount.divide(total, 4, RoundingMode.HALF_UP)));
        String weightsJson;
        try {
            weightsJson = json.writeValueAsString(weights);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }

        // Pay first: if the wallet is missing or short, this throws and nothing below is saved.
        wallet.debit(userId, total, (ownPick ? "ORDER-" : "PORTFOLIO-") + UUID.randomUUID());

        Portfolio portfolio = portfolios.save(new Portfolio(userId, name.strip(), weightsJson));
        bySymbol.forEach((symbol, amount) -> {
            Asset asset = found.get(symbol);
            BigDecimal priceNaira = fx.toNaira(asset.getCurrency(), asset.getLastPrice());
            holdings.save(new Holding(portfolio.getId(), asset.getId(),
                    amount.divide(priceNaira, 6, RoundingMode.DOWN), priceNaira));
        });
        return view(portfolio);
    }

    public List<PortfolioView> mine(Long userId) {
        return portfolios.findByUserIdOrderByIdDesc(userId).stream().map(this::view).toList();
    }

    /** Someone else's portfolio looks the same as one that does not exist. */
    public PortfolioView get(Long userId, Long id) {
        Portfolio p = portfolios.findById(id).filter(x -> x.getUserId().equals(userId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Portfolio not found."));
        return view(p);
    }

    public Performance performance(Long userId, Long id) {
        PortfolioView v = get(userId, id);
        BigDecimal total = v.value();
        HoldingView largest = v.holdings().stream()
                .max(java.util.Comparator.comparing(HoldingView::valueNaira)).orElse(null);
        BigDecimal gain = v.value().subtract(v.invested());
        BigDecimal returnPercent = v.invested().signum() > 0
                ? gain.multiply(BigDecimal.valueOf(100)).divide(v.invested(), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
        BigDecimal concentrationPercent = largest == null || total.signum() <= 0
                ? BigDecimal.ZERO
                : largest.valueNaira().multiply(BigDecimal.valueOf(100)).divide(total, 2, RoundingMode.HALF_UP);
        return new Performance(v.invested(), v.value(), gain, returnPercent, PerformanceReport.statusOf(gain),
                largest == null ? null : largest.symbol(), concentrationPercent,
                PerformanceReport.concentrationOf(concentrationPercent));
    }

    private PortfolioView view(Portfolio portfolio) {
        Map<Long, Asset> byId = new LinkedHashMap<>();
        assets.findAll().forEach(a -> byId.put(a.getId(), a));
        BigDecimal invested = BigDecimal.ZERO;
        BigDecimal value = BigDecimal.ZERO;
        List<HoldingView> rows = new java.util.ArrayList<>();
        for (Holding h : holdings.findByPortfolioId(portfolio.getId())) {
            Asset a = byId.get(h.getAssetId());
            BigDecimal now = h.getUnits().multiply(fx.toNaira(a.getCurrency(), a.getLastPrice())).setScale(2, RoundingMode.HALF_UP);
            invested = invested.add(h.getUnits().multiply(h.getAverageCost()).setScale(2, RoundingMode.HALF_UP));
            value = value.add(now);
            rows.add(new HoldingView(a.getSymbol(), a.getName(), a.getCurrency(), h.getUnits(),
                    a.getLastPrice(), h.getAverageCost(), now));
        }
        return new PortfolioView(portfolio.getId(), portfolio.getName(), invested, value, rows);
    }
}
