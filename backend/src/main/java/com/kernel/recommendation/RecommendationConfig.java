package com.kernel.recommendation;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class RecommendationConfig {

    /** The engine in use. Replace this bean to change how portfolios are built. */
    @Bean
    AllocationStrategy allocationStrategy(@Value("${kernel.recommendation.max-per-band:3}") int maxPerBand) {
        return new BandAllocationStrategy(maxPerBand);
    }
}
