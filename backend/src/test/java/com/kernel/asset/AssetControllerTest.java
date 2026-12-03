package com.kernel.asset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kernel.marketdata.PriceHistoryService;
import com.kernel.marketdata.PriceRow;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AssetControllerTest {

    @Autowired MockMvc mvc;
    @Autowired PriceHistoryService service;

    @Test
    void assetListShowsTheDateOfTheCurrentPriceOnceRealPricesAreLoaded() throws Exception {
        service.importRows(List.of(new PriceRow("DANGCEM", LocalDate.of(2026, 11, 27), new BigDecimal("705.5"))));

        String json = mvc.perform(get("/api/assets"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        JsonNode assets = new ObjectMapper().readTree(json);
        assertThat(priceAsOf(assets, "DANGCEM").asText()).isEqualTo("2026-11-27");
        assertThat(priceAsOf(assets, "MTNN").isNull()).isTrue(); // still a sample price
    }

    private static JsonNode priceAsOf(JsonNode assets, String symbol) {
        for (JsonNode asset : assets) {
            if (symbol.equals(asset.get("symbol").asText())) {
                return asset.get("priceAsOf");
            }
        }
        throw new AssertionError("asset not in response: " + symbol);
    }

    @Test
    void historyIsOldestFirstAndHonoursTheLimit() throws Exception {
        service.importRows(List.of(
                new PriceRow("AAPL", LocalDate.of(2026, 11, 25), new BigDecimal("270")),
                new PriceRow("AAPL", LocalDate.of(2026, 11, 26), new BigDecimal("272")),
                new PriceRow("AAPL", LocalDate.of(2026, 11, 27), new BigDecimal("275"))));

        mvc.perform(get("/api/assets/aapl/history").param("limit", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].date").value("2026-11-26"))
                .andExpect(jsonPath("$[1].close").value(275));
    }

    @Test
    void historyIsEmptyWhenNoRealPricesAreLoaded() throws Exception {
        mvc.perform(get("/api/assets/NESTLE/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void unknownAssetIs404() throws Exception {
        mvc.perform(get("/api/assets/NOPE/history")).andExpect(status().isNotFound());
    }
}
