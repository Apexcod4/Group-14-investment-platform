package com.kernel.marketdata;

import com.kernel.asset.Asset;
import com.kernel.asset.AssetRepository;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Stores closing prices and keeps each asset's current price in step with its newest close.
 *
 * <p>Importing is safe to repeat: a (symbol, date) pair that is already stored is skipped.
 * An asset's current price only ever moves forward in time, so loading an older file after a
 * newer one cannot roll a price back.
 */
@Service
public class PriceHistoryService {

    /** What an import did, for logging and tests. */
    public record ImportResult(int added, int skippedExisting, int skippedDuplicate,
                               int unknownRows, Set<String> unknownSymbols, int pricesUpdated) {}

    private final AssetRepository assets;
    private final PriceHistoryRepository history;

    public PriceHistoryService(AssetRepository assets, PriceHistoryRepository history) {
        this.assets = assets;
        this.history = history;
    }

    @Transactional
    public ImportResult importRows(List<PriceRow> rows) {
        Map<String, List<PriceRow>> bySymbol = new LinkedHashMap<>();
        for (PriceRow row : rows) {
            bySymbol.computeIfAbsent(row.symbol(), k -> new java.util.ArrayList<>()).add(row);
        }

        int added = 0;
        int skippedExisting = 0;
        int skippedDuplicate = 0;
        int unknownRows = 0;
        int pricesUpdated = 0;
        Set<String> unknownSymbols = new LinkedHashSet<>();

        for (Map.Entry<String, List<PriceRow>> entry : bySymbol.entrySet()) {
            Asset asset = assets.findBySymbol(entry.getKey()).orElse(null);
            if (asset == null) {
                unknownSymbols.add(entry.getKey());
                unknownRows += entry.getValue().size();
                continue;
            }

            Set<LocalDate> known = new HashSet<>(history.findDatesByAssetId(asset.getId()));
            Map<LocalDate, PriceRow> newest = new HashMap<>();
            for (PriceRow row : entry.getValue()) {
                if (known.contains(row.date())) {
                    skippedExisting++;
                } else if (newest.putIfAbsent(row.date(), row) != null) {
                    skippedDuplicate++; // same day twice in the file: the first one wins
                } else {
                    history.save(new PriceHistory(asset.getId(), row.date(), row.close()));
                    added++;
                }
            }

            // The latest stored close becomes the asset's current price, unless that would go backwards.
            history.flush();
            List<PriceHistory> latest =
                    history.findByAssetIdOrderByPriceDateDesc(asset.getId(), PageRequest.of(0, 1));
            if (!latest.isEmpty()) {
                PriceHistory top = latest.get(0);
                LocalDate current = asset.getPriceAsOf();
                if (current == null || top.getPriceDate().isAfter(current)) {
                    asset.updatePrice(top.getClosePrice(), top.getPriceDate());
                    pricesUpdated++;
                }
            }
        }
        return new ImportResult(added, skippedExisting, skippedDuplicate, unknownRows,
                unknownSymbols, pricesUpdated);
    }

    /** The latest {@code limit} closes for an asset, oldest first, ready to chart. */
    @Transactional(readOnly = true)
    public List<PriceHistory> latest(Asset asset, int limit) {
        List<PriceHistory> newestFirst =
                history.findByAssetIdOrderByPriceDateDesc(asset.getId(), PageRequest.of(0, limit));
        return newestFirst.reversed();
    }
}
