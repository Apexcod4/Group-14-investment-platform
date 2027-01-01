package com.kernel.recommendation;

import com.kernel.common.Formatting;

/** Built-in explanation, used when the AI service is not set up or is not answering. */
final class FallbackReason {

    private FallbackReason() {}

    static String of(RecommendationOption o) {
        boolean one = o.items().size() == 1; // a small budget may only stretch to one
        return (one ? "Puts NGN " : "Spreads NGN ") + Formatting.money(o.total())
                + (one ? " into 1 investment" : " across " + o.items().size() + " investments")
                + " with an overall risk of " + Formatting.riskOutOf5(o.riskScore()) + " of 5 ("
                + Formatting.riskLevel(o.riskScore()) + ").";
    }
}
