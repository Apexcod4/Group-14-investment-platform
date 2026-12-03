package com.kernel.marketdata;

import java.math.BigDecimal;
import java.time.LocalDate;

/** One line of the price-history CSV: a closing price for a symbol on a date. */
public record PriceRow(String symbol, LocalDate date, BigDecimal close) {}
