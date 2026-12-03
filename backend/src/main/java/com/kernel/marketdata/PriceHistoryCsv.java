package com.kernel.marketdata;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads the price-history file: {@code symbol,date,close} with ISO dates (2026-11-27).
 * Blank lines and lines starting with '#' are ignored, and so is a header row.
 *
 * <p>A bad row stops the read with a message naming the line, because a silently skipped
 * price would be much harder to notice than a clear error.
 */
public final class PriceHistoryCsv {

    private PriceHistoryCsv() {}

    public static List<PriceRow> parse(Reader reader) {
        List<PriceRow> rows = new ArrayList<>();
        try (BufferedReader in = new BufferedReader(reader)) {
            String line;
            int number = 0;
            while ((line = in.readLine()) != null) {
                number++;
                String text = line.strip();
                if (text.isEmpty() || text.startsWith("#")) {
                    continue;
                }
                String[] parts = text.split(",", -1);
                if (parts.length != 3) {
                    throw bad(number, "expected 3 columns (symbol,date,close) but found " + parts.length);
                }
                if (parts[0].strip().equalsIgnoreCase("symbol")) {
                    continue; // header row
                }
                rows.add(toRow(number, parts));
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return rows;
    }

    private static PriceRow toRow(int number, String[] parts) {
        String symbol = parts[0].strip().toUpperCase();
        if (symbol.isEmpty()) {
            throw bad(number, "symbol is blank");
        }
        LocalDate date;
        try {
            date = LocalDate.parse(parts[1].strip());
        } catch (DateTimeParseException e) {
            throw bad(number, "date '" + parts[1].strip() + "' is not in yyyy-MM-dd form");
        }
        BigDecimal close;
        try {
            close = new BigDecimal(parts[2].strip());
        } catch (NumberFormatException e) {
            throw bad(number, "close '" + parts[2].strip() + "' is not a number");
        }
        if (close.signum() <= 0) {
            throw bad(number, "close must be greater than zero");
        }
        return new PriceRow(symbol, date, close);
    }

    private static IllegalArgumentException bad(int number, String problem) {
        return new IllegalArgumentException("price history line " + number + ": " + problem);
    }
}
