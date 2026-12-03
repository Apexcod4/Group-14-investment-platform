package com.kernel.marketdata;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.StringReader;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class PriceHistoryCsvTest {

    private static List<PriceRow> parse(String text) {
        return PriceHistoryCsv.parse(new StringReader(text));
    }

    @Test
    void readsRowsAndIgnoresCommentsBlankLinesAndHeader() {
        List<PriceRow> rows = parse("""
                # fetched 2026-12-04
                symbol,date,close

                aapl, 2026-11-27 ,278.5500
                DANGCEM,2026-11-27,700
                """);

        assertThat(rows).containsExactly(
                new PriceRow("AAPL", LocalDate.of(2026, 11, 27), new BigDecimal("278.5500")),
                new PriceRow("DANGCEM", LocalDate.of(2026, 11, 27), new BigDecimal("700")));
    }

    @Test
    void worksWithoutAHeaderRow() {
        assertThat(parse("MSFT,2026-11-27,400.10")).hasSize(1);
    }

    @Test
    void emptyFileGivesNoRows() {
        assertThat(parse("# nothing yet\nsymbol,date,close\n")).isEmpty();
    }

    @Test
    void wrongColumnCountNamesTheLine() {
        assertThatThrownBy(() -> parse("symbol,date,close\nAAPL,2026-11-27"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("line 2")
                .hasMessageContaining("3 columns");
    }

    @Test
    void badDateIsRejected() {
        assertThatThrownBy(() -> parse("AAPL,27/11/2026,278.55"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("line 1")
                .hasMessageContaining("yyyy-MM-dd");
    }

    @Test
    void badPriceIsRejected() {
        assertThatThrownBy(() -> parse("AAPL,2026-11-27,abc"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("not a number");
    }

    @Test
    void zeroAndNegativePricesAreRejected() {
        assertThatThrownBy(() -> parse("AAPL,2026-11-27,0"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("greater than zero");
        assertThatThrownBy(() -> parse("AAPL,2026-11-27,-5"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void blankSymbolIsRejected() {
        assertThatThrownBy(() -> parse(" ,2026-11-27,10"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("symbol is blank");
    }
}
