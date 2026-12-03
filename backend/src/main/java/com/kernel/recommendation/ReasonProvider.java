package com.kernel.recommendation;

import java.math.BigDecimal;

/** Writes the plain-language "Why this?" text for an option. May call an outside service. */
public interface ReasonProvider {

    /** False when no key or setting is present, so callers skip it instead of failing. */
    boolean isConfigured();

    String explain(RecommendationOption option, BigDecimal cash) throws Exception;
}
