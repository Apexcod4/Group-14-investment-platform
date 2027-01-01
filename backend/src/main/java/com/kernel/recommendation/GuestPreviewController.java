package com.kernel.recommendation;

import com.kernel.common.Formatting;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * A taste of the recommendation engine for visitors who have not signed in yet, shown on the landing page.
 *
 * <p>The limits are applied here, on the server, not just hidden in the page: one option (Balanced when the
 * engine offers it), its largest few holdings, no unit counts, a capped budget, and the built-in explanation
 * only, so anonymous traffic never reaches the paid AI service. The response says how much was held back.
 */
@RestController
@RequestMapping("/api/recommendations/preview")
public class GuestPreviewController {

    static final String PREFERRED_OPTION = "Balanced";

    public record Request(BigDecimal amount) {}

    public record Item(String symbol, String name, BigDecimal amount, BigDecimal sharePercent, int risk) {}

    public record Response(BigDecimal amount, String option, String riskLevel, String reason, List<Item> items,
                           BigDecimal cashKept, int moreHoldings, int moreOptions, String notice) {}

    private final RecommendationService service;
    private final BigDecimal minAmount;
    private final BigDecimal maxAmount;
    private final int maxItems;

    public GuestPreviewController(RecommendationService service,
                                  @Value("${kernel.recommendation.guest.min-amount:5000}") BigDecimal minAmount,
                                  @Value("${kernel.recommendation.guest.max-amount:1000000}") BigDecimal maxAmount,
                                  @Value("${kernel.recommendation.guest.max-items:3}") int maxItems) {
        this.service = service;
        this.minAmount = minAmount;
        this.maxAmount = maxAmount;
        this.maxItems = maxItems;
    }

    @PostMapping
    public Response preview(@RequestBody Request request) {
        BigDecimal amount = request == null ? null : request.amount();
        if (amount == null || amount.compareTo(minAmount) < 0 || amount.compareTo(maxAmount) > 0) {
            throw new IllegalArgumentException("Enter an amount from NGN " + Formatting.money(minAmount)
                    + " to NGN " + Formatting.money(maxAmount) + ".");
        }
        amount = amount.setScale(0, RoundingMode.DOWN);

        List<RecommendationOption> options = service.recommendWithoutAi(amount);
        if (options.isEmpty()) {
            throw new IllegalArgumentException("That budget is too small to split. Try a larger amount.");
        }
        RecommendationOption chosen = options.stream()
                .filter(o -> PREFERRED_OPTION.equals(o.name()))
                .findFirst()
                .orElse(options.get(0));

        BigDecimal whole = amount;
        List<Item> items = chosen.items().stream()
                .sorted(Comparator.comparing(RecommendedItem::amount).reversed()
                        .thenComparing(i -> i.candidate().symbol()))
                .limit(maxItems)
                .map(i -> new Item(i.candidate().symbol(), i.candidate().name(), i.amount(),
                        Formatting.percent(i.amount(), whole).setScale(0, RoundingMode.HALF_UP), i.candidate().risk()))
                .toList();

        return new Response(amount, chosen.name(), Formatting.riskLevel(chosen.riskScore()), chosen.reason(), items,
                amount.subtract(chosen.total()), chosen.items().size() - items.size(), options.size() - 1,
                RecommendationController.NOTICE);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> badRequest(IllegalArgumentException e) {
        return Map.of("error", e.getMessage());
    }
}
