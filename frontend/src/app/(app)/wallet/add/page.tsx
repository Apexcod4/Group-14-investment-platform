"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { createWallet, fundWallet, getWallet, type Wallet } from "@/lib/api";
import { naira } from "@/lib/format";
import { Loading } from "@/components/app/Loading";
import { Term } from "@/components/app/Term";

const MIN_FUNDING = 100;
const QUICK = [5000, 10000, 25000, 50000];
const METHODS = [
  { key: "bank", name: "Bank transfer", note: "Instant, ₦0 fee" },
  { key: "card", name: "Debit card", note: "Sample card" },
] as const;

export default function AddMoneyPage() {
  const [wallet, setWallet] = useState<Wallet | null | undefined>(undefined);
  const [amount, setAmount] = useState("25000");
  const [method, setMethod] = useState<(typeof METHODS)[number]["key"]>("bank");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [added, setAdded] = useState<{ amount: number; balance: number } | null>(null);

  useEffect(() => {
    getWallet()
      .then(setWallet)
      .catch(() => setWallet(null));
  }, []);

  const amt = Number(amount);
  const valid = Number.isFinite(amt) && amt >= MIN_FUNDING;
  const balance = wallet?.balance ?? 0;

  async function onAdd(e: React.FormEvent) {
    e.preventDefault();
    if (!valid || busy) return;
    setBusy(true);
    setError(null);
    try {
      if (!wallet) await createWallet();
      await fundWallet(amt);
      const fresh = await getWallet();
      setWallet(fresh);
      setAdded({ amount: amt, balance: fresh.balance });
    } catch (err) {
      setError(err instanceof Error ? err.message : "Could not add money. Try again.");
    } finally {
      setBusy(false);
    }
  }

  if (wallet === undefined) return <Loading />;

  return (
    <div className="k-invest">
      <form onSubmit={onAdd} className="k-card k-order" aria-labelledby="deposit-title">
        <h2 id="deposit-title" className="k-desk">Fund your simulated naira wallet</h2>

        <div className="k-field">
          <label htmlFor="deposit-amount" className="k-label">
            Amount in naira
          </label>
          <input id="deposit-amount" className="k-amount" type="number" inputMode="decimal" min={MIN_FUNDING} step={100} value={amount} onChange={(e) => setAmount(e.target.value)} />
          <div className="k-chips" role="group" aria-label="Quick amounts">
            {QUICK.map((n) => (
              <button key={n} type="button" className={amt === n ? "on" : ""} aria-pressed={amt === n} onClick={() => setAmount(String(n))}>
                {naira(n).replace(".00", "")}
              </button>
            ))}
          </div>
          {amount !== "" && !valid && <p className="k-sub">The smallest amount you can add is {naira(MIN_FUNDING).replace(".00", "")}.</p>}
        </div>

        <fieldset className="k-methods">
          <legend className="k-label">Funding method</legend>
          <div>
            {METHODS.map((m) => (
              <button key={m.key} type="button" role="radio" aria-checked={method === m.key} className={method === m.key ? "on" : ""} onClick={() => setMethod(m.key)}>
                <span>
                  <strong>{m.name}</strong>
                  <small>{m.note}</small>
                </span>
                <i aria-hidden="true">{method === m.key ? "✓" : ""}</i>
              </button>
            ))}
          </div>
          <p className="k-sub">
            Both options are simulated. No real money moves: it&apos;s <Term k="practice-naira">practice naira</Term>.
          </p>
        </fieldset>

        {added && (
          <div role="status" className="k-success k-next-note">
            <strong>
              Added {naira(added.amount)}. Your wallet cash is now {naira(added.balance)}.
            </strong>
            <p>What happens next: the money is in your wallet and ready to use. Buy an asset with it, or keep it there for your auto-invest plans.</p>
            <span className="k-row left">
              <Link href="/invest" className="k-link">
                Invest it
              </Link>
              <Link href="/wallet" className="k-link">
                Back to wallet
              </Link>
            </span>
          </div>
        )}
        {error && (
          <p role="alert" className="k-error banner">
            {error}
          </p>
        )}

        <button type="submit" className="k-btn dark wide" disabled={!valid || busy}>
          {busy ? "Adding" : valid ? `Add ${naira(amt).replace(".00", "")} (simulated)` : "Enter an amount"}
        </button>
      </form>

      <aside className="k-card dark k-preview" aria-label="Deposit preview">
        <div className="k-row">
          <span className="k-label">
            <span className="k-desk">Deposit preview</span>
            <span className="k-pct">Deposit amount</span>
          </span>
          <span className="k-chip lime k-desk">Instant</span>
        </div>
        <div className="k-row">
          <p className="k-hero-value">
            <span className="k-desk">+</span>
            {naira(valid ? amt : 0)}
          </p>
        </div>
        <div className="k-newbal">
          <span className="k-label">Wallet cash after</span>
          <strong>{naira(balance + (valid && !added ? amt : 0))}</strong>
        </div>
        <dl className="k-lines k-desk">
          <div>
            <dt className="k-label">Wallet cash now</dt>
            <dd>{naira(balance)}</dd>
          </div>
          <div>
            <dt className="k-label">
              Simulated <Term k="fee">fee</Term>
            </dt>
            <dd>{naira(0)}</dd>
          </div>
          <div>
            <dt className="k-label">Wallet cash after</dt>
            <dd className="k-accent">{naira(balance + (valid && !added ? amt : 0))}</dd>
          </div>
        </dl>
        {wallet === null && <p className="k-label">You have no wallet yet. It is created when you add money.</p>}
      </aside>
    </div>
  );
}
