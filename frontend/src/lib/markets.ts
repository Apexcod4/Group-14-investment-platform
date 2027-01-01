import type { Asset } from "@/lib/api";
import { naira } from "@/lib/format";

export const CLASS_LABEL: Record<Asset["assetClass"], string> = {
  NG_STOCK: "NGX",
  US_STOCK: "US stock",
  ETF: "US ETF",
  FIXED_INCOME: "Bond",
};

/** Price as shown to a member: naira for Nigerian assets, dollars for US ones. */
export const priceOf = (a: Asset) => (a.currency === "NGN" ? naira(a.lastPrice) : `$${a.lastPrice.toFixed(2)}`);

/** The smallest order Kernel takes, for any asset. The server refuses anything lower (PortfolioService.MIN_ORDER). */
export const MIN_ORDER = 1000;

/** Smallest auto-invest amount in naira. The server refuses anything lower (InvestPlan.MIN_AMOUNT). */
export const MIN_PLAN = 100;

/** Bonds and money market funds pay a set rate today; a dividend is only what is expected, so the two are named differently. */
export const yieldLabel = (a: Asset) => (a.assetClass === "FIXED_INCOME" ? "Present yield" : "Expected yield");

/** Yearly yield in words. Very small yields keep a second decimal, so 0.03% doesn't read as nothing. */
export function yieldOf(a: Asset): string {
  const pct = a.dividendYield * 100;
  if (pct <= 0) return "No dividend";
  return `${pct.toFixed(pct < 0.1 ? 2 : 1)}% a year`;
}

export const signed = (n: number) => `${n > 0 ? "+" : n < 0 ? "-" : ""}${Math.abs(n).toFixed(2)}%`;

/** Every screen shows risk from 1 to 5, as assets are rated. The suggestion engine works in 1 to 10, exactly double. */
export const riskOf5 = (engineRisk: number) => engineRisk / 2;

/** Highest asset risk allowed for each quiz result, on the engine's 1 to 10 scale. */
export const RISK_LIMIT: Record<string, number> = { CONSERVATIVE: 4, MODERATE: 7, GROWTH: 10 };

/** The same limit as members see it. Ratings are whole numbers, so 7 of 10 lets in assets up to 3 of 5. */
export const shownLimit = (engineLimit: number) => Math.floor(riskOf5(engineLimit));

/** What kind of prices these are, worked out from the data, so the wording is right once real closes are loaded. */
export function priceNote(assets: Pick<Asset, "priceAsOf">[]): string {
  const real = assets.filter((a) => a.priceAsOf !== null).length;
  if (real === 0) return "Prices are samples for practice, not real market prices.";
  if (real === assets.length) return "Prices are end-of-day, not live.";
  return "Some prices are end-of-day and the rest are samples. None are live.";
}
