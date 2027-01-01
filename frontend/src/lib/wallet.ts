import type { WalletTransaction } from "./api";

/** Plain-language activity for a wallet entry, from the reference the back end stored with it. */
export function describeEntry(t: WalletTransaction): { title: string; method: string } {
  if (t.reference.startsWith("FUND-")) return { title: "Simulated deposit", method: "Practice top-up" };
  if (t.reference.startsWith("ORDER-")) return { title: "Asset purchase", method: "Your order" };
  if (t.reference.startsWith("PORTFOLIO-")) return { title: "Portfolio purchase", method: "Built by Kernel" };
  const plan = /^PLAN-(\d+)-/.exec(t.reference);
  if (plan) return { title: "Auto-invest run", method: `Plan ${plan[1]}` };
  return { title: "Wallet entry", method: t.reference };
}

/** Newest first; the id settles entries saved in the same moment. */
export const newestFirst = (list: WalletTransaction[]) =>
  [...list].sort((a, b) => b.createdAt.localeCompare(a.createdAt) || b.id - a.id);
