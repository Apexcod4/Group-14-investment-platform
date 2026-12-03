import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/** Asks Gemini to explain, in plain English, why a recommendation option suits a client. */
class GeminiClient {
    private final String apiKey;
    private final String model;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    GeminiClient() {
        String key = EnvLoader.get("kernelAI");                       // the name used in your .env
        this.apiKey = key != null ? key : EnvLoader.get("GEMINI_API_KEY");
        this.model = EnvLoader.get("GEMINI_MODEL", "gemini-2.5-flash");
    }

    boolean isConfigured() { return apiKey != null && !apiKey.isBlank(); }

    String explain(RecommendationOption option, BigDecimal cash) throws Exception {
        if (!isConfigured()) throw new IllegalStateException("No kernelAI key found in .env");

        StringBuilder prompt = new StringBuilder();
        prompt.append("You are the explanation voice of Kernel, a Nigerian investment budgeting app. ")
              .append("In 3 short sentences of plain English, explain why the option below suits a client. ")
              .append("Mention the risk level and how the money is spread. Do not promise returns and do not ")
              .append("give legal or tax advice. Use only the facts given.\n\n")
              .append("Option: ").append(option.name).append("\n")
              .append("Client wallet: NGN ").append(Fmt.money(cash)).append("\n")
              .append("Overall risk: ").append(option.riskScore()).append("/10 (")
              .append(Fmt.riskLevel(option.riskScore())).append(")\n")
              .append("Allocation:\n");
        for (RecommendedItem i : option.items) {
            prompt.append("- ").append(i.investment().name)
                  .append(": NGN ").append(Fmt.money(i.amount()))
                  .append(", risk ").append(i.investment().risk).append("/10")
                  .append(", expected income ").append(i.investment().annualIncomeRate).append("% a year\n");
        }

        String body = "{\"contents\":[{\"parts\":[{\"text\":\"" + jsonEscape(prompt.toString()) + "\"}]}],"
                + "\"generationConfig\":{\"temperature\":0.4,\"maxOutputTokens\":1024}}";

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("https://generativelanguage.googleapis.com/v1beta/models/" + model + ":generateContent"))
                .timeout(Duration.ofSeconds(30))
                .header("Content-Type", "application/json")
                .header("x-goog-api-key", apiKey)       // key goes in a header, never in the URL
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            String b = response.body();
            throw new RuntimeException("Gemini returned HTTP " + response.statusCode() + ": "
                    + b.substring(0, Math.min(200, b.length())).replace("\n", " "));
        }
        String text = extractFirstText(response.body());
        if (text.isBlank()) throw new RuntimeException("Gemini returned no text");
        return text.trim();
    }

    // ---------- tiny JSON helpers (no libraries) ----------
    private static String jsonEscape(String s) {
        StringBuilder sb = new StringBuilder();
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"'  -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default   -> { if (c < 0x20) sb.append(String.format("\\u%04x", (int) c)); else sb.append(c); }
            }
        }
        return sb.toString();
    }

    /** Pulls the first "text": "..." value out of Gemini's reply and decodes its escapes. */
    private static String extractFirstText(String json) {
        int k = json.indexOf("\"text\"");
        if (k < 0) return "";
        int start = json.indexOf('"', json.indexOf(':', k) + 1);
        if (start < 0) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = start + 1; i < json.length(); i++) {
            char c = json.charAt(i);
            if (c == '"') break;
            if (c == '\\' && i + 1 < json.length()) {
                char n = json.charAt(++i);
                switch (n) {
                    case 'n' -> sb.append('\n');
                    case 't' -> sb.append('\t');
                    case 'r' -> sb.append('\r');
                    case 'u' -> { sb.append((char) Integer.parseInt(json.substring(i + 1, i + 5), 16)); i += 4; }
                    default  -> sb.append(n);
                }
            } else sb.append(c);
        }
        return sb.toString();
    }
}
