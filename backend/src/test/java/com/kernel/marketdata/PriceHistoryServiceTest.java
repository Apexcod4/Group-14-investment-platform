package com.kernel.marketdata;

import static org.assertj.core.api.Assertions.assertThat;

import com.kernel.asset.Asset;
import com.kernel.asset.AssetRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

/** Runs on the real schema (Flyway V1 and V2 on H2), and rolls back after each test. */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class PriceHistoryServiceTest {

    @Autowired PriceHistoryService service;
    @Autowired PriceHistoryRepository history;
    @Autowired AssetRepository assets;

    private static PriceRow row(String symbol, String date, String close) {
        return new PriceRow(symbol, LocalDate.parse(date), new BigDecimal(close));
    }

    @Test
    void storesRowsAndMovesTheAssetToItsLatestClose() {
        var result = service.importRows(List.of(
                row("DANGCEM", "2026-11-25", "690.00"),
                row("DANGCEM", "2026-11-27", "705.50"),
                row("DANGCEM", "2026-11-26", "700.00")));

        assertThat(result.added()).isEqualTo(3);
        assertThat(result.pricesUpdated()).isEqualTo(1);
        Asset dangcem = assets.findBySymbol("DANGCEM").orElseThrow();
        assertThat(dangcem.getLastPrice()).isEqualByComparingTo("705.50");
        assertThat(dangcem.getPriceAsOf()).isEqualTo(LocalDate.of(2026, 11, 27));
    }

    @Test
    void importingTheSameRowsAgainChangesNothing() {
        List<PriceRow> rows = List.of(row("AAPL", "2026-11-26", "270"), row("AAPL", "2026-11-27", "275"));
        service.importRows(rows);
        long stored = history.count();

        var again = service.importRows(rows);

        assertThat(again.added()).isZero();
        assertThat(again.skippedExisting()).isEqualTo(2);
        assertThat(again.pricesUpdated()).isZero();
        assertThat(history.count()).isEqualTo(stored);
    }

    @Test
    void anOlderFileCannotRollThePriceBack() {
        service.importRows(List.of(row("MSFT", "2026-11-27", "400")));

        service.importRows(List.of(row("MSFT", "2026-11-20", "380")));

        Asset msft = assets.findBySymbol("MSFT").orElseThrow();
        assertThat(msft.getLastPrice()).isEqualByComparingTo("400");
        assertThat(msft.getPriceAsOf()).isEqualTo(LocalDate.of(2026, 11, 27));
        assertThat(history.findDatesByAssetId(msft.getId())).hasSize(2); // the old day is still kept
    }

    @Test
    void unknownSymbolsAreReportedNotStored() {
        long before = history.count();

        var result = service.importRows(List.of(row("NOPE", "2026-11-27", "10"), row("NOPE", "2026-11-26", "9")));

        assertThat(result.unknownSymbols()).containsExactly("NOPE");
        assertThat(result.unknownRows()).isEqualTo(2);
        assertThat(result.added()).isZero();
        assertThat(history.count()).isEqualTo(before);
    }

    @Test
    void theSameDayTwiceInOneFileKeepsTheFirst() {
        var result = service.importRows(List.of(row("UBA", "2026-11-27", "30"), row("UBA", "2026-11-27", "99")));

        assertThat(result.added()).isEqualTo(1);
        assertThat(result.skippedDuplicate()).isEqualTo(1);
        assertThat(assets.findBySymbol("UBA").orElseThrow().getLastPrice()).isEqualByComparingTo("30");
    }

    @Test
    void latestReturnsTheNewestClosesOldestFirst() {
        service.importRows(List.of(
                row("GTCO", "2026-11-24", "60"), row("GTCO", "2026-11-25", "61"),
                row("GTCO", "2026-11-26", "62"), row("GTCO", "2026-11-27", "63")));

        List<PriceHistory> points = service.latest(assets.findBySymbol("GTCO").orElseThrow(), 3);

        assertThat(points).extracting(PriceHistory::getPriceDate)
                .containsExactly(LocalDate.of(2026, 11, 25), LocalDate.of(2026, 11, 26), LocalDate.of(2026, 11, 27));
    }
}
