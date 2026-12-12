"use client";

import Link from "next/link";
import { useCallback, useEffect, useMemo, useState } from "react";
import { buyPortfolio, getFx, getWallet, listAssets, type Asset, type Portfolio, type Wallet } from "@/lib/api";
import { naira, wholeNaira } from "@/lib/format";
import { CLASS_LABEL } from "@/lib/markets";
import { AssetPicker } from "./AssetPicker";
import { ConfirmDialog } from "./ConfirmDialog";
import { Term } from "./Term";

const CHIPS = [2500, 5000, 10000, 25000];
const MIN_ORDER = 1000;
/** Orders at or above this, or above half the wallet, ask "are you sure?" first. */
const BIG_ORDER = 50000;
const MARKET: Record<Asset["assetClass"], string> = { NG_STOCK: "NGX", US_STOCK: "US", ETF: "US ETF", FIXED_INCOME: "Bond" };
const units = (n: number) => (n >= 1 ? n.toFixed(2) : n.toFixed(4));

/** A numbered step label: the number is for the eye, "Step n:" is read out instead. */
function Step({ n, children }: { n: number; children: React.ReactNode }) {
  return (
    <span className="k-step">
      <b aria-hidden="true">{n}</b>
      <span className="k-sr">Step {n}: </span>
      {children}
    </span>
  );
}

/** One asset, one amount: buys it as a single-asset portfolio, so it shows up on the Portfolio screen. */
export function QuickOrder({ initialSymbol }: { initialSymbol: string | null }) {
  const [assets, setAssets] = useState<Asset[] | null>(null);
  const [usdNgn, setUsdNgn] = useState(1500);
  const [wallet, setWallet] = useState<Wallet | null | undefined>(undefined);
  const [symbol, setSymbol] = useState(initialSymbol ?? "");
  const [amount, setAmount] = useState("10000");
  const [busy, setBusy] = useState(false);
  const [confirming, setConfirming] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [done, setDone] = useState<{ symbol: string; name: string; units: number; spent: number; left: number } | null>(null);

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
  const big = amt >= BIG_ORDER || amt > balance / 2;

  function onBuy(e: React.FormEvent) {
    e.preventDefault();
    if (!asset || !canBuy) return;
    if (big) setConfirming(true);
    else void place();
  }

  async function place() {
    if (!asset || !canBuy) return;
    setConfirming(false);
    setError(null);
    setDone(null);
    setBusy(true);
    try {
      const p: Portfolio = await buyPortfolio(`${asset.symbol} order`, [{ symbol: asset.symbol, amount: amt }]);
      const fresh = await getWallet().catch(() => null);
      if (fresh) setWallet(fresh);
      setDone({ symbol: asset.symbol, name: asset.name, units: p.holdings[0]?.units ?? estimate, spent: amt, left: fresh?.balance ?? balance - amt });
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

  // The order in one plain sentence, so nobody has to add up the numbers themselves.
  const summary = !asset ? (
    <>Pick an asset to see your order.</>
  ) : tooSmall ? (
    <>Enter at least {wholeNaira(MIN_ORDER)} to see what you&apos;d get.</>
  ) : (
    <>
      You&apos;re buying about <strong>{units(estimate)} units</strong> of {asset.name} for <strong>{wholeNaira(amt)}</strong>.{" "}
      {wallet === null ? (
        <>You&apos;ll need a wallet first.</>
      ) : short ? (
        <>That&apos;s {wholeNaira(amt - balance)} more than your wallet holds.</>
      ) : (
        <>
          You&apos;ll have <strong>{naira(balance - amt)}</strong> left in your wallet.
        </>
      )}
    </>
  );

  return (
    <div className="k-invest">
      <form onSubmit={onBuy} className="k-card k-order" aria-labelledby="order-title">
        <h2 id="order-title" className="k-desk">Build your simulated order</h2>

        <div className="k-field">
          <AssetPicker assets={assets} value={symbol} onChange={setSymbol} label={<Step n={1}>Pick an asset</Step>} />
          {asset && (
            <p className="k-assetfacts">
              <Term k={asset.assetClass}>{CLASS_LABEL[asset.assetClass]}</Term>
              <span aria-hidden="true">·</span>
              <Term k="risk">
                Risk {asset.riskRating} of 5
              </Term>
              <span aria-hidden="true">·</span>
              <Term k="yield">{(asset.dividendYield * 100).toFixed(1)}% yield</Term>
              {asset.priceAsOf === null && (
                <>
                  <span aria-hidden="true">·</span>
                  <Term k="sample-value">Sample price</Term>
                </>
              )}
            </p>
          )}
        </div>

        <div className="k-field">
          <label htmlFor="order-amount" className="k-label">
            <Step n={2}>Choose an amount in naira</Step>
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
          <div role="status" className="k-success k-next-note">
            <strong>
              Bought {units(done.units)} units of {done.symbol} for {naira(done.spent)}.
            </strong>
            <p>
              What happens next: your {done.name} units are now in your Portfolio, where you can watch their value move with each daily close.
              Your wallet has {naira(done.left)} left for your next order.
            </p>
            <span className="k-row left">
              <Link href="/portfolio" className="k-link">
                See your portfolio
              </Link>
              <Link href="/wallet" className="k-link">
                View wallet
              </Link>
            </span>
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
              <Link href="/wallet/add" className="k-link">
                Add money
              </Link>
            </p>
          )
        )}

        <div className="k-walletrow">
          <span className="k-label">Wallet balance</span>
          <strong>{wallet ? naira(wallet.balance) : "No wallet yet"}</strong>
        </div>

        <div className="k-field">
          <span className="k-label">
            <Step n={3}>Review and buy</Step>
          </span>
          <p className="k-sub">
            Check the order summary, then buy. Orders of {wholeNaira(BIG_ORDER)} or more, or over half your wallet, ask you to confirm first.
          </p>
        </div>

        <button type="submit" className="k-btn dark wide" disabled={!canBuy}>
          {busy ? "Placing order" : `Buy ${naira(amt > 0 ? amt : 0).replace(".00", "")} of ${asset?.symbol ?? ""}`}
        </button>
      </form>

      <aside className="k-card dark k-preview" aria-label="Order summary">
        <div className="k-row">
          <span className="k-label k-desk">Order summary</span>
          {asset && <span className="k-label k-phone">You are buying · {asset.symbol}</span>}
          {asset && (
            <span className="k-chip lime k-desk">
              {asset.symbol} · {MARKET[asset.assetClass]}
            </span>
          )}
        </div>
        <div className="k-row">
          <p className="k-hero-value">{naira(amt > 0 ? amt : 0)}</p>
        </div>
        <p className="k-plain" aria-live="polite">
          {summary}
        </p>
        <dl className="k-lines">
          <div>
            <dt className="k-label">
              Estimated <Term k="units">units</Term>
            </dt>
            <dd className="k-accent">{estimate > 0 ? units(estimate) : "0"}</dd>
          </div>
          <div className="k-desk">
            <dt className="k-label">
              Simulated <Term k="fee">fee</Term>
            </dt>
            <dd>{naira(0)}</dd>
          </div>
          <div className="k-desk">
            <dt className="k-label">
              <Term k="available-cash">Wallet available</Term>
            </dt>
            <dd>{wallet ? naira(wallet.balance) : "No wallet yet"}</dd>
          </div>
        </dl>
        {asset && asset.priceAsOf === null && (
          <p className="k-label">
            This price is a <Term k="sample-value">sample value</Term>, not a market close.
          </p>
        )}
        {asset && asset.currency === "USD" && (
          <p className="k-label">
            Converted at the <Term k="fx">exchange rate</Term> of ₦{usdNgn.toLocaleString("en-NG")} to the dollar.
          </p>
        )}
      </aside>

      <ConfirmDialog
        open={confirming}
        title={asset ? `Buy ${wholeNaira(amt)} of ${asset.symbol}?` : "Place this order?"}
        confirmLabel={busy ? "Placing order" : "Yes, buy it"}
        onConfirm={() => void place()}
        onCancel={() => setConfirming(false)}
      >
        {asset && (
          <>
            <p>
              That&apos;s <strong>{balance > 0 ? Math.round((amt / balance) * 100) : 100}% of your wallet</strong>. You&apos;ll get about {units(estimate)} units of{" "}
              {asset.name} and have {naira(balance - amt)} left.
            </p>
            <p className="k-sub">It&apos;s practice naira, so nothing real is spent, but it&apos;s worth a second look before a big order.</p>
          </>
        )}
      </ConfirmDialog>
    </div>
  );
}
