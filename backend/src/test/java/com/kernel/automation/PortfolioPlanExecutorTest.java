package com.kernel.automation;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PortfolioPlanExecutorTest {

    private static Map<String, BigDecimal> weights(String a, String b, String c) {
        Map<String, BigDecimal> m = new LinkedHashMap<>();
        m.put("A", new BigDecimal(a));
        m.put("B", new BigDecimal(b));
        m.put("C", new BigDecimal(c));
        return m;
    }

    @Test
    void splitAddsUpToExactlyTheAmount() {
        Map<String, BigDecimal> parts = PortfolioPlanExecutor.split(new BigDecimal("1000.00"), weights("0.3333", "0.3333", "0.3334"));

        assertThat(parts.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add)).isEqualByComparingTo("1000.00");
    }

    @Test
    void splitFollowsTheWeights() {
        Map<String, BigDecimal> parts = PortfolioPlanExecutor.split(new BigDecimal("1000"), weights("0.5", "0.3", "0.2"));

        assertThat(parts.get("A")).isEqualByComparingTo("500");
        assertThat(parts.get("B")).isEqualByComparingTo("300");
        assertThat(parts.get("C")).isEqualByComparingTo("200");
    }

    @Test
    void theRoundingRemainderGoesToTheLargestWeight() {
        Map<String, BigDecimal> parts = PortfolioPlanExecutor.split(new BigDecimal("0.10"), weights("0.5", "0.3", "0.2"));

        assertThat(parts.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add)).isEqualByComparingTo("0.10");
        assertThat(parts.get("A")).isGreaterThanOrEqualTo(parts.get("B"));
    }
}
