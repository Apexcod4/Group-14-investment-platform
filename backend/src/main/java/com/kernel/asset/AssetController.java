package com.kernel.asset;

import com.kernel.marketdata.PriceHistoryService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** Read-only asset catalog, used by the front end and by the recommendation engine. */
@RestController
@RequestMapping("/api/assets")
public class AssetController {

    /** One closing price, for charts. */
    public record PricePoint(LocalDate date, BigDecimal close) {}

    private static final int MAX_POINTS = 365;

    private final AssetRepository assets;
    private final PriceHistoryService priceHistory;

    public AssetController(AssetRepository assets, PriceHistoryService priceHistory) {
        this.assets = assets;
        this.priceHistory = priceHistory;
    }

    @GetMapping
    public List<Asset> list(@RequestParam(required = false) String assetClass) {
        return assetClass == null ? assets.findAll() : assets.findByAssetClass(assetClass);
    }

    /** The latest closing prices for one asset, oldest first. Empty while only sample prices exist. */
    @GetMapping("/{symbol}/history")
    public List<PricePoint> history(@PathVariable String symbol,
                                    @RequestParam(defaultValue = "30") int limit) {
        Asset asset = assets.findBySymbol(symbol.toUpperCase())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown asset " + symbol));
        int points = Math.max(1, Math.min(limit, MAX_POINTS));
        return priceHistory.latest(asset, points).stream()
                .map(p -> new PricePoint(p.getPriceDate(), p.getClosePrice()))
                .toList();
    }
}
