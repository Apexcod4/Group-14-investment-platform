import java.math.BigDecimal;
import java.util.List;
import java.util.Scanner;

/** Kernel main program: recommendations (with Gemini reasons) -> accept -> portfolio and holdings view. */
public class KernelApp {
    static final Scanner in = new Scanner(System.in);

    public static void main(String[] args) throws Exception {
        List<Investment> catalog = PortfolioStore.loadCatalog();
        Portfolio portfolio = PortfolioStore.loadPortfolio(catalog);
        RecommendationEngine engine = new RecommendationEngine();
        GeminiClient gemini = new GeminiClient();
        List<RecommendationOption> options = List.of();

        System.out.println("======================================");
        System.out.println("            KERNEL INVESTMENTS");
        System.out.println("======================================");
        if (!gemini.isConfigured())
            System.out.println("(No kernelAI key in .env: reasons will use the built-in text.)");

        while (true) {
            System.out.println("\n1) Get recommendation options");
            System.out.println("2) Accept a recommendation option");
            System.out.println("3) View portfolio and holdings");
            System.out.println("4) Record a dividend payment");
            System.out.println("5) Fund wallet");
            System.out.println("0) Exit");
            System.out.print("Choose: ");
            String choice = in.nextLine().trim();

            try {
                switch (choice) {
                    case "1" -> options = showOptions(engine, gemini, catalog, portfolio);
                    case "2" -> { accept(options, portfolio); PortfolioStore.savePortfolio(portfolio); }
                    case "3" -> portfolio.printView();
                    case "4" -> { recordDividend(portfolio); PortfolioStore.savePortfolio(portfolio); }
                    case "5" -> { fund(portfolio); PortfolioStore.savePortfolio(portfolio); }
                    case "0" -> { PortfolioStore.savePortfolio(portfolio); System.out.println("Saved. Goodbye."); return; }
                    default -> System.out.println("Please choose 0-5.");
                }
            } catch (IllegalArgumentException e) {   // also covers NumberFormatException
                System.out.println("REJECTED: " + e.getMessage());
            }
        }
    }

    static List<RecommendationOption> showOptions(RecommendationEngine engine, GeminiClient gemini,
                                                  List<Investment> catalog, Portfolio pf) {
        List<RecommendationOption> options = engine.recommend(catalog, pf.cash);
        if (options.isEmpty()) {
            System.out.println("No option fits your cash. Fund your wallet first.");
            return options;
        }
        boolean geminiFailed = !gemini.isConfigured();
        int n = 1;
        for (RecommendationOption o : options) {
            if (!geminiFailed) {
                try {
                    o.reason = gemini.explain(o, pf.cash);
                } catch (Exception e) {
                    geminiFailed = true;
                    System.out.println("(Gemini unavailable: " + (e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName()) + ")");
                }
            }
            if (o.reason.isBlank()) o.reason = fallbackReason(o);

            System.out.println("\nOPTION " + n++ + ": " + o.name.toUpperCase());
            for (RecommendedItem i : o.items)
                System.out.printf("  %-24s NGN %12s%n", i.investment().name, Fmt.money(i.amount()));
            System.out.println("  Total: NGN " + Fmt.money(o.total())
                    + " | Risk " + o.riskScore() + "/10 (" + Fmt.riskLevel(o.riskScore()) + ")");
            System.out.println("  Why: " + o.reason);
        }
        System.out.println("\nReasons are explanations, not financial advice.");
        return options;
    }

    static String fallbackReason(RecommendationOption o) {
        return "Spreads NGN " + Fmt.money(o.total()) + " across " + o.items.size()
                + " investments with an overall risk of " + o.riskScore() + "/10 ("
                + Fmt.riskLevel(o.riskScore()) + ").";
    }

    static void accept(List<RecommendationOption> options, Portfolio pf) {
        if (options.isEmpty()) throw new IllegalArgumentException("Get recommendation options first (menu 1).");
        System.out.print("Which option number do you accept? ");
        int pick = Integer.parseInt(in.nextLine().trim());
        if (pick < 1 || pick > options.size()) throw new IllegalArgumentException("No such option.");
        RecommendationOption chosen = options.get(pick - 1);
        pf.accept(chosen);
        System.out.println("\nACCEPTED: " + chosen.name + ". PORTFOLIO NOW:");
        pf.printView();
    }

    static void recordDividend(Portfolio pf) {
        pf.printView();
        if (pf.holdings.isEmpty()) return;
        System.out.print("Holding number: ");
        int number = Integer.parseInt(in.nextLine().trim());
        System.out.print("Dividend received (NGN): ");
        pf.recordDividend(number, new BigDecimal(in.nextLine().trim()));
        System.out.println("Dividend recorded and added to your cash.");
    }

    static void fund(Portfolio pf) {
        System.out.print("Amount to add (NGN): ");
        BigDecimal amount = new BigDecimal(in.nextLine().trim());
        if (amount.signum() <= 0) throw new IllegalArgumentException("Amount must be more than zero.");
        pf.cash = pf.cash.add(amount);
        System.out.println("Cash is now NGN " + Fmt.money(pf.cash));
    }
}
