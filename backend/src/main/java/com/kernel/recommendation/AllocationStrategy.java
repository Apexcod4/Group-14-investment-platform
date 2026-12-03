package com.kernel.recommendation;

import java.math.BigDecimal;
import java.util.List;

/**
 * Turns a budget into portfolio options. Swap in a smarter implementation (for example one that uses the
 * user's risk quiz result) without touching the rest of Kernel.
 */
public interface AllocationStrategy {

    List<RecommendationOption> recommend(List<Candidate> candidates, BigDecimal cash);
}
