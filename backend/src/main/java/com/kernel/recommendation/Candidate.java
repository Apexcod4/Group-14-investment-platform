package com.kernel.recommendation;

import java.math.BigDecimal;

/**
 * An asset the engine is allowed to recommend. The engine works on this small value type instead of the
 * database entity, so it can be tested without a database.
 *
 * @param risk               1 (very safe) to 10 (very risky). Assets are rated 1 to 5 in the database;
 *                           {@link RecommendationService} doubles that rating.
 * @param price              price of one unit in naira (US assets are converted by {@link RecommendationService})
 * @param incomeRatePercent  expected dividend or interest, percent per year
 * @param minAmount          lowest naira amount a client can put into this asset
 */
public record Candidate(Long assetId, String symbol, String name, int risk, BigDecimal price,
                        BigDecimal incomeRatePercent, BigDecimal minAmount) {}
