# Kernel back end

Spring Boot 3, Java 21, PostgreSQL, Flyway.

## Run locally

```bash
# 1. database (from the repo root)
docker compose up -d

# 2. API (from this folder)
mvn spring-boot:run
```

Check it: <http://localhost:8080/api/health> and <http://localhost:8080/api/assets>.

## Test

```bash
mvn verify
```

Tests run on an in-memory H2 database (profile `test`), so no PostgreSQL is needed.

## Package layout (one owner per feature)

| Package | Owner | Purpose |
|---|---|---|
| `com.kernel.common` | shared | health check, clock, `Formatting` helpers |
| `com.kernel.asset` | Part 3 | asset catalog and seeding |
| `com.kernel.marketdata` | Part 3 | `MarketDataProvider` and providers |
| `com.kernel.recommendation` | Part 3 | `AllocationStrategy` engine, options, `POST /api/recommendations` |
| `com.kernel.ai` | Part 3 | `GeminiClient`: the "Why this?" text (optional, needs `KERNEL_AI_KEY`) |
| `com.kernel.auth` | Part 1 | users, login, JWT (to add) |
| `com.kernel.wallet` | Part 2 | wallet, funding, transactions (`/api/wallet/...`) |
| `com.kernel.portfolio` | Part 4 | holding maths and performance report (`/api/analytics/performance`); holdings storage still to add |
| `com.kernel.automation` | Part 5 | invest plans and the scheduler |

## Main endpoints

| Method and path | What it does |
|---|---|
| `GET /api/assets` | the asset catalog |
| `POST /api/recommendations` with `{"amount": 50000}` | up to three portfolio options with a "Why this?" reason each |
| `POST /api/wallet/create?userId=1` | create a wallet |
| `POST /api/wallet/fund?userId=1&amount=5000` | add money (minimum 100). Send the same `reference` to retry safely |
| `GET /api/wallet?userId=1`, `GET /api/wallet/transactions?userId=1` | balance and history |
| `POST /api/plans`, `GET /api/plans/{id}`, `POST /api/plans/{id}/pause\|resume\|cancel` | auto-invest plans |
| `POST /api/analytics/performance` | gain, return, Sharpe ratio and concentration for given figures |

## AI explanations

The "Why this?" text comes from Google's Gemini when a key is set, and from built-in text otherwise.
Set the key as an environment variable before starting the back end:

```
set KERNEL_AI_KEY=your-key-here        (Windows CMD)
$env:KERNEL_AI_KEY="your-key-here"     (PowerShell)
```

Never put a real key in a file that is committed.

## Database changes

Never edit an applied migration. Add a new file in `src/main/resources/db/migration`
named `V2__what_changed.sql`, `V3__...` and so on. Hibernate only validates the schema,
Flyway owns it.

## Market data

`src/main/resources/data/sample-prices.csv` holds illustrative sample prices.
They are placeholders, not real market data. To add a real source, implement
`MarketDataProvider` and mark the new class `@Primary`.
