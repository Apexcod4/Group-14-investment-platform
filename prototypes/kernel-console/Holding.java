import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** One investment the client owns, including the dividends it has paid so far. */
class Holding {
    final Investment investment;
    BigDecimal amountInvested;
    BigDecimal units;
    final LocalDate boughtOn;
    BigDecimal dividendsReceived;

    Holding(Investment investment, BigDecimal amountInvested, BigDecimal units,
            LocalDate boughtOn, BigDecimal dividendsReceived) {
        this.investment = investment;
        this.amountInvested = amountInvested;
        this.units = units;
        this.boughtOn = boughtOn;
        this.dividendsReceived = dividendsReceived;
    }

    static Holding buy(Investment inv, BigDecimal amount) {
        return new Holding(inv, amount, unitsFor(inv, amount), LocalDate.now(), BigDecimal.ZERO);
    }

    static BigDecimal unitsFor(Investment inv, BigDecimal amount) {
        return amount.divide(inv.price, 6, RoundingMode.HALF_DOWN);
    }

    /** Buying the same investment again adds to this holding instead of creating a duplicate line. */
    void addPurchase(BigDecimal amount) {
        amountInvested = amountInvested.add(amount);
        units = units.add(unitsFor(investment, amount));
    }

    BigDecimal currentValue() { return units.multiply(investment.price).setScale(2, RoundingMode.HALF_UP); }
    BigDecimal gain()         { return currentValue().subtract(amountInvested); }
    BigDecimal gainPercent()  { return Fmt.percent(gain(), amountInvested); }

    // ---------- dividend tracking ----------
    long daysHeld() { return Math.max(1, ChronoUnit.DAYS.between(boughtOn, LocalDate.now())); }

    /** What the investment should have paid so far, from its stated yearly rate. */
    BigDecimal expectedIncomeToDate() {
        return amountInvested.multiply(investment.annualIncomeRate)
                .multiply(BigDecimal.valueOf(daysHeld()))
                .divide(BigDecimal.valueOf(36500), 2, RoundingMode.HALF_UP);
    }

    /** Dividends received as a % of what was paid, scaled up to a full year. */
    BigDecimal annualisedYield() {
        BigDecimal perYear = dividendsReceived.multiply(BigDecimal.valueOf(365))
                .divide(BigDecimal.valueOf(daysHeld()), 6, RoundingMode.HALF_UP);
        return Fmt.percent(perYear, amountInvested);
    }

    /** Price gain plus dividends, as a % of the amount invested. */
    BigDecimal totalReturnPercent() { return Fmt.percent(gain().add(dividendsReceived), amountInvested); }
}
