import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;

/** Small formatting and maths helpers shared by every Kernel class. */
final class Fmt {
    private Fmt() {}

    static String money(BigDecimal n) { return String.format(Locale.US, "%,.2f", n); }

    static BigDecimal percent(BigDecimal part, BigDecimal whole) {
        if (whole.signum() == 0) return new BigDecimal("0.00");
        return part.multiply(BigDecimal.valueOf(100)).divide(whole, 2, RoundingMode.HALF_UP);
    }

    static String riskLevel(BigDecimal risk) {
        return risk.compareTo(new BigDecimal("3")) <= 0 ? "LOW"
             : risk.compareTo(new BigDecimal("6")) <= 0 ? "MEDIUM" : "HIGH";
    }
}
