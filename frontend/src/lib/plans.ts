import type { Plan } from "./api";

const DAY_MS = 86_400_000;

/** What an active plan adds in a month; a weekly plan runs 52 times a year. */
export const monthlyAmount = (p: Plan) => (p.frequency === "WEEKLY" ? (p.amount * 52) / 12 : p.amount);

/** How many times an active plan will run in the next `days` days. */
export function runsWithin(plan: Plan, days: number, now: number): number {
  if (plan.status !== "ACTIVE") return 0;
  const first = new Date(plan.nextRun).getTime();
  const end = now + days * DAY_MS;
  if (first > end) return 0;
  if (plan.frequency === "MONTHLY") return 1;
  return Math.floor((end - Math.max(first, now)) / (7 * DAY_MS)) + 1;
}
