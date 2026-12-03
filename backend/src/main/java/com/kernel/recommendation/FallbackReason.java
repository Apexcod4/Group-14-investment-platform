package com.kernel.recommendation;

import com.kernel.common.Formatting;

/** Built-in explanation, used when the AI service is not set up or is not answering. */
final class FallbackReason {

    private FallbackReason() {}

    static String of(RecommendationOption o) {
        return "Spreads NGN " + Formatting.money(o.total()) + " across " + o.items().size()
                + " investments with an overall risk of " + o.riskScore() + "/10 ("
                + Formatting.riskLevel(o.riskScore()) + ").";
    }
}
