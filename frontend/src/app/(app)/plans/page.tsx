"use client";

import Link from "next/link";
import { useEffect, useMemo, useState } from "react";
import { Icon } from "@/components/app/Icon";
import { Loading } from "@/components/app/Loading";
import { useSession } from "@/components/Session";
import { changePlan, createPlan, listPlans, listPortfolios, type Frequency, type Plan, type PlanStatus, type Portfolio } from "@/lib/api";
import { naira, wholeNaira, when } from "@/lib/format";
import { monthlyAmount, runsWithin } from "@/lib/plans";
import { MIN_PLAN } from "@/lib/markets";
import { validatePlan } from "@/lib/plan-rules";
import { Term } from "@/components/app/Term";
import { settled, usePageData } from "@/lib/usePageData";

const STATUS: Record<PlanStatus, { label: string; chip: string }> = {
  ACTIVE: { label: "Active", chip: "gain" },
  PAUSED: { label: "Paused", chip: "quiet" },
  SUSPENDED: { label: "Suspended", chip: "loss" },
  COMPLETED: { label: "Completed", chip: "quiet" },
  CANCELLED: { label: "Cancelled", chip: "quiet" },
};

const OPEN: PlanStatus[] = ["ACTIVE", "PAUSED", "SUSPENDED"];
const weekday = (iso: string) => new Intl.DateTimeFormat("en-NG", { weekday: "long" }).format(new Date(iso));

interface Data {
  plans: Plan[];
  portfolios: Portfolio[];
}

async function load(shown: Data | null): Promise<Data> {
  const [plans, portfolios] = await Promise.allSettled([listPlans(), listPortfolios()]);
  return { plans: settled(plans, shown?.plans, []), portfolios: settled(portfolios, shown?.portfolios, []) };
}

const NO_PORTFOLIOS: Portfolio[] = [];

export default function PlansPage() {
  const { account } = useSession();
  const { data, refresh } = usePageData("plans", load);
  const plans = data?.plans ?? null;
  const portfolios = data?.portfolios ?? NO_PORTFOLIOS;
  const [showForm, setShowForm] = useState(false);
  const [confirming, setConfirming] = useState<number | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const [portfolioId, setPortfolioId] = useState("");
  const [amount, setAmount] = useState("");
  const [frequency, setFrequency] = useState<Frequency>("WEEKLY");
  const [firstRun, setFirstRun] = useState("");

  // The form starts on the first portfolio, without changing a choice already made.
  useEffect(() => {
    setPortfolioId((current) => current || (portfolios[0] ? String(portfolios[0].id) : ""));
  }, [portfolios]);

  const summary = useMemo(() => {
    const all = plans ?? [];
    const active = all.filter((p) => p.status === "ACTIVE");
    const sum = (f: Frequency) => active.filter((p) => p.frequency === f).reduce((s, p) => s + p.amount, 0);
    const now = Date.now();
    return {
      pace: active.reduce((s, p) => s + monthlyAmount(p), 0),
      weekly: sum("WEEKLY"),
      monthly: sum("MONTHLY"),
      due: active.reduce((s, p) => s + runsWithin(p, 30, now) * p.amount, 0),
      next: [...active].sort((a, b) => a.nextRun.localeCompare(b.nextRun))[0],
      activeCount: active.length,
      pausedCount: all.filter((p) => p.status === "PAUSED" || p.status === "SUSPENDED").length,
    };
  }, [plans]);

  const rows = useMemo(
    () =>
      [...(plans ?? [])].sort((a, b) => {
        const open = Number(OPEN.includes(b.status)) - Number(OPEN.includes(a.status));
        return open || a.nextRun.localeCompare(b.nextRun);
      }),
    [plans],
  );

  const portfolioOf = (id: number) => portfolios.find((p) => p.id === id);

  async function onCreate(e: React.FormEvent) {
    e.preventDefault();
    setError(null);
    const amt = Number(amount);
    const problem = validatePlan(amt, new Date(firstRun));
    if (problem) return setError(problem);
    setBusy(true);
    try {
      await createPlan({ portfolioId: Number(portfolioId), amount: amt, frequency, firstRun });
      setAmount("");
      setShowForm(false);
      await refresh();
    } catch (err) {
      setError(err instanceof Error ? err.message : "Could not create the plan.");
    } finally {
      setBusy(false);
    }
  }

  async function onChange(id: number, action: "pause" | "resume" | "cancel") {
    setError(null);
    setConfirming(null);
    try {
      await changePlan(id, action);
      await refresh();
    } catch (err) {
      setError(err instanceof Error ? err.message : "Could not update the plan.");
    }
  }

  if (plans === null || !account) return <Loading />;

  return (
    <div className="k-dash">
      <section aria-label="Auto-invest summary" className="k-summary">
        <div className="k-card dark k-hero">
          <div className="k-row">
            <div>
              <span className="k-label">
                Monthly <Term k="auto-invest">auto-invest</Term> pace
              </span>
              <p className="k-hero-value">{naira(Math.round(summary.pace))}</p>
              <span className="k-label">{summary.next ? `Next debit ${when(summary.next.nextRun)}` : "No debit scheduled"}</span>
            </div>
          </div>
          <button type="button" className="k-btn sage wide" onClick={() => setShowForm((s) => !s)} aria-expanded={showForm}>
            Create auto-invest plan
          </button>
        </div>

        <div className="k-card k-alloc k-desk">
          <div className="k-row">
            <h2>Schedule breakdown</h2>
            <span className="k-chip sage">Consistent investing</span>
          </div>
          <p className="k-sub body">Invest a fixed amount on a set schedule so you stay consistent without timing the market.</p>
          <div className="k-tiles three">
            <div>
              <span className="k-label">Weekly plans</span>
              <p className="k-title">{wholeNaira(summary.weekly)}</p>
            </div>
            <div>
              <span className="k-label">Monthly plans</span>
              <p className="k-title">{wholeNaira(summary.monthly)}</p>
            </div>
            <div>
              <span className="k-label">Due in 30 days</span>
              <p className="k-title">{wholeNaira(summary.due)}</p>
            </div>
          </div>
        </div>
      </section>

      {showForm && (
        <form onSubmit={onCreate} className="k-card k-planform" aria-labelledby="new-plan">
          <h2 id="new-plan">New plan</h2>
          {portfolios.length === 0 ? (
            <p className="k-sub">
              You need a portfolio first. <Link href="/invest" className="k-link">Build one</Link>.
            </p>
          ) : (
            <div className="k-fields">
              <label>
                <span className="k-label">Portfolio</span>
                <select required value={portfolioId} onChange={(e) => setPortfolioId(e.target.value)}>
                  {portfolios.map((p) => (
                    <option key={p.id} value={p.id}>
                      {p.name}
                    </option>
                  ))}
                </select>
              </label>
              <label>
                <span className="k-label">Amount in naira</span>
                <input type="number" inputMode="decimal" min={MIN_PLAN} step="0.01" required value={amount} onChange={(e) => setAmount(e.target.value)} />
              </label>
              <label>
                <span className="k-label">How often</span>
                <select value={frequency} onChange={(e) => setFrequency(e.target.value as Frequency)}>
                  <option value="WEEKLY">Every week</option>
                  <option value="MONTHLY">Every month</option>
                </select>
              </label>
              <label>
                <span className="k-label">First investment</span>
                <input type="datetime-local" required value={firstRun} onChange={(e) => setFirstRun(e.target.value)} />
              </label>
            </div>
          )}
          <div className="k-row left">
            <button type="submit" className="k-btn dark" disabled={busy || portfolios.length === 0}>
              {busy ? "Creating" : "Create plan"}
            </button>
            <button type="button" className="k-quiet" onClick={() => setShowForm(false)}>
              Cancel
            </button>
          </div>
        </form>
      )}

      {error && (
        <p role="alert" className="k-error banner">
          {error}
        </p>
      )}

      <section aria-label="Configured plans" className="k-card k-table k-desk">
        <div className="k-table-head">
          <h2>Your recurring plans</h2>
          <span className="k-label">
            {summary.activeCount} active{summary.pausedCount > 0 ? `, ${summary.pausedCount} paused` : ""}
          </span>
        </div>
        <div className="k-scroll">
          <table>
            <thead>
              <tr>
                <th scope="col">Portfolio</th>
                <th scope="col">Schedule</th>
                <th scope="col" className="r">Amount</th>
                <th scope="col" className="r">Status</th>
                <th scope="col" className="r">
                  <span className="k-sr">Actions</span>
                </th>
              </tr>
            </thead>
            <tbody>
              {rows.map((p) => {
                const portfolio = portfolioOf(p.portfolioId);
                const symbols = portfolio?.holdings.map((h) => h.symbol) ?? [];
                const open = OPEN.includes(p.status);
                return (
                  <tr key={p.id}>
                    <td>
                      <strong>{portfolio?.name ?? `Portfolio ${p.portfolioId}`}</strong>
                      {symbols.length > 0 && (
                        <span className="k-sub inline">
                          {symbols.slice(0, 3).join(", ")}
                          {symbols.length > 3 ? ` +${symbols.length - 3}` : ""}
                        </span>
                      )}
                    </td>
                    <td className="k-sub">
                      {p.frequency === "WEEKLY" ? `Every ${weekday(p.nextRun)}` : "Every month"}
                      {open && <small>Next {when(p.nextRun)}</small>}
                      {p.status === "SUSPENDED" && <small>Stopped after {p.failedRuns} failed runs. Add money, then resume.</small>}
                    </td>
                    <td className="r k-price">{naira(p.amount)}</td>
                    <td className="r">
                      <span className={`k-chip ${STATUS[p.status].chip}`}>{STATUS[p.status].label}</span>
                    </td>
                    <td className="r">
                      <div className="k-row-actions">
                        {p.status === "ACTIVE" && (
                          <button type="button" className="k-btn soft small" onClick={() => onChange(p.id, "pause")}>
                            Pause
                          </button>
                        )}
                        {(p.status === "PAUSED" || p.status === "SUSPENDED") && (
                          <button type="button" className="k-btn dark small" onClick={() => onChange(p.id, "resume")}>
                            Resume
                          </button>
                        )}
                        {open &&
                          (confirming === p.id ? (
                            <>
                              <button type="button" className="k-btn danger small" onClick={() => onChange(p.id, "cancel")}>
                                Confirm cancel
                              </button>
                              <button type="button" className="k-quiet" onClick={() => setConfirming(null)}>
                                Keep
                              </button>
                            </>
                          ) : (
                            <button type="button" className="k-quiet" onClick={() => setConfirming(p.id)}>
                              Cancel plan
                            </button>
                          ))}
                      </div>
                    </td>
                  </tr>
                );
              })}
              {rows.length === 0 && (
                <tr>
                  <td colSpan={5}>
                    <div className="k-empty center">
                      <span className="k-empty-icon">
                        <Icon name="repeat" size={22} />
                      </span>
                      <p className="k-empty-title">No recurring plans yet</p>
                      <p>{portfolios.length ? "Pick a portfolio, an amount and how often. Kernel buys for you on schedule from your wallet." : "Auto-invest adds to a portfolio on a schedule. Build a portfolio first, then come back to automate it."}</p>
                      {portfolios.length ? (
                        <button type="button" className="k-btn dark" onClick={() => setShowForm(true)}>
                          Create your first plan
                        </button>
                      ) : (
                        <Link href="/invest?tab=build" className="k-btn dark">
                          Build a portfolio
                        </Link>
                      )}
                    </div>
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      </section>

      <section aria-label="Your plans" className="k-plancards">
        <p className="k-label">
          {summary.activeCount} active{summary.pausedCount > 0 ? `, ${summary.pausedCount} paused` : ""}
        </p>
        {rows.map((p) => {
          const portfolio = portfolioOf(p.portfolioId);
          const open = OPEN.includes(p.status);
          return (
            <div key={p.id} className="k-card k-plancard">
              <div className="k-plan-main">
                <div className="k-plan-title">
                  <strong>{portfolio?.name ?? `Portfolio ${p.portfolioId}`}</strong>
                  <span className={`k-chip ${STATUS[p.status].chip}`}>{STATUS[p.status].label}</span>
                </div>
                <small>
                  {naira(p.amount).replace(".00", "")} / {p.frequency === "WEEKLY" ? `week · ${weekday(p.nextRun)}s` : "month"}
                </small>
                {open && <small>Next {when(p.nextRun)}</small>}
                {p.status === "SUSPENDED" && <small>Stopped after {p.failedRuns} failed runs. Add money, then resume.</small>}
              </div>
              <div className="k-plan-actions">
                {p.status === "ACTIVE" && (
                  <button type="button" className="k-btn soft small" onClick={() => onChange(p.id, "pause")}>
                    Pause
                  </button>
                )}
                {(p.status === "PAUSED" || p.status === "SUSPENDED") && (
                  <button type="button" className="k-btn dark small" onClick={() => onChange(p.id, "resume")}>
                    Resume
                  </button>
                )}
                {open &&
                  (confirming === p.id ? (
                    <>
                      <button type="button" className="k-btn danger small" onClick={() => onChange(p.id, "cancel")}>
                        Confirm cancel
                      </button>
                      <button type="button" className="k-quiet" onClick={() => setConfirming(null)}>
                        Keep
                      </button>
                    </>
                  ) : (
                    <button type="button" className="k-quiet" onClick={() => setConfirming(p.id)}>
                      Cancel plan
                    </button>
                  ))}
              </div>
            </div>
          );
        })}
        {rows.length === 0 && (
          <div className="k-card">
            <div className="k-empty center">
              <span className="k-empty-icon">
                <Icon name="repeat" size={22} />
              </span>
              <p className="k-empty-title">No recurring plans yet</p>
              <p>{portfolios.length ? "Pick a portfolio, an amount and how often. Kernel buys for you on schedule from your wallet." : "Auto-invest adds to a portfolio on a schedule. Build a portfolio first, then come back to automate it."}</p>
              {portfolios.length ? (
                <button type="button" className="k-btn dark" onClick={() => setShowForm(true)}>
                  Create your first plan
                </button>
              ) : (
                <Link href="/invest?tab=build" className="k-btn dark">
                  Build a portfolio
                </Link>
              )}
            </div>
          </div>
        )}
      </section>
    </div>
  );
}
