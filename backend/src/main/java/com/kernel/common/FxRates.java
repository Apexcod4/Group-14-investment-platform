package com.kernel.common;

import java.math.BigDecimal;
import java.math.RoundingMode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Turns an asset's own price into naira, because wallets, budgets and portfolios are all in naira.
 * The rate is configuration (kernel.fx.usd-ngn, env USD_NGN_RATE), not live data: set it to a current rate.
 */
@Component
public class FxRates {

    private final BigDecimal usdNgn;

    public FxRates(@Value("${kernel.fx.usd-ngn:1500}") BigDecimal usdNgn) {
        if (usdNgn == null || usdNgn.signum() <= 0) {
            throw new IllegalArgumentException("kernel.fx.usd-ngn must be above zero");
        }
        this.usdNgn = usdNgn;
    }

    public BigDecimal usdNgn() {
        return usdNgn;
    }

    /** @param currency the asset's currency code, NGN or USD */
    public BigDecimal toNaira(String currency, BigDecimal price) {
        return switch (currency) {
            case "NGN" -> price;
            case "USD" -> price.multiply(usdNgn).setScale(4, RoundingMode.HALF_UP);
            default -> throw new IllegalArgumentException("No exchange rate for " + currency);
        };
    }
}
