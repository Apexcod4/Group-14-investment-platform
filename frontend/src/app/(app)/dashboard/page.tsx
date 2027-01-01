"use client";

import Link from "next/link";
import { useMemo, useState } from "react";
import { Icon } from "@/components/app/Icon";
import { Loading } from "@/components/app/Loading";
import { NoHistory } from "@/components/app/NoHistory";
import { useSession } from "@/components/Session";
import {
  createWallet,
  fundWallet,
  getWallet,
  listAssetChanges,
  listAssets,
  listPlans,
  listPortfolios,
  listTransactions,
  type Asset,
  type AssetChange,
  type Plan,
  type Portfolio,
  type Wallet,
  type WalletTransaction,
} from "@/lib/api";
import { day, naira, wholeNaira } from "@/lib/format";
import { CLASS_LABEL, priceOf as price, signed } from "@/lib/markets";
import { monthlyAmount } from "@/lib/plans";
import { settled, usePageData } from "@/lib/usePageData";
import { Term } from "@/components/app/Term";
import { EyeButton, Masked, useAmountsVisible } from "@/components/app/Amounts";
import { WALLET_PANEL_ID, WalletPanel } from "@/components/app/WalletPeek";

interface Data {
  portfolios: Portfolio[];
  wallet: Wallet | null;
  plans: Plan[];
  assets: Asset[];
  changes: AssetChange[];
  transactions: WalletTransaction[];
}

async function load(shown: Data | null): Promise<Data> {
  const [portfolios, wallet, plans, assets, changes, transactions] = await Promise.allSettled([
    listPortfolios(),
    getWallet(),
    listPlans(),
    listAssets(),
    listAssetChanges(),
    listTransactions(),
  ]);
  return {
    portfolios: settled(portfolios, shown?.portfolios, []),
    wallet: settled(wallet, shown?.wallet, null),
    plans: settled(plans, shown?.plans, []),
    assets: settled(assets, shown?.assets, []),
    changes: settled(changes, shown?.changes, []),
    transactions: settled(transactions, shown?.transactions, []),
  };
}

export default function DashboardPage() {
  const { account } = useSession();
  const { data, refresh } = usePageData("dashboard", load);
  const [adding, setAdding] = useState(false);
  const [amount, setAmount] = useState("10000");
  const [fundError, setFundError] = useState<string | null>(null);
  const [query, setQuery] = useState("");
  // One switch for every amount on this page. Percentages, names and market prices always show.
  const [visible, toggleVisible] = useAmountsVisible();
  const [walletOpen, setWalletOpen] = useState(false);

  const view = useMemo(() => {
    if (!data) return null;
    const invested = data.portfolios.reduce((s, p) => s + p.invested, 0);
    const value = data.portfolios.reduce((s, p) => s + p.value, 0);
    const gain = value - invested;
    const returnPercent = invested > 0 ? (gain / invested) * 100 : 0;
    const active = data.plans.filter((p) => p.status === "ACTIVE");
    const asOf = data.assets.map((a) => a.priceAsOf).filter((d): d is string => d !== null).sort().at(-1) ?? null;
    return { invested, value, gain, returnPercent, active, asOf };
  }, [data]);

  const markets = useMemo(() => {
    if (!data) return [];
    const changeOf = new Map(data.changes.map((c) => [c.symbol, c]));
    const q = query.trim().toLowerCase();
    const matches = data.assets.filter(
      (a) => q === "" || a.symbol.toLowerCase().includes(q) || a.name.toLowerCase().includes(q),
    );
    // With no search, show a few real movers from each kind of asset; with a search, show every match.
    const rows =
      q !== ""
        ? matches
        : (["NG_STOCK", "US_STOCK", "ETF", "FIXED_INCOME"] as const).flatMap((k) =>
            matches.filter((a) => a.assetClass === k).slice(0, 2),
          );
    return rows.map((a) => ({ asset: a, change: changeOf.get(a.symbol) }));
  }, [data, query]);

  async function addMoney(e: React.FormEvent) {
    e.preventDefault();
    setFundError(null);
    const n = Number(amount);
    if (!Number.isFinite(n) || n <= 0) {
      setFundError("Enter an amount above zero.");
      return;
    }
    try {
      if (!data?.wallet) await createWallet();
      await fundWallet(n);
      setAdding(false);
      await refresh();
    } catch (err) {
      setFundError(err instanceof Error ? err.message : "Could not add money.");
    }
  }

  if (!data || !view || !account) return <Loading />;

  const split = splitRows(data.portfolios);
  const balance = data.wallet?.balance ?? 0;
  const hasPortfolio = data.portfolios.length > 0;
  const goalSet = account.targetAmount > 0;
  const goalPercent = goalSet ? Math.min(100, Math.round((view.value / account.targetAmount) * 100)) : 0;

  return (
    <div className="k-dash">
      <section aria-label="Key figures" className="k-kpis">
        <div className="k-card dark k-hero">
          <div className="k-row">
            <span className="k-label">
              <Term k="portfolio-value" />
            </span>
            <span className="k-hero-end">
              {view.asOf && <span className="k-label">Close, {day(view.asOf)}</span>}
              <EyeButton visible={visible} onToggle={toggleVisible} />
            </span>
          </div>
          <div className="k-row">
            <p className="k-hero-value">
              <Masked visible={visible}>{naira(view.value)}</Masked>
            </p>
          </div>
          <div className="k-row">
            {hasPortfolio ? (
              <span className={`k-chip ${view.gain >= 0 ? "lime" : "loss"}`}>
                <Icon name={view.gain >= 0 ? "up" : "down"} size={14} />
                {signed(view.returnPercent)}
                {visible && ` (${view.gain >= 0 ? "+" : "-"}${naira(Math.abs(view.gain))})`}
              </span>
            ) : (
              <span className="k-label">Nothing invested yet</span>
            )}
            <Link href="/invest" className="k-btn light k-desk">
              Invest now
            </Link>
          </div>
        </div>

        <nav aria-label="Quick actions" className="k-quick k-phone">
          <Link href="/wallet/add">
            <span><Icon name="plus" size={22} /></span>
            Add cash
          </Link>
          <Link href="/invest" className="on">
            <span><Icon name="bolt" size={22} /></span>
            Invest
          </Link>
          <Link href="/plans">
            <span><Icon name="repeat" size={22} /></span>
            Auto-plan
          </Link>
          <Link href="/learn">
            <span><Icon name="book" size={22} /></span>
            Learn
          </Link>
        </nav>

        {/* The wallet is its own card on every screen size: cash waiting to be invested is not part of the portfolio's value. */}
        <div className="k-card k-cash">
          <div className="k-row">
            <span className="k-label">
              <Term k="available-cash" />
            </span>
          </div>
          <p className="k-big">
            <Masked visible={visible}>{naira(balance)}</Masked>
          </p>
          {adding ? (
            <form onSubmit={addMoney} className="k-addform">
              <label>
                <span className="k-label">Amount in naira</span>
                <input inputMode="decimal" value={amount} onChange={(e) => setAmount(e.target.value)} />
              </label>
              <div className="k-row left">
                <button type="submit" className="k-btn dark">
                  Add
                </button>
                <button type="button" className="k-quiet" onClick={() => setAdding(false)}>
                  Cancel
                </button>
              </div>
              {fundError && (
                <p role="alert" className="k-error">
                  {fundError}
                </p>
              )}
            </form>
          ) : (
            <div className="k-cash-links">
              <button type="button" className="k-link k-desk" onClick={() => setAdding(true)}>
                Add simulated money
              </button>
              <button type="button" className="k-link" aria-expanded={walletOpen} aria-controls={WALLET_PANEL_ID} onClick={() => setWalletOpen((v) => !v)}>
                {walletOpen ? "Hide activity" : "Show activity"}
              </button>
            </div>
          )}
        </div>

        <div className="k-card k-auto k-desk">
          <span className="k-label">
            <Term k="auto-invest">Auto-invest</Term> per month
          </span>
          {view.active.length ? (
            <>
              <p className="k-big">
                <Masked visible={visible}>{wholeNaira(view.active.reduce((s, p) => s + monthlyAmount(p), 0))}</Masked>
              </p>
              <span className="k-chip gain">{view.active.length} active</span>
            </>
          ) : (
            <>
              <p className="k-big">Off</p>
              <Link href="/plans" className="k-link">
                Start a plan
              </Link>
            </>
          )}
        </div>

        <Link href="/profile" className="k-card dark k-goalmini k-phone">
          <div className="k-row">
            <span className="k-label">{goalSet ? account.goal : "Your goal"}</span>
            {goalSet && <span className="k-goalpct">{goalPercent}%</span>}
          </div>
          <div>
            <p className="k-mid-value">{goalSet ? <Masked visible={visible}>{compactNaira(view.value)}</Masked> : "Not set"}</p>
            <div className="k-meter" aria-hidden="true">
              <div style={{ width: `${goalPercent}%` }} />
            </div>
          </div>
        </Link>

        <div className="k-card lime k-return">
          <span className="k-label strong">
            <Term k="return">Return so far</Term>
          </span>
          <p className="k-big">{hasPortfolio ? signed(view.returnPercent) : "None yet"}</p>
          <span className="k-label tight">
            {hasPortfolio ? (
              <>
                On <Masked visible={visible}>{wholeNaira(view.invested)}</Masked> invested
              </>
            ) : (
              "Buy a portfolio to start"
            )}
          </span>
        </div>

        {walletOpen && <WalletPanel visible={visible} balance={balance} plans={data.plans} transactions={data.transactions} />}
      </section>

      <section aria-label="Portfolios" className="k-mid">
        <div className="k-card k-chart">
          {split ? (
            <>
              <div className="k-chart-head">
                <div>
                  <h2>{split.title}</h2>
                  <p className="k-sub">{split.subtitle}</p>
                </div>
                <span className="k-chip quiet">{split.count}</span>
              </div>
              <ul className="k-split">
                {split.rows.map((r) => {
                  const share = split.total > 0 ? (r.value / split.total) * 100 : 0;
                  return (
                    <li key={r.key}>
                      <span className="k-split-name">
                        <strong>{r.name}</strong>
                        <small>
                          {r.sub} · {share.toFixed(0)}% of total
                        </small>
                      </span>
                      <span className="k-split-fig">
                        <strong>
                          <Masked visible={visible}>{wholeNaira(r.value)}</Masked>
                        </strong>
                        <span className={`k-chip ${tone(r.ret)}`}>{signed(tone(r.ret) === "quiet" ? 0 : r.ret)}</span>
                      </span>
                      <div className="k-split-track" aria-hidden="true">
                        <div className={r.key === split.bestKey ? "best" : ""} style={{ width: `${share}%` }} />
                      </div>
                    </li>
                  );
                })}
              </ul>
              <div className="k-chart-foot">
                <span className="k-sub">
                  {split.hidden > 0 ? `And ${split.hidden} more. ` : ""}
                  {split.bestKey !== null ? "The green bar has the best return." : "Bars show each one's share of the total."}
                </span>
                <Link href="/portfolio" className="k-link">
                  View portfolio
                </Link>
              </div>
            </>
          ) : (
            <div className="k-empty center">
              <span className="k-empty-icon">
                <Icon name="pie" size={22} />
              </span>
              <p className="k-empty-title">No portfolio yet</p>
              <p>Tell Kernel your budget and it suggests a starter mix, or pick assets yourself.</p>
              <Link href="/invest?tab=build" className="k-btn dark">
                Build my first portfolio
              </Link>
            </div>
          )}
        </div>
      </section>

      <section aria-label="Markets" className="k-card k-table">
        <div className="k-table-head">
          <h2>{view.asOf ? "Markets at the last close" : "Markets"}</h2>
          <div className="k-search k-desk">
            <Icon name="search" size={18} />
            <input
              type="search"
              placeholder="Search MTNN, VOO, bonds"
              aria-label="Search assets"
              value={query}
              onChange={(e) => setQuery(e.target.value)}
            />
          </div>
          {view.asOf && <span className="k-label k-desk">Close, {day(view.asOf)}</span>}
          <Link href="/markets" className="k-link k-phone">
            See all
          </Link>
        </div>
        <ul className="k-marketlist k-phone">
          {markets.slice(0, 4).map(({ asset: a, change }) => (
            <li key={a.id}>
              <Link href={`/markets/${a.symbol}`}>
                <span className="k-tile">{a.symbol.slice(0, 2)}</span>
                <span className="k-grow">
                  <strong>{a.symbol}</strong>
                  <small>
                    {a.name} · {CLASS_LABEL[a.assetClass]}
                  </small>
                </span>
                <span className="k-right">
                  <span className="k-price">{price(a)}</span>
                  {change ? (
                    <span className={`k-chip ${change.changePercent >= 0 ? "gain" : "loss"}`}>{signed(change.changePercent)}</span>
                  ) : a.assetClass === "FIXED_INCOME" ? (
                    <span className="k-chip quiet">{(a.dividendYield * 100).toFixed(1)}% yr</span>
                  ) : null}
                </span>
              </Link>
            </li>
          ))}
        </ul>
        <div className="k-scroll k-desk">
          <table>
            <thead>
              <tr>
                <th scope="col">Asset</th>
                <th scope="col">Market</th>
                <th scope="col" className="r">Price</th>
                <th scope="col" className="r">Since last close</th>
                <th scope="col" className="r">
                  <span className="k-sr">Action</span>
                </th>
              </tr>
            </thead>
            <tbody>
              {markets.map(({ asset: a, change }) => (
                <tr key={a.id}>
                  <td>
                    <strong>{a.symbol}</strong> <span className="k-sub inline">{a.name}</span>
                  </td>
                  <td className="k-sub">{CLASS_LABEL[a.assetClass]}</td>
                  <td className="r k-price">
                    {price(a)}
                    {a.priceAsOf === null && <small>sample value</small>}
                  </td>
                  <td className="r">
                    {change ? (
                      <span className={`k-chip ${change.changePercent >= 0 ? "gain" : "loss"}`}>{signed(change.changePercent)}</span>
                    ) : a.assetClass === "FIXED_INCOME" ? (
                      <span className="k-chip quiet">{(a.dividendYield * 100).toFixed(1)}% a year</span>
                    ) : (
                      <NoHistory />
                    )}
                  </td>
                  <td className="r">
                    <Link href={`/invest?symbol=${a.symbol}`} className="k-btn dark small">
                      Buy
                    </Link>
                  </td>
                </tr>
              ))}
              {markets.length === 0 && (
                <tr>
                  <td colSpan={5} className="k-sub">
                    {data.assets.length === 0 ? "The server isn't answering. Start the back end and refresh." : "No asset matches that search."}
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      </section>
    </div>
  );
}

const tone = (pct: number) => (Math.abs(pct) < 0.005 ? "quiet" : pct > 0 ? "gain" : "loss");

interface SplitRow {
  key: string;
  name: string;
  sub: string;
  value: number;
  ret: number;
}

/**
 * Rows for the "where your money is" card. With several portfolios, one row each; with just one, its holdings,
 * since a single bar would say nothing. Shows the five largest and marks the best return when there is a clear winner.
 */
function splitRows(portfolios: Portfolio[]) {
  if (portfolios.length === 0) return null;
  const single = portfolios.length === 1 ? portfolios[0]! : null;
  const all: SplitRow[] = single
    ? single.holdings.map((h) => {
        const cost = h.averageCostNaira * h.units;
        return { key: h.symbol, name: h.symbol, sub: h.name, value: h.valueNaira, ret: cost > 0 ? ((h.valueNaira - cost) / cost) * 100 : 0 };
      })
    : portfolios.map((p) => ({
        key: String(p.id),
        name: p.name,
        sub: `${p.holdings.length} ${p.holdings.length === 1 ? "holding" : "holdings"}`,
        value: p.value,
        ret: ret(p),
      }));
  all.sort((a, b) => b.value - a.value);
  const rows = all.slice(0, 5);
  const leader = all.reduce((a, b) => (b.ret > a.ret ? b : a));
  const clearWinner = all.length > 1 && leader.ret >= 0.005 && all.filter((r) => r.ret === leader.ret).length === 1;
  return {
    title: single ? single.name : "Your portfolios",
    subtitle: single ? "Where this portfolio's money sits." : "How your invested money is split.",
    count: single ? `${all.length} ${all.length === 1 ? "holding" : "holdings"}` : `${all.length} portfolios`,
    rows,
    hidden: all.length - rows.length,
    total: all.reduce((s, r) => s + r.value, 0),
    bestKey: clearWinner && rows.some((r) => r.key === leader.key) ? leader.key : null,
  };
}

const compactNaira = (n: number) => (n >= 1000 ? `₦${(n / 1000).toFixed(1).replace(/\.0$/, "")}k` : wholeNaira(n));

function ret(p: Portfolio) {
  return p.invested > 0 ? ((p.value - p.invested) / p.invested) * 100 : 0;
}
