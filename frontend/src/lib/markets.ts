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

export const signed = (n: number) => `${n > 0 ? "+" : n < 0 ? "-" : ""}${Math.abs(n).toFixed(2)}%`;
