"use client";

import Link from "next/link";
import { useState } from "react";
import { useSession } from "./Session";
import { GUEST_MAX, GUEST_MIN, previewRecommendation, type GuestPreview as Preview } from "@/lib/api";
import { wholeNaira } from "@/lib/format";

const QUICK = [20000, 50000, 100000];
const COLOURS = ["#111312", "#94c291", "#f5c52b"];
const RISK_WORD: Record<string, string> = { LOW: "Low risk", MEDIUM: "Medium risk", HIGH: "Higher risk" };

const digits = (s: string) => s.replace(/[^\d]/g, "").replace(/^0+/, "").slice(0, 9);
const grouped = (s: string) => (s ? Number(s).toLocaleString("en-NG") : "");

/**
 * The first thing a new visitor can do: type a budget and get a suggestion straight from the
 * recommendation engine, no account needed. The server limits the answer (one mix, its top holdings);
 * the rest of the plan is behind a free account.
 */
export function GuestPreview() {
  const { account } = useSession();
  const [raw, setRaw] = useState("");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [result, setResult] = useState<Preview | null>(null);

  const amount = Number(raw || 0);
  const tooSmall = raw !== "" && amount < GUEST_MIN;
  const tooBig = amount > GUEST_MAX;

  async function run(value: number) {
    if (value < GUEST_MIN || value > GUEST_MAX) return;
    setBusy(true);
    setError(null);
    try {
      setResult(await previewRecommendation(value));
    } catch (e) {
      setResult(null);
      setError(e instanceof Error && !e.message.startsWith("Request failed") ? e.message : "Kernel couldn't build a mix right now. Try again in a moment.");
    } finally {
      setBusy(false);
    }
  }

  const shown = result?.items.reduce((s, i) => s + i.sharePercent, 0) ?? 0;
  const kept = result ? Math.round((result.cashKept / result.amount) * 100) : 0;
  const hidden = Math.max(0, 100 - shown - kept);
  const fullPlan = account ? { href: "/invest?tab=build", label: "See the full plan" } : { href: "/sign-in?mode=register", label: "Create a free account to see it all" };

  return (
    <>
      <div className="k-land-card k-land-try" id="try">
        <div className="k-land-row">
          <h2>What would Kernel suggest?</h2>
          <span className="k-land-tag">No sign-in needed</span>
        </div>
        <p className="k-land-lead">Enter a practice budget and Kernel&apos;s engine suggests how to split it.</p>

        <form
          className="k-try-form"
          onSubmit={(e) => {
            e.preventDefault();
            run(amount);
          }}
        >
          <label htmlFor="try-amount" className="k-land-muted">
            Your budget
          </label>
          <div className="k-try-field">
            <span aria-hidden="true">₦</span>
            <input
              id="try-amount"
              inputMode="numeric"
              autoComplete="off"
              placeholder="50,000"
              value={grouped(raw)}
              onChange={(e) => setRaw(digits(e.target.value))}
              aria-invalid={tooSmall || tooBig}
              aria-describedby="try-range"
            />
            <button type="submit" className="k-land-btn dark" disabled={busy || !raw || tooSmall || tooBig}>
              {busy ? "Building…" : "Suggest a mix"}
            </button>
          </div>
          <div className="k-try-quick" role="group" aria-label="Quick amounts">
            {QUICK.map((q) => (
              <button
                key={q}
                type="button"
                className={amount === q ? "on" : ""}
                onClick={() => {
                  setRaw(String(q));
                  run(q);
                }}
              >
                {wholeNaira(q)}
              </button>
            ))}
          </div>
          <p id="try-range" className={`k-land-muted${tooSmall || tooBig ? " k-try-warn" : ""}`}>
            {tooSmall ? `Try at least ${wholeNaira(GUEST_MIN)}.` : tooBig ? `The preview goes up to ${wholeNaira(GUEST_MAX)}.` : `Any amount from ${wholeNaira(GUEST_MIN)} to ${wholeNaira(GUEST_MAX)}. Practice money only.`}
          </p>
        </form>

        <div aria-live="polite" className="k-try-out">
          {error && <p className="k-try-warn">{error}</p>}

          {!result && !error && (
            <div className="k-try-empty">
              <div className="k-land-bar" aria-hidden="true">
                <div style={{ width: "34%" }} />
                <div style={{ width: "26%" }} />
                <div style={{ width: "20%" }} />
                <div style={{ width: "20%" }} />
              </div>
              <p className="k-land-muted">{busy ? "Building your mix…" : "Your suggested split shows here: the top picks, each one's share, and how much stays as cash."}</p>
            </div>
          )}

          {result && (
            <div className="k-try-empty">
              <p className="k-land-muted">
                Your {result.option} mix for {wholeNaira(result.amount)} is ready below. Change the budget to compare.
              </p>
            </div>
          )}
        </div>
      </div>

      {/* The answer gets its own full-width row, so this card keeps its size beside the welcome card. */}
      {result && (
        <section className="k-land-card k-try-result" aria-label="Suggested mix">
          <div className="k-try-side">
            <div className="k-land-sample">
              <div className="k-land-row">
                <span className="k-land-sym">{result.option} mix</span>
                <span className="k-land-chip">{RISK_WORD[result.riskLevel] ?? result.riskLevel}</span>
              </div>
              <div className="k-land-bar" aria-hidden="true">
                {result.items.map((i, n) => (
                  <div key={i.symbol} style={{ width: `${i.sharePercent}%`, background: COLOURS[n % COLOURS.length] }} />
                ))}
                {hidden > 0 && <div className="k-try-locked" style={{ width: `${hidden}%` }} />}
                {kept > 0 && <div className="k-try-cash" style={{ width: `${kept}%` }} />}
              </div>
              <span className="k-land-muted">Split of {wholeNaira(result.amount)}</span>
            </div>

            {(result.moreHoldings > 0 || result.moreOptions > 0) && (
              <div className="k-try-more">
                <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
                  <rect x="5" y="11" width="14" height="9" rx="2" />
                  <path d="M8 11V8a4 4 0 0 1 8 0v3" />
                </svg>
                <p>
                  {[
                    result.moreHoldings > 0 && `${result.moreHoldings} more holding${result.moreHoldings === 1 ? "" : "s"} (${hidden}%)`,
                    result.moreOptions > 0 && `${result.moreOptions} other mix${result.moreOptions === 1 ? "" : "es"}`,
                  ]
                    .filter(Boolean)
                    .join(" and ")}
                  , plus unit counts and Kernel&apos;s explanation of the mix.
                </p>
              </div>
            )}

            <Link href={fullPlan.href} className="k-land-btn sage big k-try-cta">
              {fullPlan.label}
            </Link>
            <p className="k-land-muted">{result.notice} Practice money only.</p>
          </div>
          <ul className="k-try-list">
            {result.items.map((i, n) => (
              <li key={i.symbol}>
                <span className="k-try-dot" style={{ background: COLOURS[n % COLOURS.length] }} aria-hidden="true" />
                <div>
                  <p className="k-land-sym">{i.symbol}</p>
                  <p className="k-land-muted">
                    {i.name} · {i.sharePercent}%
                  </p>
                </div>
                <span className="k-try-amt">{wholeNaira(i.amount)}</span>
              </li>
            ))}
            {kept > 0 && (
              <li>
                <span className="k-try-dot k-try-cash" aria-hidden="true" />
                <div>
                  <p className="k-land-sym">Cash</p>
                  <p className="k-land-muted">Kept back as a safety buffer · {kept}%</p>
                </div>
                <span className="k-try-amt">{wholeNaira(result.cashKept)}</span>
              </li>
            )}
          </ul>
        </section>
      )}
    </>
  );
}
