package com.kernel.common;

import java.math.BigDecimal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The exchange rate Kernel uses to show dollar assets in naira, so the front end can preview an order. */
@RestController
@RequestMapping("/api/fx")
public class FxController {

    public record Rates(BigDecimal usdNgn) {}

    private final FxRates rates;

    public FxController(FxRates rates) {
        this.rates = rates;
    }

    @GetMapping
    public Rates get() {
        return new Rates(rates.usdNgn());
    }
}
