package com.kernel.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kernel.common.Formatting;
import com.kernel.recommendation.ReasonProvider;
import com.kernel.recommendation.RecommendationOption;
import com.kernel.recommendation.RecommendedItem;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Asks Google's Gemini to explain, in plain English, why a recommendation option suits a client.
 * Set {@code KERNEL_AI_KEY} to turn it on. The key is sent in a header, never in the URL, and is never logged.
 */
@Component
public class GeminiClient implements ReasonProvider {

    private final ObjectMapper mapper;
    private final String apiKey;
    private final String model;
    private final String baseUrl;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    public GeminiClient(ObjectMapper mapper,
                        @Value("${kernel.ai.key:}") String apiKey,
                        @Value("${kernel.ai.model:gemini-2.5-flash}") String model,
                        @Value("${kernel.ai.base-url:https://generativelanguage.googleapis.com/v1beta}") String baseUrl) {
        this.mapper = mapper;
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.model = model;
        this.baseUrl = baseUrl;
    }

    @Override
    public boolean isConfigured() {
        return !apiKey.isBlank();
    }

    @Override
    public String explain(RecommendationOption option, BigDecimal cash) throws Exception {
        if (!isConfigured()) throw new IllegalStateException("No AI key is set (KERNEL_AI_KEY)");

        Map<String, Object> body = Map.of(
                "contents", List.of(Map.of("parts", List.of(Map.of("text", buildPrompt(option, cash))))),
                "generationConfig", Map.of("temperature", 0.4, "maxOutputTokens", 1024));

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/models/" + model + ":generateContent"))
                .timeout(Duration.ofSeconds(30))
                .header("Content-Type", "application/json")
                .header("x-goog-api-key", apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body)))
                .build();

        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new IllegalStateException("AI service returned HTTP " + response.statusCode());
        }
        String text = extractText(mapper.readTree(response.body()));
        if (text.isBlank()) throw new IllegalStateException("AI service returned no text");
        return text.trim();
    }

    static String buildPrompt(RecommendationOption option, BigDecimal cash) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("You are the explanation voice of Kernel, a Nigerian investment budgeting app. ")
                .append("In 3 short sentences of plain English, explain why the option below suits a client. ")
                .append("Mention the risk level and how the money is spread. Do not promise returns and do not ")
                .append("give legal or tax advice. Use only the facts given.\n\n")
                .append("Option: ").append(option.name()).append("\n")
                .append("Client wallet: NGN ").append(Formatting.money(cash)).append("\n")
                .append("Overall risk: ").append(Formatting.riskOutOf5(option.riskScore())).append(" of 5 (")
                .append(Formatting.riskLevel(option.riskScore())).append(")\n")
                .append("Allocation:\n");
        for (RecommendedItem i : option.items()) {
            prompt.append("- ").append(i.candidate().name())
                    .append(": NGN ").append(Formatting.money(i.amount()))
                    .append(", risk ").append(Formatting.riskOutOf5(BigDecimal.valueOf(i.candidate().risk()))).append(" of 5")
                    .append(", expected income ").append(i.candidate().incomeRatePercent()).append("% a year\n");
        }
        return prompt.toString();
    }

    /** The text of the first answer: candidates[0].content.parts[0].text. Empty when the reply has none. */
    static String extractText(JsonNode root) {
        return root.path("candidates").path(0).path("content").path("parts").path(0).path("text").asText("");
    }
}
