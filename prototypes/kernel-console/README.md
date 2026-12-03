# Kernel console prototype

The first working version of Kernel's recommendation, portfolio and dividend logic, written as a plain
Java console program with CSV files for storage. It is kept here as a reference and a quick demo.

**The real versions of this logic now live in the Spring Boot back end** (`backend/src/main/java/com/kernel/`).
Change those, not these files.

| Console file | Where it went in the back end |
|---|---|
| `RecommendationEngine.java` | `recommendation/BandAllocationStrategy.java` (behind the `AllocationStrategy` interface) |
| `RecommendationOption.java`, `RecommendedItem.java` | `recommendation/RecommendationOption.java`, `RecommendedItem.java` |
| `Investment.java` | `recommendation/Candidate.java` (built from the `assets` table) |
| `GeminiClient.java`, `EnvLoader.java` | `ai/GeminiClient.java` (key from `KERNEL_AI_KEY`) |
| `Holding.java` | `portfolio/HoldingPerformance.java` |
| `KernelCalculator.java` | `portfolio/PerformanceReport.java` and `POST /api/analytics/performance` |
| `Fmt.java` | `common/Formatting.java` |
| `Portfolio.java`, `PortfolioStore.java` | Not ported yet: holdings will use the `holdings` table and the wallet |

## Run it

Needs Java 21. From this folder:

```
javac *.java
java KernelApp
java KernelCalculator
```

For AI-written explanations, copy `.env.example` to `.env` and set `kernelAI=` to your own Gemini key.
Without a key it uses built-in text. The program creates `investments.csv` and `portfolio.csv` here on first run.
