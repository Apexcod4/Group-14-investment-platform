"use client";

import Link from "next/link";
import { useCallback, useEffect, useMemo, useState } from "react";
import { Mascot } from "@/components/app/Mascot";
import { buyPortfolio, getFx, getWallet, listAssets, type Asset, type Portfolio, type Wallet } from "@/lib/api";
import { naira } from "@/lib/format";

const CHIPS = [2500, 5000, 10000, 25000];
const MIN_ORDER = 1000;
const MARKET: Record<Asset["assetClass"], string> = { NG_STOCK: "NGX", US_STOCK: "US", ETF: "US ETF", FIXED_INCOME: "Bond" };
const GROUPS: { key: Asset["assetClass"]; label: string }[] = [
  { key: "NG_STOCK", label: "Nigerian stocks" },
  { key: "US_STOCK", label: "US stocks" },
  { key: "ETF", label: "ETFs" },
  { key: "FIXED_INCOME", label: "Fixed income" },
];

const nativePrice = (a: Asset) => (a.currency === "NGN" ? naira(a.lastPrice) : `$${a.lastPrice.toFixed(2)}`);
const units = (n: number) => (n >= 1 ? n.toFixed(2) : n.toFixed(4));

/** One asset, one amount: buys it as a single-asset portfolio, so it shows up on the Portfolio screen. */
export function QuickOrder({ initialSymbol }: { initialSymbol: string | null }) {
  const [assets, setAssets] = useState<Asset[] | null>(null);
  const [usdNgn, setUsdNgn] = useState(1500);
  const [wallet, setWallet] = useState<Wallet | null | undefined>(undefined);
  const [symbol, setSymbol] = useState(initialSymbol ?? "");
  const [amount, setAmount] = useState("10000");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [done, setDone] = useState<{ symbol: string; units: number; spent: number } | null>(null);

  const loadWallet = useCallback(
    () => getWallet().then(setWallet, () => setWallet(null)),
    [],
  );

  useEffect(() => {
    void Promise.allSettled([listAssets(), getFx(), loadWallet()]).then(([a, f]) => {
      const list = a.status === "fulfilled" ? a.value : [];
      setAssets(list);
      if (f.status === "fulfilled") setUsdNgn(f.value.usdNgn);
      setSymbol((current) => (list.some((x) => x.symbol === current) ? current : (list[0]?.symbol ?? "")));
    });
  }, [loadWallet]);

  const asset = assets?.find((a) => a.symbol === symbol);
  const amt = Number(amount);
  const priceNaira = asset ? (asset.currency === "NGN" ? asset.lastPrice : asset.lastPrice * usdNgn) : 0;
  const estimate = useMemo(() => (priceNaira > 0 && amt > 0 ? amt / priceNaira : 0), [priceNaira, amt]);
  const balance = wallet?.balance ?? 0;
  const tooSmall = !(amt >= MIN_ORDER);
  const short = wallet != null && amt > balance;
  const canBuy = !!asset && wallet != null && !tooSmall && !short && !busy;

  async function onBuy(e: React.FormEvent) {
    e.preventDefault();
    if (!asset || !canBuy) return;
    setError(null);
    setDone(null);
    setBusy(true);
    try {
      const p: Portfolio = await buyPortfolio(`${asset.symbol} order`, [{ symbol: asset.symbol, amount: amt }]);
      setDone({ symbol: asset.symbol, units: p.holdings[0]?.units ?? estimate, spent: amt });
      await loadWallet();
    } catch (err) {
      setError(err instanceof Error ? err.message : "Could not place the order.");
    } finally {
      setBusy(false);
    }
  }

  if (assets === null || wallet === undefined) return <div className="k-invest" aria-busy="true" />;

  if (assets.length === 0) {
    return (
      <div className="k-card k-empty">
        <p>The server isn&apos;t answering. Start the back end and refresh.</p>
      </div>
    );
  }

  return (
    <div className="k-invest">
      <form onSubmit={onBuy} className="k-card k-order" aria-labelledby="order-title">
        <h2 id="order-title" className="k-desk">Build your simulated order</h2>

        <label>
          <span className="k-label">Asset</span>
          <select value={symbol} onChange={(e) => setSymbol(e.target.value)}>
            {GROUPS.map((g) => {
              const rows = assets.filter((a) => a.assetClass === g.key);
              return rows.length === 0 ? null : (
                <optgroup key={g.key} label={g.label}>
                  {rows.map((a) => (
                    <option key={a.id} value={a.symbol}>
                      {a.symbol} · {a.name} ({nativePrice(a)})
                    </option>
                  ))}
                </optgroup>
              );
            })}
          </select>
        </label>

        <div className="k-field">
          <label htmlFor="order-amount" className="k-label">
            Amount in naira
          </label>
          <input
            id="order-amount"
            className="k-amount"
            type="number"
            inputMode="decimal"
            min={MIN_ORDER}
            step="500"
            value={amount}
            onChange={(e) => setAmount(e.target.value)}
          />
          <div className="k-chips" role="group" aria-label="Quick amounts">
            {CHIPS.map((n) => (
              <button key={n} type="button" className={amt === n ? "on" : ""} aria-pressed={amt === n} onClick={() => setAmount(String(n))}>
                {naira(n).replace(".00", "")}
              </button>
            ))}
          </div>
          {tooSmall && <p className="k-sub">The smallest order is {naira(MIN_ORDER).replace(".00", "")}.</p>}
        </div>

        {done && (
          <div role="status" className="k-success">
            Bought {units(done.units)} units of {done.symbol} for {naira(done.spent)}.{" "}
            <Link href="/portfolio" className="k-link">
              See your portfolio
            </Link>
          </div>
        )}
        {error && (
          <p role="alert" className="k-error banner">
            {error}
          </p>
        )}
        {wallet === null ? (
          <p className="k-sub">
            You need a wallet before you can invest.{" "}
            <Link href="/wallet" className="k-link">
              Set up your wallet
            </Link>
          </p>
        ) : (
          short && (
            <p className="k-sub">
              Your wallet is {naira(amt - balance)} short.{" "}
              <Link href="/wallet" className="k-link">
                Add money
              </Link>
            </p>
          )
        )}

        <div className="k-walletrow">
          <span className="k-label">Wallet balance</span>
          <strong>{wallet ? naira(wallet.balance) : "No wallet yet"}</strong>
        </div>

        <button type="submit" className="k-btn dark wide" disabled={!canBuy}>
          {busy ? "Placing order" : `Buy ${naira(amt > 0 ? amt : 0).replace(".00", "")} of ${asset?.symbol ?? ""}`}
        </button>
      </form>

      <aside className="k-card dark k-preview" aria-label="Order preview">
        <div className="k-row">
          <span className="k-label k-desk">Order preview</span>
          {asset && <span className="k-label k-phone">You are buying · {asset.symbol}</span>}
          {asset && (
            <span className="k-chip lime k-desk">
              {asset.symbol} · {MARKET[asset.assetClass]}
            </span>
          )}
        </div>
        <div className="k-row">
          <p className="k-hero-value">{naira(amt > 0 ? amt : 0)}</p>
          <div className="k-mascot-box">
            <Mascot variant="pot" />
          </div>
        </div>
        <dl className="k-lines">
          <div>
            <dt className="k-label">Estimated units</dt>
            <dd className="k-accent">{estimate > 0 ? units(estimate) : "0"}</dd>
          </div>
          <div className="k-desk">
            <dt className="k-label">Simulated fee</dt>
            <dd>{naira(0)}</dd>
          </div>
          <div className="k-desk">
            <dt className="k-label">Wallet available</dt>
            <dd>{wallet ? naira(wallet.balance) : "No wallet yet"}</dd>
          </div>
        </dl>
        {asset && asset.priceAsOf === null && <p className="k-label">This price is a sample value, not a market close.</p>}
        {asset && asset.currency === "USD" && <p className="k-label">Converted at ₦{usdNgn.toLocaleString("en-NG")} to the dollar.</p>}
      </aside>
    </div>
  );
}
