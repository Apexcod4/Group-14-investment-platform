package com.kernel.recommendation;

import com.kernel.common.Formatting;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/recommendations")
public class RecommendationController {

    static final String NOTICE = "Reasons are explanations, not financial advice.";

    public record Request(@NotNull @Positive BigDecimal amount, Integer riskLimit) {}

    public record ItemResponse(String symbol, String name, BigDecimal amount, BigDecimal units, int risk) {}

    public record OptionResponse(String name, BigDecimal total, BigDecimal riskScore, String riskLevel,
                                 String reason, List<ItemResponse> items) {}

    public record Response(BigDecimal amount, List<OptionResponse> options, String notice) {}

    private final RecommendationService service;

    public RecommendationController(RecommendationService service) {
        this.service = service;
    }

    // Members only (see AccountSecurityConfig): each call can use the paid AI service.
    // TODO: read the wallet balance and the saved quiz result for the signed-in user instead of taking them from the request.
    @PostMapping
    public Response recommend(@Valid @RequestBody Request request) {
        List<OptionResponse> options = service.recommend(request.amount(), request.riskLimit()).stream()
                .map(o -> new OptionResponse(o.name(), o.total(), o.riskScore(),
                        Formatting.riskLevel(o.riskScore()), o.reason(),
                        o.items().stream()
                                .map(i -> new ItemResponse(i.candidate().symbol(), i.candidate().name(),
                                        i.amount(), i.units(), i.candidate().risk()))
                                .toList()))
                .toList();
        return new Response(request.amount(), options, NOTICE);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> badRequest(IllegalArgumentException e) {
        return Map.of("error", e.getMessage());
    }
}
