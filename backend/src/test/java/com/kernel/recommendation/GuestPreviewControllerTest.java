package com.kernel.recommendation;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.lessThanOrEqualTo;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.hasKey;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/** The landing-page preview works with no session and gives a visitor a limited answer. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class GuestPreviewControllerTest {

    @Autowired MockMvc mvc;

    @Test
    void aVisitorGetsOneOptionWithAtMostThreeHoldings() throws Exception {
        mvc.perform(post("/api/recommendations/preview").contentType("application/json").content("{\"amount\":100000}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.option").isString())
                .andExpect(jsonPath("$.items.length()").value(lessThanOrEqualTo(3)))
                .andExpect(jsonPath("$.items[*]", everyItem(not(hasKey("units")))))
                .andExpect(jsonPath("$.moreOptions").value(greaterThanOrEqualTo(0)))
                .andExpect(jsonPath("$.notice").isString());
    }

    @Test
    void budgetsOutsideTheGuestRangeAreRefused() throws Exception {
        mvc.perform(post("/api/recommendations/preview").contentType("application/json").content("{\"amount\":100}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/recommendations/preview").contentType("application/json").content("{\"amount\":5000000}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/recommendations/preview").contentType("application/json").content("{}"))
                .andExpect(status().isBadRequest());
    }
}
