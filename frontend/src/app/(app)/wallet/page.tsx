"use client";

import Link from "next/link";
import { useCallback, useEffect, useMemo, useState } from "react";
import { Icon } from "@/components/app/Icon";
import { Term } from "@/components/app/Term";
import { useSession } from "@/components/Session";
import {
  createWallet,
  fundWallet,
  getWallet,
  listPlans,
  listTransactions,
  type Plan,
  type Wallet,
  type WalletTransaction,
} from "@/lib/api";
import { day, naira, wholeNaira } from "@/lib/format";
import { runsWithin } from "@/lib/plans";

const QUICK = [5000, 10000, 25000];
/** The smallest order on the Invest page; below this, cash can't be invested yet. */
const MIN_ORDER = 1000;
/** Plain-language activity for a wallet entry, from the reference the back end stored with it. */
function describe(t: WalletTransaction): { title: string; method: string } {
  if (t.reference.startsWith("FUND-")) return { title: "Simulated deposit", method: "Practice top-up" };
  if (t.reference.startsWith("PORTFOLIO-")) return { title: "Portfolio purchase", method: "Built by Kernel" };
  const plan = /^PLAN-(\d+)-/.exec(t.reference);
  if (plan) return { title: "Auto-invest run", method: `Plan ${plan[1]}` };
  return { title: "Wallet entry", method: t.reference };
}

/**
 * The next step that fits the wallet right now: a warning when auto-invest needs more than the cash,
 * a prompt to add money when there's too little to invest, or a prompt to invest when cash is sitting idle.
 */
function Nudge({ balance, left, busy, onAdd }: { balance: number; left: number; busy: boolean; onAdd: (n: number) => void }) {
  if (left < 0) {
    const need = Math.ceil(-left / 100) * 100;
    return (
      <section role="status" aria-label="Auto-invest shortfall" className="k-nudge warn">
        <span className="k-nudge-icon" aria-hidden="true">!</span>
        <div>
          <p className="k-nudge-title">Your auto-invest plans need {naira(-left)} more than you have</p>
          <p>
            Over the next 30 days your plans will take more than your wallet holds. A run the wallet can&apos;t cover fails, and a plan is paused
            after repeated failures.
          </p>
        </div>
        <div className="k-nudge-actions">
          <button type="button" className="k-btn dark" disabled={busy} onClick={() => onAdd(need)}>
            Add {wholeNaira(need)}
          </button>
          <Link href="/plans" className="k-link">
            Review plans
          </Link>
        </div>
      </section>
    );
  }
  if (left < MIN_ORDER) {
    return (
      <section aria-label="Next step" className="k-nudge">
        <span className="k-nudge-icon" aria-hidden="true">
          <Icon name="plus" size={18} />
        </span>
        <div>
          <p className="k-nudge-title">{balance === 0 ? "Your wallet is empty" : "Not quite enough to invest yet"}</p>
          <p>The smallest order is {wholeNaira(MIN_ORDER)}. Add some practice naira to make your {balance === 0 ? "first" : "next"} investment.</p>
        </div>
        <div className="k-nudge-actions">
          <Link href="/wallet/add" className="k-btn dark">
            Add money
          </Link>
        </div>
      </section>
    );
  }
  return (
    <section aria-label="Next step" className="k-nudge">
      <span className="k-nudge-icon" aria-hidden="true">
        <Icon name="bolt" size={18} />
      </span>
      <div>
        <p className="k-nudge-title">You have {wholeNaira(left)} ready to invest</p>
        <p>Cash in the wallet doesn&apos;t grow. Buy an asset you like, or let Kernel suggest a mix for your budget.</p>
      </div>
      <div className="k-nudge-actions">
        <Link href="/invest" className="k-btn dark">
          Buy an asset
        </Link>
        <Link href="/invest?tab=build" className="k-link">
          Let Kernel build it
        </Link>
      </div>
    </section>
  );
}

export default function WalletPage() {
  const { account } = useSession();
  const [wallet, setWallet] = useState<Wallet | null | undefined>(undefined);
  const [transactions, setTransactions] = useState<WalletTransaction[]>([]);
  const [plans, setPlans] = useState<Plan[]>([]);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const refresh = useCallback(async () => {
    const [w, t, p] = await Promise.allSettled([getWallet(), listTransactions(), listPlans()]);
    setWallet(w.status === "fulfilled" ? w.value : null);
    setTransactions(t.status === "fulfilled" ? t.value : []);
    setPlans(p.status === "fulfilled" ? p.value : []);
  }, []);

  useEffect(() => {
    void refresh();
  }, [refresh]);

  const dueSoon = useMemo(() => {
    const now = Date.now();
    return plans.reduce((s, p) => s + runsWithin(p, 30, now) * p.amount, 0);
  }, [plans]);

  const recent = useMemo(
    () => [...transactions].sort((a, b) => b.createdAt.localeCompare(a.createdAt) || b.id - a.id).slice(0, 20),
    [transactions],
  );

  async function add(n: number) {
    setError(null);
    if (!Number.isFinite(n) || n < 100) {
      setError("The smallest amount you can add is ₦100.");
      return;
    }
    setBusy(true);
    try {
      if (!wallet) await createWallet();
      await fundWallet(n);
      await refresh();
    } catch (err) {
      setError(err instanceof Error ? err.message : "Could not add money.");
    } finally {
      setBusy(false);
    }
  }

  if (wallet === undefined || !account) return <div className="k-dash" aria-busy="true" />;

  if (wallet === null) {
    return (
      <div className="k-dash">
        <div className="k-card k-empty">
          <h2>You have no wallet yet</h2>
          <p>Your wallet holds practice naira. Create it, then add some to start investing.</p>
          <button type="button" className="k-btn dark" disabled={busy} onClick={() => add(10000)}>
            Create wallet with ₦10,000
          </button>
          {error && (
            <p role="alert" className="k-error">
              {error}
            </p>
          )}
        </div>
      </div>
    );
  }

  const left = wallet.balance - dueSoon;

  return (
    <div className="k-dash">
      <section aria-label="Wallet summary" className="k-summary">
        <div className="k-card dark k-hero">
          <div className="k-row">
            <div>
              <span className="k-label">
                <Term k="available-cash" />
              </span>
              <p className="k-hero-value">{naira(wallet.balance)}</p>
            </div>
          </div>
          <div className="k-reserved">
            <span className="k-label">
              <Term k="due-auto-invest">Due for auto-invest in 30 days</Term>
            </span>
            <strong>{naira(dueSoon)}</strong>
          </div>
          <div className="k-actions">
            <Link href="/wallet/add" className="k-btn sage">
              Add money
            </Link>
            <Link href="/invest" className="k-btn outline">
              Invest this cash
            </Link>
          </div>
        </div>

        <div className="k-card k-alloc k-desk">
          <div className="k-row">
            <h2>Cash and quick top-up</h2>
            <span className="k-chip sage">Practice naira</span>
          </div>
          <div className="k-tiles">
            <div>
              <span className="k-label">
                <Term k="due-auto-invest">Due for auto-invest in 30 days</Term>
              </span>
              <p className="k-mid-value">{naira(dueSoon)}</p>
            </div>
            <div>
              <span className="k-label">{left >= 0 ? <Term k="free-to-invest">Free to invest</Term> : <Term k="shortfall" />}</span>
              <p className={`k-mid-value ${left < 0 ? "loss" : ""}`}>{naira(Math.abs(left))}</p>
            </div>
          </div>
          <p className="k-sum" aria-label={`Available cash ${naira(wallet.balance)}, minus ${naira(dueSoon)} due for auto-invest, ${left >= 0 ? "leaves" : "is short by"} ${naira(Math.abs(left))}`}>
            <span>{wholeNaira(wallet.balance)} available</span>
            <b aria-hidden="true">−</b>
            <span>{wholeNaira(dueSoon)} due</span>
            <b aria-hidden="true">=</b>
            <span className={left < 0 ? "loss" : "gain"}>
              {left >= 0 ? `${wholeNaira(left)} free to invest` : `${wholeNaira(-left)} short`}
            </span>
          </p>
            <div className="k-row k-topups">
              <span className="k-label">Quick practice top-up</span>
              <div className="k-row left">
                {QUICK.map((n) => (
                  <button key={n} type="button" className="k-pill" disabled={busy} onClick={() => add(n)}>
                    +{wholeNaira(n)}
                  </button>
                ))}
              </div>
            </div>
          {error && (
            <p role="alert" className="k-error">
              {error}
            </p>
          )}
        </div>
      </section>

      <Nudge balance={wallet.balance} left={left} busy={busy} onAdd={add} />

      <section aria-label="Cash breakdown" className="k-bento">
        <div className="k-card">
          <span className="k-label">{left >= 0 ? <Term k="free-to-invest">Free to invest</Term> : <Term k="shortfall" />}</span>
          <p className={`k-title ${left < 0 ? "loss" : ""}`}>{naira(Math.abs(left))}</p>
          <span className={`k-label ${left >= 0 ? "gain" : ""}`}>{left >= 0 ? "After auto-invest" : "For auto-invest"}</span>
        </div>
        <button type="button" className="k-card soft k-topup" disabled={busy} onClick={() => add(10000)}>
          <span className="k-label">Instant top-up</span>
          <p className="k-title">+{wholeNaira(10000)}</p>
          <span className="k-label">Practice credit</span>
        </button>
      </section>
      {error && (
        <p role="alert" className="k-error k-phone-error">
          {error}
        </p>
      )}

      <section aria-label="Wallet activity" className="k-card k-table k-desk">
        <div className="k-table-head">
          <h2>Recent wallet activity</h2>
          <span className="k-label">
            {recent.length} {recent.length === 1 ? "entry" : "entries"}
          </span>
        </div>
        <div className="k-scroll">
          <table>
            <thead>
              <tr>
                <th scope="col">Activity</th>
                <th scope="col">Method</th>
                <th scope="col">Date</th>
                <th scope="col" className="r">Amount</th>
              </tr>
            </thead>
            <tbody>
              {recent.map((t) => {
                const d = describe(t);
                const credit = t.type === "CREDIT";
                return (
                  <tr key={t.id}>
                    <td>
                      <strong>{d.title}</strong>
                    </td>
                    <td className="k-sub">{d.method}</td>
                    <td className="k-sub">{day(t.createdAt.slice(0, 10))}</td>
                    <td className={`r k-price ${credit ? "gain" : ""}`}>
                      {credit ? "+" : "-"}
                      {naira(t.amount)}
                    </td>
                  </tr>
                );
              })}
              {recent.length === 0 && (
                <tr>
                  <td colSpan={4}>
                    <div className="k-empty center">
                      <span className="k-empty-icon">
                        <Icon name="wallet" size={22} />
                      </span>
                      <p className="k-empty-title">No activity yet</p>
                      <p>Top-ups, purchases and auto-invest debits will show here as they happen.</p>
                      <Link href="/wallet/add" className="k-btn dark">
                        Add practice naira
                      </Link>
                    </div>
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      </section>

      <section aria-label="Recent activity" className="k-card k-mk-list">
        <div className="k-mk-head">
          <h2>Recent activity</h2>
          <span className="k-label">
            {recent.length} {recent.length === 1 ? "entry" : "entries"}
          </span>
        </div>
        {recent.map((t) => {
          const d = describe(t);
          const credit = t.type === "CREDIT";
          return (
            <div key={t.id} className="k-mk-row">
              <span className="k-grow">
                <strong>{d.title}</strong>
                <small>
                  {d.method} · {day(t.createdAt.slice(0, 10))}
                </small>
              </span>
              <strong className={`k-amt ${credit ? "gain" : ""}`}>
                {credit ? "+" : "-"}
                {naira(t.amount)}
              </strong>
            </div>
          );
        })}
        {recent.length === 0 && (
          <div className="k-empty center">
            <span className="k-empty-icon">
              <Icon name="wallet" size={22} />
            </span>
            <p className="k-empty-title">No activity yet</p>
            <p>Top-ups, purchases and auto-invest debits will show here as they happen.</p>
            <Link href="/wallet/add" className="k-btn dark">
              Add practice naira
            </Link>
          </div>
        )}
      </section>
    </div>
  );
}
