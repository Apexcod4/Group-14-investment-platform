import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** The client's cash plus all their holdings. */
class Portfolio {
    BigDecimal cash;
    final List<Holding> holdings = new ArrayList<>();

    Portfolio(String cash) { this.cash = new BigDecimal(cash); }

    /** Client accepts a recommendation: check every line first, then take the money and create/merge holdings. */
    void accept(RecommendationOption option) {
        BigDecimal total = BigDecimal.ZERO;
        for (RecommendedItem item : option.items) {
            if (item.amount().compareTo(item.investment().minAmount) < 0) {
                throw new IllegalArgumentException(item.investment().name
                        + ": minimum is NGN " + Fmt.money(item.investment().minAmount));
            }
            total = total.add(item.amount());
        }
        if (total.compareTo(cash) > 0) {
            throw new IllegalArgumentException("Not enough cash. Needed NGN " + Fmt.money(total)
                    + ", available NGN " + Fmt.money(cash));
        }
        cash = cash.subtract(total);   // all or nothing: every check passed above
        for (RecommendedItem item : option.items) {
            Holding existing = find(item.investment());
            if (existing != null) existing.addPurchase(item.amount());
            else holdings.add(Holding.buy(item.investment(), item.amount()));
        }
    }

    Holding find(Investment inv) {
        for (Holding h : holdings) if (h.investment.name.equals(inv.name)) return h;
        return null;
    }

    /** A dividend is paid into the wallet and logged against the holding. */
    void recordDividend(int holdingNumber, BigDecimal amount) {
        if (holdingNumber < 1 || holdingNumber > holdings.size())
            throw new IllegalArgumentException("No holding with that number.");
        if (amount.signum() <= 0) throw new IllegalArgumentException("Dividend must be more than zero.");
        Holding h = holdings.get(holdingNumber - 1);
        h.dividendsReceived = h.dividendsReceived.add(amount);
        cash = cash.add(amount);
    }

    BigDecimal totalInvested() {
        BigDecimal t = BigDecimal.ZERO;
        for (Holding h : holdings) t = t.add(h.amountInvested);
        return t;
    }

    BigDecimal totalValue() {
        BigDecimal t = BigDecimal.ZERO;
        for (Holding h : holdings) t = t.add(h.currentValue());
        return t;
    }

    BigDecimal totalDividends() {
        BigDecimal t = BigDecimal.ZERO;
        for (Holding h : holdings) t = t.add(h.dividendsReceived);
        return t;
    }

    /** The portfolio and holdings view. */
    void printView() {
        if (holdings.isEmpty()) {
            System.out.println("No holdings yet. Cash: NGN " + Fmt.money(cash));
            return;
        }
        System.out.printf(Locale.US, "%-3s %-24s %4s %12s %12s %12s %8s %10s%n",
                "#", "HOLDING", "RISK", "INVESTED", "VALUE NOW", "GAIN", "GAIN %", "DIVIDENDS");
        BigDecimal riskWeighted = BigDecimal.ZERO;
        int n = 1;
        for (Holding h : holdings) {
            System.out.printf(Locale.US, "%-3d %-24s %4d %12s %12s %12s %7s%% %10s%n",
                    n++, h.investment.name, h.investment.risk, Fmt.money(h.amountInvested),
                    Fmt.money(h.currentValue()), Fmt.money(h.gain()), h.gainPercent(),
                    Fmt.money(h.dividendsReceived));
            riskWeighted = riskWeighted.add(h.currentValue().multiply(BigDecimal.valueOf(h.investment.risk)));
        }
        BigDecimal invested = totalInvested(), value = totalValue();
        BigDecimal gain = value.subtract(invested);
        BigDecimal risk = value.signum() == 0 ? BigDecimal.ZERO
                : riskWeighted.divide(value, 1, RoundingMode.HALF_UP);

        System.out.println("-".repeat(92));
        System.out.printf(Locale.US, "%-28s %4s %12s %12s %12s %7s%% %10s%n", "TOTAL", "",
                Fmt.money(invested), Fmt.money(value), Fmt.money(gain),
                Fmt.percent(gain, invested), Fmt.money(totalDividends()));
        System.out.println("Cash left: NGN " + Fmt.money(cash));
        System.out.println("Portfolio risk: " + risk + "/10 (" + Fmt.riskLevel(risk) + ")");
    }
}
