import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Scanner;

public class KernelCalculator {

    static final Scanner input = new Scanner(System.in);

    public static void main(String[] args) throws IOException {
        System.out.println("======================================");
        System.out.println("       KERNEL INVESTMENT CALCULATOR");
        System.out.println("======================================");
        System.out.println("1) Calculator with values I type in");
        System.out.println("2) Calculator using my saved portfolio");
        System.out.println("3) Dividend performance of my holdings");
        System.out.print("Choose: ");
        String choice = input.nextLine().trim();

        switch (choice) {
            case "1" -> runManual();
            case "2" -> runFromPortfolio();
            case "3" -> runDividends();
            default -> System.out.println("Please choose 1, 2 or 3.");
        }
        input.close();
    }

    // ---------- option 1: your original calculator, unchanged in behaviour ----------
    static void runManual() {
        System.out.print("Enter investment cost (NGN): ");
        double investmentCost = input.nextDouble();
        System.out.print("Enter current investment value (NGN): ");
        double currentValue = input.nextDouble();
        System.out.print("Enter value of asset (NGN): ");
        double assetValue = input.nextDouble();
        System.out.print("Enter total portfolio value (NGN): ");
        double totalPortfolioValue = input.nextDouble();
        System.out.print("Enter risk-free benchmark return (%): ");
        double riskFreeRate = input.nextDouble();
        System.out.print("Enter portfolio volatility (%): ");
        double volatility = input.nextDouble();

        report(investmentCost, currentValue, assetValue, totalPortfolioValue, riskFreeRate, volatility);
    }

    // ---------- option 2: numbers come from portfolio.csv, you only type the market inputs ----------
    static void runFromPortfolio() throws IOException {
        Portfolio pf = loadPortfolio();
        if (pf == null) return;

        double invested = pf.totalInvested().doubleValue();
        double valueNow = pf.totalValue().doubleValue();
        double dividends = pf.totalDividends().doubleValue();

        double largest = 0;
        for (Holding h : pf.holdings) largest = Math.max(largest, h.currentValue().doubleValue());
        double totalPortfolio = valueNow + pf.cash.doubleValue();

        System.out.printf(Locale.US, "Loaded: invested NGN %,.2f, value now NGN %,.2f, dividends NGN %,.2f%n",
                invested, valueNow, dividends);
        System.out.print("Enter risk-free benchmark return (%): ");
        double riskFreeRate = input.nextDouble();
        System.out.print("Enter portfolio volatility (%): ");
        double volatility = input.nextDouble();

        // Dividends count as part of what the investment has earned.
        report(invested, valueNow + dividends, largest, totalPortfolio, riskFreeRate, volatility);
    }

    // ---------- option 3: dividend performance ----------
    static void runDividends() throws IOException {
        Portfolio pf = loadPortfolio();
        if (pf == null) return;

        System.out.println("\n======================================");
        System.out.println("       DIVIDEND PERFORMANCE");
        System.out.println("======================================");
        System.out.printf(Locale.US, "%-24s %12s %12s %12s %8s %8s%n",
                "HOLDING", "INVESTED", "RECEIVED", "EXPECTED*", "YIELD/YR", "TOTAL %");
        for (Holding h : pf.holdings) {
            // A yearly figure from a few days of data is misleading, so wait 30 days.
            String yearly = h.daysHeld() < 30 ? "n/a" : h.annualisedYield() + "%";
            System.out.printf(Locale.US, "%-24s %12s %12s %12s %8s %7s%%%n",
                    h.investment.name, Fmt.money(h.amountInvested), Fmt.money(h.dividendsReceived),
                    Fmt.money(h.expectedIncomeToDate()), yearly, h.totalReturnPercent());
        }
        BigDecimal invested = pf.totalInvested();
        BigDecimal received = pf.totalDividends();
        System.out.println("-".repeat(86));
        System.out.printf(Locale.US, "%-24s %12s %12s%n", "TOTAL", Fmt.money(invested), Fmt.money(received));
        System.out.println("Dividends received as % of money invested: " + Fmt.percent(received, invested) + "%");
        System.out.println("* EXPECTED = what the investment's yearly income rate (investments.csv) says it");
        System.out.println("  should have paid since you bought it. Shares often pay once or twice a year,");
        System.out.println("  so RECEIVED can sit below EXPECTED between payments.");
        System.out.println("YIELD/YR = dividends received scaled up to a full year (shown after 30 days). TOTAL % = price gain + dividends.");
        System.out.println("======================================");
    }

    static Portfolio loadPortfolio() throws IOException {
        List<Investment> catalog = PortfolioStore.loadCatalog();
        Portfolio pf = PortfolioStore.loadPortfolio(catalog);
        if (pf.holdings.isEmpty()) {
            System.out.println("No holdings found. Run KernelApp, accept a recommendation, then come back.");
            return null;
        }
        return pf;
    }

    // ---------- your original calculation and report ----------
    static void report(double investmentCost, double currentValue, double assetValue,
                       double totalPortfolioValue, double riskFreeRate, double volatility) {

        if (investmentCost <= 0 || totalPortfolioValue <= 0 || assetValue < 0
                || assetValue > totalPortfolioValue || currentValue < 0 || volatility <= 0) {
            System.out.println("\nInvalid input!");
            System.out.println("Please check the values entered.");
            System.out.println("Investment cost and total portfolio value");
            System.out.println("must be greater than zero.");
            System.out.println("Asset value cannot exceed total portfolio value.");
            System.out.println("Volatility must be greater than zero.");
            return;
        }

        double gain = currentValue - investmentCost;
        double percentageReturn = (gain / investmentCost) * 100;

        double portfolioReturn = percentageReturn / 100;
        double riskFree = riskFreeRate / 100;
        double portfolioVolatility = volatility / 100;
        double sharpeRatio = (portfolioReturn - riskFree) / portfolioVolatility;

        double assetWeight = (assetValue / totalPortfolioValue) * 100;

        System.out.println("\n======================================");
        System.out.println("          KERNEL RESULTS");
        System.out.println("======================================");
        System.out.printf(Locale.US, "Investment Gain/Loss: NGN %,.2f%n", gain);
        System.out.printf(Locale.US, "Percentage Return: %.2f%%%n", percentageReturn);
        System.out.printf(Locale.US, "Sharpe Ratio: %.2f%n", sharpeRatio);
        System.out.printf(Locale.US, "Portfolio Concentration: %.2f%%%n", assetWeight);
        System.out.println("--------------------------------------");

        if (gain > 0) System.out.println("Investment Status: PROFIT");
        else if (gain < 0) System.out.println("Investment Status: LOSS");
        else System.out.println("Investment Status: NO GAIN OR LOSS");

        System.out.println("--------------------------------------");

        if (assetWeight > 50) {
            System.out.println("WARNING: High concentration risk. More than 50% of your portfolio is in one asset.");
        } else if (assetWeight > 25) {
            System.out.println("NOTICE: Moderate concentration risk. Consider spreading your investment.");
        } else {
            System.out.println("GOOD DIVERSIFICATION: No single asset exceeds 25% of your portfolio.");
        }

        System.out.println("--------------------------------------");
        System.out.println("Calculation completed successfully.");
        System.out.println("======================================");
    }
}
