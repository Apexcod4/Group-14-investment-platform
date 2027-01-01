package com.kernel.common;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;

/** Small formatting and percentage helpers shared across Kernel. */
public final class Formatting {

    private Formatting() {}

    /** 1234.5 becomes "1,234.50". */
    public static String money(BigDecimal n) {
        return String.format(Locale.US, "%,.2f", n);
    }

    /** part as a percentage of whole, 2 decimal places. Returns 0.00 when whole is zero. */
    public static BigDecimal percent(BigDecimal part, BigDecimal whole) {
        if (whole.signum() == 0) return new BigDecimal("0.00");
        return part.multiply(BigDecimal.valueOf(100)).divide(whole, 2, RoundingMode.HALF_UP);
    }

    /** The engine's 1 to 10 risk as members see it: 1 to 5, like the asset ratings. 3.5 becomes "1.8". */
    public static String riskOutOf5(BigDecimal risk) {
        return risk.divide(BigDecimal.TWO, 1, RoundingMode.HALF_UP).toPlainString();
    }

    /** Risk is on a 1 to 10 scale: up to 3 is LOW, up to 6 is MEDIUM, above that HIGH. */
    public static String riskLevel(BigDecimal risk) {
        return risk.compareTo(new BigDecimal("3")) <= 0 ? "LOW"
                : risk.compareTo(new BigDecimal("6")) <= 0 ? "MEDIUM" : "HIGH";
    }
}
