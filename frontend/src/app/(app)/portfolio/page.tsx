"use client";

import Link from "next/link";
import { useEffect, useMemo, useState } from "react";
import { labelCase } from "@/components/app/AppShell";
import { Loading } from "@/components/app/Loading";
import { useSession } from "@/components/Session";
import { getPerformance, listAssets, listPortfolios, type Asset, type Performance, type Portfolio } from "@/lib/api";
import { day, naira, wholeNaira } from "@/lib/format";
import { Term } from "@/components/app/Term";
import { settled, usePageData } from "@/lib/usePageData";

type AssetClass = Asset["assetClass"];

const CLASSES: { key: AssetClass; label: string; colour: string }[] = [
  { key: "NG_STOCK", label: "NGX stocks", colour: "#111312" },
  { key: "US_STOCK", label: "US stocks", colour: "#5c635e" },
  { key: "ETF", label: "US ETFs", colour: "#94c291" },
  { key: "FIXED_INCOME", label: "Bonds", colour: "#f5c52b" },
];

const signed = (n: number) => `${n > 0 ? "+" : n < 0 ? "-" : ""}${Math.abs(n).toFixed(1)}%`;
const units = (n: number) => (n >= 100 ? n.toFixed(2) : n.toFixed(n >= 1 ? 2 : 4));

interface Row {
  symbol: string;
  name: string;
  assetClass: AssetClass | null;
  units: number;
  value: number;
  cost: number;
  yield: number | null;
}

const CONCENTRATION: Record<Performance["concentration"], string> = {
  HIGH: "High concentration",
  MODERATE: "Moderate concentration",
  GOOD: "Well spread",
};

interface Data {
  portfolios: Portfolio[];
  assets: Asset[];
}

async function load(shown: Data | null): Promise<Data> {
  const [portfolios, assets] = await Promise.allSettled([listPortfolios(), listAssets()]);
  return { portfolios: settled(portfolios, shown?.portfolios, []), assets: settled(assets, shown?.assets, []) };
}

export default function PortfolioPage() {
  const { account } = useSession();
  const { data } = usePageData("portfolio", load);
  const [selected, setSelected] = useState<number | "all">("all");
  const [perf, setPerf] = useState<Performance | null>(null);

  useEffect(() => {
    setPerf(null);
    if (selected === "all") return;
    getPerformance(selected).then(setPerf, () => setPerf(null));
  }, [selected]);

  const view = useMemo(() => {
    if (!data) return null;
    const { portfolios, assets } = data;
    const chosen = selected === "all" ? portfolios : portfolios.filter((p) => p.id === selected);
    const bySymbol = new Map<string, Asset>(assets.map((a) => [a.symbol, a]));
    const rows = new Map<string, Row>();
    for (const p of chosen) {
      for (const h of p.holdings) {
        const asset = bySymbol.get(h.symbol);
        const row = rows.get(h.symbol) ?? {
          symbol: h.symbol,
          name: h.name,
          assetClass: asset?.assetClass ?? null,
          units: 0,
          value: 0,
          cost: 0,
          yield: asset && asset.assetClass === "FIXED_INCOME" ? asset.dividendYield : null,
        };
        row.units += h.units;
        row.value += h.valueNaira;
        row.cost += h.units * h.averageCostNaira;
        rows.set(h.symbol, row);
      }
    }
    const holdings = [...rows.values()].sort((a, b) => b.value - a.value);
    const invested = chosen.reduce((s, p) => s + p.invested, 0);
    const value = chosen.reduce((s, p) => s + p.value, 0);
    const gain = value - invested;
    const asOf = assets.map((a) => a.priceAsOf).filter((d): d is string => d !== null).sort().at(-1) ?? null;
    const total = holdings.reduce((s, r) => s + r.value, 0);
    const allocation = CLASSES.map((c) => {
      const v = holdings.filter((r) => r.assetClass === c.key).reduce((s, r) => s + r.value, 0);
      return { ...c, value: v, share: total > 0 ? (v / total) * 100 : 0 };
    }).filter((c) => c.value > 0);
    return { holdings, invested, value, gain, returnPercent: invested > 0 ? (gain / invested) * 100 : 0, asOf, allocation };
  }, [data, selected]);

  if (!data || !view || !account) return <Loading />;
  const { portfolios } = data;

  if (portfolios.length === 0) {
    return (
      <div className="k-dash">
        <div className="k-card k-empty">
          <h2>You have no portfolio yet</h2>
          <p>Tell Kernel how much you want to invest and it will build one for you.</p>
          <Link href="/invest" className="k-btn dark">
            Build your first portfolio
          </Link>
        </div>
      </div>
    );
  }

  return (
    <div className="k-dash">
      {portfolios.length > 1 && (
        <div className="k-seg" role="group" aria-label="Which portfolio to show">
          <button type="button" aria-pressed={selected === "all"} className={selected === "all" ? "on" : ""} onClick={() => setSelected("all")}>
            All portfolios
          </button>
          {portfolios.map((p) => (
            <button key={p.id} type="button" aria-pressed={selected === p.id} className={selected === p.id ? "on" : ""} onClick={() => setSelected(p.id)}>
              {p.name}
            </button>
          ))}
        </div>
      )}

      <section aria-label="Portfolio summary" className="k-summary">
        <div className="k-card dark k-hero">
          <div className="k-row">
            <div>
              <span className="k-label">
                <Term k="portfolio-value" />
              </span>
              <p className="k-hero-value">{naira(view.value)}</p>
            </div>
          </div>
          <div className="k-row">
            <span className={`k-chip ${view.gain >= 0 ? "lime" : "loss"}`}>
              {view.gain >= 0 ? "+" : "-"}
              {naira(Math.abs(view.gain))} ({signed(view.returnPercent)})
            </span>
            <span className="k-label">
              <Term k="invested" /> {wholeNaira(view.invested)}
            </span>
          </div>
        </div>

        <div className="k-card k-alloc">
          <div className="k-row">
            <h2>
              <Term k="allocation" />
            </h2>
            {account.riskProfile && <span className="k-chip sage">{labelCase(account.riskProfile)} profile</span>}
          </div>
          <div className="k-alloc-bar" role="img" aria-label={view.allocation.map((a) => `${a.label} ${a.share.toFixed(0)}%`).join(", ")}>
            {view.allocation.map((a) => (
              <div key={a.key} style={{ width: `${a.share}%`, background: a.colour }} />
            ))}
          </div>
          <div className="k-alloc-short" aria-hidden="true">
            {view.allocation.map((a) => (
              <span key={a.key}>
                {a.label} {a.share.toFixed(0)}%
              </span>
            ))}
          </div>
          <div className="k-alloc-legend k-desk" style={{ gridTemplateColumns: `repeat(${Math.max(1, view.allocation.length)}, minmax(0, 1fr))` }}>
            {view.allocation.map((a) => (
              <div key={a.key}>
                <span className="k-label">
                  <i style={{ background: a.colour }} aria-hidden="true" />
                  {a.label}
                </span>
                <p className="k-title">
                  {a.share.toFixed(0)}% · {wholeNaira(a.value)}
                </p>
              </div>
            ))}
          </div>
          {perf && perf.largestHolding && (
            <p className="k-sub">
              {CONCENTRATION[perf.concentration]}: {perf.largestHolding} is {perf.concentrationPercent.toFixed(0)}% of this portfolio.
            </p>
          )}
        </div>
      </section>

      <section aria-label="Holdings" className="k-card k-table k-desk">
        <div className="k-table-head">
          <h2>Your holdings</h2>
          <span className="k-label">
            {view.holdings.length} {view.holdings.length === 1 ? "asset" : "assets"}
            {view.asOf ? `, close ${day(view.asOf)}` : ""}
          </span>
        </div>
        <div className="k-scroll">
          <table>
            <thead>
              <tr>
                <th scope="col">Asset</th>
                <th scope="col" className="r">Units</th>
                <th scope="col" className="r">Value</th>
                <th scope="col" className="r">Return</th>
                <th scope="col" className="r">
                  <span className="k-sr">Action</span>
                </th>
              </tr>
            </thead>
            <tbody>
              {view.holdings.map((r) => {
                const ret = r.cost > 0 ? ((r.value - r.cost) / r.cost) * 100 : 0;
                return (
                  <tr key={r.symbol}>
                    <td>
                      <strong>{r.symbol}</strong> <span className="k-sub inline">{r.name}</span>
                    </td>
                    <td className="r k-sub">{units(r.units)}</td>
                    <td className="r k-price">{naira(r.value)}</td>
                    <td className="r">
                      {r.yield !== null && ret === 0 ? (
                        <span className="k-chip quiet">{(r.yield * 100).toFixed(1)}% a year</span>
                      ) : (
                        <span className={`k-chip ${ret >= 0 ? "gain" : "loss"}`}>{signed(ret)}</span>
                      )}
                    </td>
                    <td className="r">
                      <Link href={`/invest?symbol=${r.symbol}`} className="k-btn dark small">
                        Buy more
                      </Link>
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      </section>

      <section aria-label="Your holdings" className="k-card k-mk-list">
        {view.holdings.map((r) => {
          const ret = r.cost > 0 ? ((r.value - r.cost) / r.cost) * 100 : 0;
          const label = CLASSES.find((c) => c.key === r.assetClass)?.label;
          return (
            <Link key={r.symbol} href={`/markets/${r.symbol}`} className="k-mk-row">
              <span className="k-grow">
                <strong>{r.symbol}</strong>
                <small>
                  {units(r.units)} units{label ? ` · ${label}` : ""}
                </small>
              </span>
              <span className="k-right">
                <strong className="k-price">{naira(r.value)}</strong>
                {r.yield !== null && ret === 0 ? (
                  <span className="k-chip quiet">{(r.yield * 100).toFixed(1)}% a year</span>
                ) : (
                  <span className={`k-chip ${ret >= 0 ? "gain" : "loss"}`}>{signed(ret)}</span>
                )}
              </span>
            </Link>
          );
        })}
      </section>
    </div>
  );
}
