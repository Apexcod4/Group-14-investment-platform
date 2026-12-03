package com.kernel.marketdata;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

/**
 * Loads end-of-day closing prices on start-up.
 *
 * <p>By default it reads {@code data/price-history.csv} from the classpath. Set
 * {@code kernel.prices.file} (env {@code KERNEL_PRICES_FILE}) to a file path to load a different
 * file without rebuilding. A missing or bad file is logged and the app starts with the sample
 * prices, so the demo is never blocked by a data problem.
 */
@Component
@Order(2) // after the asset seeder
public class PriceHistoryLoader implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(PriceHistoryLoader.class);

    private final PriceHistoryService service;
    private final String file;

    public PriceHistoryLoader(PriceHistoryService service,
                              @Value("${kernel.prices.file:}") String file) {
        this.service = service;
        this.file = file;
    }

    @Override
    public void run(String... args) {
        Resource source = file == null || file.isBlank()
                ? new ClassPathResource("data/price-history.csv")
                : new FileSystemResource(file);
        if (!source.exists()) {
            log.info("No price history file at {}; keeping sample prices", source.getDescription());
            return;
        }
        try (Reader reader = new InputStreamReader(source.getInputStream(), StandardCharsets.UTF_8)) {
            PriceHistoryService.ImportResult result = service.importRows(PriceHistoryCsv.parse(reader));
            log.info("Price history: {} added, {} already stored, {} assets moved to their latest close",
                    result.added(), result.skippedExisting(), result.pricesUpdated());
            if (!result.unknownSymbols().isEmpty()) {
                log.warn("Price history has symbols that are not in the asset catalog: {}",
                        result.unknownSymbols());
            }
        } catch (IllegalArgumentException | IOException e) {
            log.error("Could not load price history, keeping sample prices: {}", e.getMessage());
        }
    }
}
