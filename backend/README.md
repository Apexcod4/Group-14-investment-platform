# Kernel back end

Spring Boot 3, Java 21, PostgreSQL, Flyway.

## Run locally

```bash
# 1. database (from the repo root)
docker compose up -d

# 2. API (from this folder)
mvn spring-boot:run
```

No Docker? Run with a built-in in-memory database instead (data is lost when you stop it):

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=h2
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
| `com.kernel.account` | Part 1 | sign-up, sign-in (session cookie plus CSRF token), profile, goals, risk quiz, learning hub, admin |
| `com.kernel.wallet` | Part 2 | wallet, funding, transactions (`/api/wallet/...`) |
| `com.kernel.portfolio` | Part 4 | portfolios and holdings (`/api/portfolios`), holding maths and performance report (`/api/analytics/performance`) |
| `com.kernel.automation` | Part 5 | invest plans and the scheduler |

## Main endpoints

| Method and path | What it does |
|---|---|
| `GET /api/assets` | the asset catalog. `priceAsOf` is the date of the current price, or null for a sample value |
| `GET /api/assets/{symbol}/history?limit=30` | the latest closing prices for one asset, oldest first, for charts |
| `POST /api/recommendations` with `{"amount": 50000, "riskLimit": 6}` | members only. Up to three portfolio options with a "Why this?" reason each, for up to NGN 1,000,000,000. `riskLimit` (1 to 10) is optional and leaves out riskier assets |
| `GET /api/auth/csrf`, `POST /api/auth/register\|login\|logout` | sign-up and sign-in. Send the CSRF token in the named header on every write to an account route |
| `GET /api/me`, `PUT /api/me/profile`, `PUT /api/me/goals`, `POST /api/me/risk` | the signed-in member's profile, goals and risk quiz (`GET /api/risk/questions`) |
| `GET /api/lessons`, `/api/admin/users`, `/api/admin/lessons` | learning hub, and administrator tools (ADMIN only) |
| `GET /api/lessons/completed`, `POST /api/lessons/{id}/complete` | which lessons the signed-in member has finished; marking one done is safe to repeat |
| `POST /api/wallet/create` | create a wallet |
| `POST /api/wallet/fund?amount=5000` | add money (minimum 100). Send the same `reference` (up to 40 characters) to retry safely; it only has to be unique among your own top-ups |
| `GET /api/wallet`, `GET /api/wallet/transactions` | balance and history |
| `POST /api/portfolios` with `{"name":"Starter","items":[{"symbol":"GTCO","amount":3000}]}`, `GET /api/portfolios`, `GET /api/portfolios/{id}` | buy a portfolio from the wallet, at least NGN 1,000 per asset (units are worked out on the server), list and read your own |
| `GET /api/portfolios/{id}/performance` | gain, percent return and concentration of your own portfolio, from its real holdings (no Sharpe ratio yet) |
| `GET /api/fx` | the dollar-to-naira rate Kernel uses (configuration, not live) |
| `GET /api/plans` | every plan on your own portfolios, soonest run first |
| `GET /api/assets/changes` | movement between the last two closes, for assets with at least two real closes |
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

## Auto-invest runs

Plans are checked on a schedule (hourly by default). When `AUTOMATION_ENABLED=true`, each due plan takes its amount from
the portfolio owner's wallet, splits it by the portfolio's target weights and adds the units to the holdings, in one
transaction. A wallet that is short counts as a failed run, and a plan is suspended after repeated failures.
While an administrator has disabled the owner, runs are skipped: nothing is charged and it is not a failed run.
The smallest plan is NGN 100. A slice too small to buy a millionth of a unit goes to the largest slice instead.
A plan whose runs were missed (it was paused, or the server was off) is charged at most once and then carries on from the
next date in the future; resuming a paused plan charges nothing for the gap. A first run in the past is refused.
It is off by default on your own computer and on in `render.yaml`. `AUTOMATION_CRON` changes how often it runs (Spring cron format).

## Currencies

Wallets, budgets and portfolios are in naira. US assets are priced in dollars and are converted to naira at one
configured rate when recommending and buying: set `USD_NGN_RATE` (naira per US dollar) to a current rate. The default
of 1500 is only a placeholder. The rate is not live data.

## Accounts and sign-in

The account routes, the wallet (`/api/wallet`), plans (`/api/plans`), portfolios and full recommendations need a session, and writes need the CSRF token.
The wallet is always the signed-in member's own (no `userId` parameter). Plans can only be created for, and read or
changed on, the member's own portfolios; anyone else gets 404. Assets, the guest preview
(`/api/recommendations/preview`, which never calls the AI service) and analytics stay open.
Still to move over: recommendations could read the wallet balance and the member's quiz result.

To create the first administrator, set `ADMIN_EMAIL` and `ADMIN_PASSWORD` (12 characters or more) before the first start.
There is no default password. Set `COOKIE_SECURE=true` once the site is served over https.
Members who register are always investors.

## Database changes

Never edit an applied migration. Add a new file in `src/main/resources/db/migration`
named `V4__what_changed.sql`, `V5__...` and so on (`V2` is the price history table, `V3` the account fields). Hibernate only validates the schema,
Flyway owns it.

## Market data

`src/main/resources/data/sample-prices.csv` holds the asset catalog with illustrative sample prices.
They are placeholders, not real market data.

### Real end-of-day prices

`src/main/resources/data/price-history.csv` (`symbol,date,close`) holds real daily closes.
On start-up the app loads it into the `price_history` table and moves each asset's current price to
its latest close, and the front end then labels prices "End-of-day prices as of <date>".
It is safe to restart: rows already stored are skipped, and an older file can never roll a price back.
The file is empty until you fill it:

```bash
# from this folder, Java 21, no build step
# Windows CMD:  set ALPHAVANTAGE_KEY=your_key      PowerShell:  $env:ALPHAVANTAGE_KEY="your_key"
export ALPHAVANTAGE_KEY=...   # free key: alphavantage.co/support/#api-key   (US stocks and ETFs)
export ITICK_TOKEN=...        # itick.org                                    (NGX stocks)
java tools/FetchPrices.java --days 60
```

- Keys are read from the environment only. Never put them in a file you commit.
- Alpha Vantage's free key allows 5 calls a minute and 25 a day (more for verified educational projects),
  so the tool pauses 13 seconds between calls. Run `--only US` or `--only NG` to fetch one market at a time.
- The iTick call was written from a third-party article and has not been run against the real service.
  If a symbol is missing it is listed at the end. The NGX also sells end-of-day history (with a student
  discount); to use that instead, save the rows in the same `symbol,date,close` format.
- Fixed-income products (NGTBILL, FGNBOND, MMFUND) have no daily closes and keep sample prices.
- To load a different file without rebuilding, set `KERNEL_PRICES_FILE` to its path.
- Check each provider's terms before committing fetched prices to a public repository.

To add a live source later, implement `MarketDataProvider` and mark the new class `@Primary`.
