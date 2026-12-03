import java.math.BigDecimal;

/** An investment Kernel sells. Loaded from investments.csv. */
class Investment {
    final String name;
    final int risk;                    // 1 (very safe) to 10 (very risky)
    final BigDecimal minAmount;        // lowest amount a client can invest
    BigDecimal price;                  // current price of ONE unit
    final BigDecimal annualIncomeRate; // expected dividend/interest, % per year

    Investment(String name, int risk, String minAmount, String price, String annualIncomeRate) {
        this.name = name;
        this.risk = risk;
        this.minAmount = new BigDecimal(minAmount);
        this.price = new BigDecimal(price);
        this.annualIncomeRate = new BigDecimal(annualIncomeRate);
    }
}
