import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Downloads recent end-of-day closing prices into src/main/resources/data/price-history.csv.
 *
 * Run it from the backend folder with Java 21, no build step and no libraries:
 *
 *   java tools/FetchPrices.java --days 60
 *
 * Keys come from environment variables and are never printed or written to a file:
 *   ALPHAVANTAGE_KEY  free key from alphavantage.co/support/#api-key  (US stocks and ETFs)
 *   ITICK_TOKEN       token from itick.org                            (NGX stocks)
 * A source whose key is missing is skipped, so you can fetch one market at a time.
 *
 * Options:
 *   --days N      keep closes from the last N calendar days (default 60)
 *   --only US|NG  fetch only one market
 *   --out FILE    output file (default src/main/resources/data/price-history.csv)
 *   --catalog F   asset list to read symbols from (default src/main/resources/data/sample-prices.csv)
*   --fast        no pause between calls (only for testing against a local mock)
 *
 * Existing rows in the output file are kept; new rows are merged in, so re-running is safe.
 * Check each provider's terms before you commit the output file to a public repository.
 */
public class FetchPrices {

    static final String AV_BASE = env("AV_BASE", "https://www.alphavantage.co");
    static final String ITICK_BASE = env("ITICK_BASE", "https://api-free.itick.org");
    static final ZoneId LAGOS = ZoneId.of("Africa/Lagos");
    static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build();

    public static void main(String[] args) throws Exception {
        int days = 60;
        String only = "ALL";
        Path out = Path.of("src/main/resources/data/price-history.csv");
        Path catalog = Path.of("src/main/resources/data/sample-prices.csv");
        boolean fast = false;
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--days" -> days = Integer.parseInt(args[++i]);
                case "--only" -> only = args[++i].toUpperCase();
                case "--out" -> out = Path.of(args[++i]);
                case "--catalog" -> catalog = Path.of(args[++i]);
                case "--fast" -> fast = true;
                default -> throw new IllegalArgumentException("Unknown option " + args[i]);
            }
        }
        LocalDate cutoff = LocalDate.now().minusDays(days);

        List<String[]> assets = readCatalog(catalog); // {symbol, assetClass}
        Map<String, String> rows = readExisting(out);   // "SYMBOL|date" -> close
        int before = rows.size();
        List<String> failed = new ArrayList<>();
        boolean attempted = false;

        String avKey = System.getenv("ALPHAVANTAGE_KEY");
        String itickToken = System.getenv("ITICK_TOKEN");

        if (!only.equals("NG")) {
            if (blank(avKey)) {
                System.out.println("Skipping US stocks and ETFs: ALPHAVANTAGE_KEY is not set.");
            } else {
                attempted = true;
                for (String[] a : assets) {
                    if (!a[1].equals("US_STOCK") && !a[1].equals("ETF")) continue;
                    fetchAlphaVantage(a[0], avKey, cutoff, rows, failed);
                    pause(fast ? 0 : 13_000); // free tier allows 5 calls a minute
                }
            }
        }
        if (!only.equals("US")) {
            if (blank(itickToken)) {
                System.out.println("Skipping NGX stocks: ITICK_TOKEN is not set.");
            } else {
                attempted = true;
                for (String[] a : assets) {
                    if (!a[1].equals("NG_STOCK")) continue;
                    fetchItick(a[0], itickToken, days, cutoff, rows, failed);
                    pause(fast ? 0 : 13_000); // iTick free plan allows 5 calls a minute
                }
            }
        }

        if (!attempted) {
            System.out.println("Nothing fetched, so " + out + " was not changed. Set ALPHAVANTAGE_KEY and/or ITICK_TOKEN.");
            return;
        }
        write(out, rows);
        System.out.printf("Wrote %s: %d rows (%d new).%n", out, rows.size(), rows.size() - before);
        if (!failed.isEmpty()) {
            System.out.println("No data for: " + String.join(", ", failed));
            System.out.println("Fixed-income products (NGTBILL, FGNBOND, MMFUND) have no daily closes and keep sample prices.");
        }
    }

    // ---- Alpha Vantage: TIME_SERIES_DAILY as CSV (timestamp,open,high,low,close,volume), newest first ----

    static void fetchAlphaVantage(String symbol, String key, LocalDate cutoff,
                                  Map<String, String> rows, List<String> failed) {
        String url = AV_BASE + "/query?function=TIME_SERIES_DAILY&outputsize=compact&datatype=csv"
                + "&symbol=" + enc(symbol) + "&apikey=" + enc(key);
        String body = get(url, Map.of(), symbol);
        if (body == null) { // get() already printed why
            failed.add(symbol);
            return;
        }
        if (!body.stripLeading().startsWith("timestamp")) {
            // Alpha Vantage answers with a plain message (rate limit, bad symbol) instead of CSV.
            System.out.println(symbol + ": " + firstLine(body.replaceAll("\\s+", " ")));
            failed.add(symbol);
            return;
        }
        int kept = 0;
        String[] lines = body.split("\\R");
        for (int i = 1; i < lines.length; i++) {
            String[] p = lines[i].split(",");
            if (p.length < 5) continue;
            LocalDate date = LocalDate.parse(p[0].strip());
            if (date.isBefore(cutoff)) continue;
            rows.put(symbol + "|" + date, p[4].strip());
            kept++;
        }
        System.out.println(symbol + ": " + kept + " closes");
        if (kept == 0) failed.add(symbol);
    }

    // ---- iTick: GET /stock/kline?region=NG&code=SYMBOL&kType=8 (daily), bars with t (ms) and c (close) ----

    static final Pattern BAR = Pattern.compile("\\{[^{}]*\\}");
    static final Pattern T = Pattern.compile("\"t\"\\s*:\\s*(\\d+)");
    static final Pattern C = Pattern.compile("\"c\"\\s*:\\s*(-?[0-9.]+(?:[eE][-+]?\\d+)?)");

    static void fetchItick(String symbol, String token, int days, LocalDate cutoff,
                           Map<String, String> rows, List<String> failed) {
        String url = ITICK_BASE + "/stock/kline?region=NG&kType=8&limit=" + days + "&code=" + enc(symbol);
        String body = get(url, Map.of("accept", "application/json", "token", token), symbol);
        if (body == null) { // get() already printed why
            failed.add(symbol);
            return;
        }
        if (!body.matches("(?s).*\"code\"\\s*:\\s*0\\b.*")) {
            System.out.println(symbol + ": " + firstLine(body));
            failed.add(symbol);
            return;
        }
        int kept = 0;
        Matcher bars = BAR.matcher(body);
        while (bars.find()) {
            Matcher t = T.matcher(bars.group());
            Matcher c = C.matcher(bars.group());
            if (!t.find() || !c.find()) continue;
            LocalDate date = Instant.ofEpochMilli(Long.parseLong(t.group(1))).atZone(LAGOS).toLocalDate();
            if (date.isBefore(cutoff)) continue;
            rows.put(symbol + "|" + date, c.group(1));
            kept++;
        }
        System.out.println(symbol + ": " + kept + " closes");
        if (kept == 0) failed.add(symbol);
    }

    // ---- files ----

    static List<String[]> readCatalog(Path file) throws IOException {
        List<String[]> assets = new ArrayList<>();
        for (String line : Files.readAllLines(file)) {
            String text = line.strip();
            if (text.isEmpty() || text.startsWith("#") || text.startsWith("symbol,")) continue;
            String[] p = text.split(",");
            assets.add(new String[] {p[0].strip(), p[2].strip()});
        }
        return assets;
    }

    static Map<String, String> readExisting(Path file) throws IOException {
        Map<String, String> rows = new TreeMap<>();
        if (!Files.exists(file)) return rows;
        for (String line : Files.readAllLines(file)) {
            String text = line.strip();
            if (text.isEmpty() || text.startsWith("#") || text.startsWith("symbol,")) continue;
            String[] p = text.split(",");
            if (p.length == 3) rows.put(p[0].strip().toUpperCase() + "|" + p[1].strip(), p[2].strip());
        }
        return rows;
    }

    static void write(Path file, Map<String, String> rows) throws IOException {
        StringBuilder sb = new StringBuilder();
        sb.append("# End-of-day closing prices: symbol,date,close  (each asset's own currency).\n");
        sb.append("# Last fetched ").append(LocalDate.now()).append(" by backend/tools/FetchPrices.java.\n");
        sb.append("# Sources: Alpha Vantage (US stocks, ETFs) and iTick (NGX stocks). Check their terms before redistributing.\n");
        sb.append("symbol,date,close\n");
        for (Map.Entry<String, String> e : new TreeMap<>(rows).entrySet()) {
            sb.append(e.getKey().replace('|', ',')).append(',').append(e.getValue()).append('\n');
        }
        if (file.getParent() != null) Files.createDirectories(file.getParent());
        Files.writeString(file, sb.toString(), StandardCharsets.UTF_8);
    }

    // ---- small helpers ----

    /** Returns the body for a 200 response, otherwise null. Never prints the URL, which holds the key. */
    static String get(String url, Map<String, String> headers, String symbol) {
        try {
            HttpRequest.Builder req = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(30)).GET();
            headers.forEach(req::header);
            HttpResponse<String> res = HTTP.send(req.build(), HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() != 200) {
                System.out.println(symbol + ": HTTP " + res.statusCode());
                return null;
            }
            return res.body();
        } catch (IOException | InterruptedException e) {
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            System.out.println(symbol + ": " + e.getClass().getSimpleName());
            return null;
        }
    }

    static void pause(long millis) {
        if (millis <= 0) return;
        try { Thread.sleep(millis); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }

    static String firstLine(String s) { return s.length() > 160 ? s.substring(0, 160) + "..." : s; }
    static String enc(String s) { return URLEncoder.encode(s, StandardCharsets.UTF_8); }
    static boolean blank(String s) { return s == null || s.isBlank(); }
    static String env(String name, String fallback) {
        String v = System.getenv(name);
        return blank(v) ? fallback : v;
    }
}
