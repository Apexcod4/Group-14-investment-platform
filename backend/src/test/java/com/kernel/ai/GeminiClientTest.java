package com.kernel.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kernel.recommendation.Candidate;
import com.kernel.recommendation.RecommendationOption;
import com.kernel.recommendation.RecommendedItem;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class GeminiClientTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final String DEFAULT_URL = "https://generativelanguage.googleapis.com/v1beta";

    private final RecommendationOption option = new RecommendationOption("Balanced", List.of(
            new RecommendedItem(new Candidate(1L, "NGTBILL", "Treasury bill", 2, BigDecimal.ONE,
                    new BigDecimal("18"), new BigDecimal("1000")), new BigDecimal("10000"))));

    @Test
    void isNotConfiguredWithoutAKey() {
        assertThat(new GeminiClient(MAPPER, "", "m", DEFAULT_URL).isConfigured()).isFalse();
        assertThat(new GeminiClient(MAPPER, "   ", "m", DEFAULT_URL).isConfigured()).isFalse();
        assertThat(new GeminiClient(MAPPER, null, "m", DEFAULT_URL).isConfigured()).isFalse();
        assertThat(new GeminiClient(MAPPER, "some-key", "m", DEFAULT_URL).isConfigured()).isTrue();
    }

    @Test
    void refusesToCallTheServiceWithoutAKey() {
        GeminiClient client = new GeminiClient(MAPPER, "", "m", DEFAULT_URL);

        assertThatThrownBy(() -> client.explain(option, new BigDecimal("50000")))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void thePromptCarriesTheFactsTheAiMayUse() {
        String prompt = GeminiClient.buildPrompt(option, new BigDecimal("50000"));

        assertThat(prompt).contains("Option: Balanced")
                .contains("NGN 50,000.00")
                .contains("Treasury bill: NGN 10,000.00, risk 1.0 of 5")
                .contains("Do not promise returns");
    }

    @Test
    void readsTheFirstTextFromTheReply() throws Exception {
        String reply = """
                {"candidates":[{"content":{"parts":[{"text":"Line one.\\nLine two."}]}}]}""";

        assertThat(GeminiClient.extractText(MAPPER.readTree(reply))).isEqualTo("Line one.\nLine two.");
    }

    @Test
    void aReplyWithoutTextGivesAnEmptyString() throws Exception {
        assertThat(GeminiClient.extractText(MAPPER.readTree("{\"candidates\":[]}"))).isEmpty();
        assertThat(GeminiClient.extractText(MAPPER.readTree("{}"))).isEmpty();
    }
}
