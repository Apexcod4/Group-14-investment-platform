"use client";

import Link from "next/link";
import { useEffect, useMemo, useState } from "react";
import { Icon } from "@/components/app/Icon";
import { NoHistory } from "@/components/app/NoHistory";
import { getFx, listAssetChanges, listAssets, type Asset, type AssetChange } from "@/lib/api";
import { day, naira } from "@/lib/format";
import { CLASS_LABEL, priceOf, signed } from "@/lib/markets";
import { Term } from "@/components/app/Term";

type Tab = "ALL" | Asset["assetClass"];
type PhoneTab = "ALL" | "NG_STOCK" | "US" | "FIXED_INCOME";

/** The phone design has four pills; "US" covers US stocks and US-listed ETFs together. */
const PHONE_TABS: { key: PhoneTab; label: string }[] = [
  { key: "ALL", label: "All" },
  { key: "NG_STOCK", label: "NGX stocks" },
  { key: "US", label: "US markets" },
  { key: "FIXED_INCOME", label: "Bonds" },
];

const TABS: { key: Tab; label: string }[] = [
  { key: "ALL", label: "All" },
  { key: "NG_STOCK", label: "NGX stocks" },
  { key: "US_STOCK", label: "US stocks" },
  { key: "ETF", label: "ETFs" },
  { key: "FIXED_INCOME", label: "Bonds" },
];

interface Data {
  assets: Asset[];
  changes: AssetChange[];
  usdNgn: number | null;
}

export default function MarketsPage() {
  const [data, setData] = useState<Data | null>(null);
  const [tab, setTab] = useState<Tab>("ALL");
  const [phoneTab, setPhoneTab] = useState<PhoneTab>("ALL");
  const [query, setQuery] = useState("");

  useEffect(() => {
    let live = true;
    Promise.allSettled([listAssets(), listAssetChanges(), getFx()]).then(([assets, changes, fx]) => {
      if (!live) return;
      setData({
        assets: assets.status === "fulfilled" ? assets.value : [],
        changes: changes.status === "fulfilled" ? changes.value : [],
        usdNgn: fx.status === "fulfilled" ? fx.value.usdNgn : null,
      });
    });
    return () => {
      live = false;
    };
  }, []);

  const view = useMemo(() => {
    if (!data) return null;
    const changeOf = new Map(data.changes.map((c) => [c.symbol, c]));
    const q = query.trim().toLowerCase();
    const rows = data.assets
      .filter((a) => tab === "ALL" || a.assetClass === tab)
      .filter((a) => q === "" || a.symbol.toLowerCase().includes(q) || a.name.toLowerCase().includes(q))
      .map((a) => ({ asset: a, change: changeOf.get(a.symbol) }));

    // The mover card prefers Nigerian stocks, as in the design, and falls back to any asset with a price change.
    const moved = data.assets.flatMap((a) => {
      const c = changeOf.get(a.symbol);
      return c ? [{ asset: a, change: c }] : [];
    });
    const pool = moved.some((m) => m.asset.assetClass === "NG_STOCK") ? moved.filter((m) => m.asset.assetClass === "NG_STOCK") : moved;
    const mover = pool.length ? pool.reduce((a, b) => (b.change.changePercent > a.change.changePercent ? b : a)) : null;
    const up = moved.filter((m) => m.change.changePercent > 0).length;
    const down = moved.filter((m) => m.change.changePercent < 0).length;
    const dates = data.assets.map((a) => a.priceAsOf).filter((d): d is string => d !== null);
    const asOf = dates.length ? dates.reduce((a, b) => (a > b ? a : b)) : null;
    const phoneRows = data.assets
      .filter((a) => phoneTab === "ALL" || (phoneTab === "US" ? a.assetClass === "US_STOCK" || a.assetClass === "ETF" : a.assetClass === phoneTab))
      .filter((a) => q === "" || a.symbol.toLowerCase().includes(q) || a.name.toLowerCase().includes(q))
      .map((a) => ({ asset: a, change: changeOf.get(a.symbol) }));
    return { rows, phoneRows, mover, moverIsNgx: mover?.asset.assetClass === "NG_STOCK", up, down, tracked: moved.length, asOf };
  }, [data, tab, phoneTab, query]);

  if (!data || !view) return <div className="k-dash" aria-busy="true" />;

  return (
    <div className="k-dash">
      <section aria-label="Search and filter markets" className="k-mk-top">
        <div className="k-search">
          <Icon name="search" size={18} />
          <input
            type="search"
            placeholder="Search NGX, US stocks, or bonds"
            aria-label="Search assets"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
          />
        </div>
        <div className="k-pills" role="tablist" aria-label="Filter by market">
          {PHONE_TABS.map((t) => (
            <button key={t.key} type="button" role="tab" aria-selected={phoneTab === t.key} className={phoneTab === t.key ? "on" : ""} onClick={() => setPhoneTab(t.key)}>
              {t.label}
            </button>
          ))}
        </div>
      </section>

      <section aria-label="Market highlights" className="k-kpis">
        <div className="k-card dark k-mover">
          <div className="k-mover-text">
            <span className="k-chip lime">{view.mover ? (view.moverIsNgx ? "Top NGX mover" : "Top mover") : "Top mover"}</span>
            {view.mover ? (
              <>
                <p className="k-mid-value">
                  {view.mover.asset.symbol} <span className="k-mover-name">{view.mover.asset.name}</span>
                </p>
                <span className="k-label">
                  {priceOf(view.mover.asset)} / {signed(view.mover.change.changePercent)} since the last close
                </span>
              </>
            ) : (
              <>
                <p className="k-mid-value">No movers yet</p>
                <span className="k-label">Needs two days of price history</span>
              </>
            )}
          </div>
        </div>

        <div className="k-card k-breadth k-desk">
          <span className="k-label">
            <Term k="since-close">Since the last close</Term>
          </span>
          <p className="k-big">
            {view.up} up, {view.down} down
          </p>
          <span className="k-chip quiet">{view.tracked} of {data.assets.length} assets have price history</span>
        </div>

        <div className="k-card lime k-fx k-desk">
          <span className="k-label strong">USD to NGN</span>
          <p className="k-big">{data.usdNgn === null ? "Unavailable" : naira(data.usdNgn)}</p>
          <span className="k-label tight">Reference rate for dollar assets, not live</span>
        </div>
      </section>

      <section aria-label="All market assets" className="k-card k-table k-desk">
        <div className="k-table-head">
          <div className="k-seg" role="tablist" aria-label="Filter by market">
            {TABS.map((t) => (
              <button
                key={t.key}
                type="button"
                role="tab"
                aria-selected={tab === t.key}
                className={tab === t.key ? "on" : ""}
                onClick={() => setTab(t.key)}
              >
                {t.label}
              </button>
            ))}
          </div>
          <div className="k-search">
            <Icon name="search" size={18} />
            <input
              type="search"
              placeholder="Search MTNN, VOO, FGN"
              aria-label="Search assets"
              value={query}
              onChange={(e) => setQuery(e.target.value)}
            />
          </div>
          <span className="k-label" role="status">
            {view.rows.length} {view.rows.length === 1 ? "asset" : "assets"}
            {view.asOf ? `, close ${day(view.asOf)}` : ""}
          </span>
        </div>
        <div className="k-scroll">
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
              {view.rows.map(({ asset: a, change }) => (
                <tr key={a.id}>
                  <td>
                    <Link href={`/markets/${a.symbol}`} className="k-asset"><strong>{a.symbol}</strong></Link> <span className="k-sub inline">{a.name}</span>
                  </td>
                  <td className="k-sub">{CLASS_LABEL[a.assetClass]}</td>
                  <td className="r k-price">
                    {priceOf(a)}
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
              {view.rows.length === 0 && (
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

      <section aria-label="Market assets" className="k-card k-mk-list">
        {view.phoneRows.map(({ asset: a, change }) => (
          <Link key={a.id} href={`/markets/${a.symbol}`} className="k-mk-row">
            <span className="k-tile">{a.symbol.slice(0, 2)}</span>
            <span className="k-grow">
              <strong>{a.symbol}</strong>
              <small>
                {a.name} · {CLASS_LABEL[a.assetClass]}
              </small>
            </span>
            <span className="k-right">
              <strong className="k-price">{priceOf(a)}</strong>
              {change ? (
                <span className={`k-chip ${change.changePercent >= 0 ? "gain" : "loss"}`}>{signed(change.changePercent)}</span>
              ) : a.assetClass === "FIXED_INCOME" ? (
                <span className="k-chip quiet">{(a.dividendYield * 100).toFixed(1)}% a year</span>
              ) : (
                <small>{a.priceAsOf === null ? "Sample value" : "No history yet"}</small>
              )}
            </span>
          </Link>
        ))}
        {view.phoneRows.length === 0 && (
          <p className="k-sub k-mk-empty">
            {data.assets.length === 0 ? "The server isn't answering. Refresh in a moment." : "No asset matches that search."}
          </p>
        )}
      </section>
    </div>
  );
}
