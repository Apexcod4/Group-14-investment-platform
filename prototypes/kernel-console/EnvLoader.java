import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

/** Reads KEY=VALUE lines from a .env file. Java has no built-in way to do this. */
final class EnvLoader {
    private static final Map<String, String> FILE_VALUES = new HashMap<>();

    static {
        Path path = Paths.get(".env");
        if (Files.exists(path)) {
            try {
                for (String line : Files.readAllLines(path)) {
                    line = line.trim();
                    if (line.isEmpty() || line.startsWith("#") || !line.contains("=")) continue;
                    int eq = line.indexOf('=');
                    String key = line.substring(0, eq).trim();
                    String value = line.substring(eq + 1).trim();
                    if (value.length() >= 2 && (value.startsWith("\"") && value.endsWith("\"")
                            || value.startsWith("'") && value.endsWith("'"))) {
                        value = value.substring(1, value.length() - 1);
                    }
                    FILE_VALUES.put(key, value);
                }
            } catch (IOException e) {
                System.out.println("Could not read .env: " + e.getMessage());
            }
        }
    }

    private EnvLoader() {}

    /** Real environment variables win; otherwise the .env file; otherwise null. */
    static String get(String key) {
        String fromSystem = System.getenv(key);
        return fromSystem != null && !fromSystem.isBlank() ? fromSystem : FILE_VALUES.get(key);
    }

    static String get(String key, String fallback) {
        String v = get(key);
        return v == null || v.isBlank() ? fallback : v;
    }
}
