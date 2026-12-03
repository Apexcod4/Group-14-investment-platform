package com.kernel.portfolio;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The investment calculator as an API. */
@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

    public record PerformanceRequest(@NotNull BigDecimal investmentCost, @NotNull BigDecimal currentValue,
                                     @NotNull BigDecimal assetValue, @NotNull BigDecimal totalPortfolioValue,
                                     @NotNull BigDecimal riskFreeRatePercent,
                                     @NotNull BigDecimal volatilityPercent) {}

    @PostMapping("/performance")
    public PerformanceReport performance(@Valid @RequestBody PerformanceRequest r) {
        return PerformanceReport.calculate(r.investmentCost(), r.currentValue(), r.assetValue(),
                r.totalPortfolioValue(), r.riskFreeRatePercent(), r.volatilityPercent());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> badRequest(IllegalArgumentException e) {
        return Map.of("error", e.getMessage());
    }
}
