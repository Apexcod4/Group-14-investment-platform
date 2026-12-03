import java.math.BigDecimal;

/** One line of a recommendation: "put this amount in this investment". */
record RecommendedItem(Investment investment, BigDecimal amount) {}
