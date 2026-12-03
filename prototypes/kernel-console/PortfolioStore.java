import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Saves and loads Kernel's data as two plain CSV files in the folder you run the program from:
 *   investments.csv : the investment parameters (risk, minimum, price, yearly income rate)
 *   portfolio.csv   : wallet cash + holdings (amount, units, date bought, dividends received)
 * KernelApp writes them; KernelCalculator reads them.
 */
class PortfolioStore {
    static final Path CATALOG = Paths.get("investments.csv");
    static final Path PORTFOLIO = Paths.get("portfolio.csv");

    static List<Investment> loadCatalog() throws IOException {
        if (!Files.exists(CATALOG)) {
            Files.writeString(CATALOG, String.join(System.lineSeparator(),
                "# name,risk(1-10),minAmount,price,annualIncomePercent  (sample figures: edit freely)",
                "Treasury bill (364-day),2,10000,1,18.0",
                "Money market fund,3,5000,1,16.0",
                "Eurobond fund,5,2000,1,9.0",
                "Balanced mutual fund,6,2000,1,10.0",
                "Bank shares (GTCO),9,1000,145.70,8.0") + System.lineSeparator());
        }
        List<Investment> list = new ArrayList<>();
        for (String line : Files.readAllLines(CATALOG)) {
            line = line.trim();
            if (line.isEmpty() || line.startsWith("#")) continue;
            String[] p = line.split(",");
            list.add(new Investment(p[0].trim(), Integer.parseInt(p[1].trim()),
                    p[2].trim(), p[3].trim(), p[4].trim()));
        }
        return list;
    }

    static Portfolio loadPortfolio(List<Investment> catalog) throws IOException {
        if (!Files.exists(PORTFOLIO)) return new Portfolio("50000");   // first run: sample NGN 50,000 wallet
        Portfolio pf = new Portfolio("0");
        for (String line : Files.readAllLines(PORTFOLIO)) {
            line = line.trim();
            if (line.isEmpty()) continue;
            String[] p = line.split(",");
            if (p[0].equals("#CASH")) { pf.cash = new BigDecimal(p[1]); continue; }
            if (line.startsWith("#")) continue;
            Investment inv = null;
            for (Investment i : catalog) if (i.name.equals(p[0])) inv = i;
            if (inv == null) {
                System.out.println("Skipping holding not in investments.csv: " + p[0]);
                continue;
            }
            pf.holdings.add(new Holding(inv, new BigDecimal(p[1]), new BigDecimal(p[2]),
                    LocalDate.parse(p[3]), new BigDecimal(p[4])));
        }
        return pf;
    }

    static void savePortfolio(Portfolio pf) throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add("#CASH," + pf.cash.toPlainString());
        lines.add("# name,amountInvested,units,boughtOn,dividendsReceived");
        for (Holding h : pf.holdings) {
            lines.add(h.investment.name + "," + h.amountInvested.toPlainString() + ","
                    + h.units.toPlainString() + "," + h.boughtOn + "," + h.dividendsReceived.toPlainString());
        }
        Files.write(PORTFOLIO, lines);
    }
}
