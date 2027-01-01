"use client";

import Link from "next/link";
import { useEffect, useMemo, useRef, useState } from "react";
import { listAssets, listPortfolios, type Asset, type Portfolio } from "@/lib/api";
import { naira, wholeNaira } from "@/lib/format";
import { CLASS_LABEL, MIN_ORDER, priceNote, priceOf, yieldLabel, yieldOf } from "@/lib/markets";
import { settled, usePageData } from "@/lib/usePageData";
import { Icon } from "./Icon";
import { Loading } from "./Loading";
import { Term } from "./Term";

type Filter = "ALL" | Asset["assetClass"];

const FILTERS: { key: Filter; label: string }[] = [
  { key: "ALL", label: "All" },
  { key: "FIXED_INCOME", label: "Bonds" },
  { key: "NG_STOCK", label: "NGX stocks" },
  { key: "ETF", label: "ETFs" },
  { key: "US_STOCK", label: "US stocks" },
];

interface Data {
  assets: Asset[];
  portfolios: Portfolio[];
}

async function load(shown: Data | null): Promise<Data> {
  const [assets, portfolios] = await Promise.allSettled([listAssets(), listPortfolios()]);
  return { assets: settled(assets, shown?.assets, []), portfolios: settled(portfolios, shown?.portfolios, []) };
}

/**
 * Every investment as a stacked list of cards. `active` is false while an order is open on top of it:
 * the list stays in the page but out of sight, so coming back finds the same filter and place.
 */
export function InvestmentList({ active }: { active: boolean }) {
  const { data, refresh } = usePageData("invest", load);
  const assets = data?.assets ?? null;
  const [filter, setFilter] = useState<Filter>("ALL");
  const [query, setQuery] = useState("");

  // Runs again on the way back from an order, so something just bought says "Invest more".
  const wasActive = useRef(active);
  useEffect(() => {
    if (active && !wasActive.current) void refresh();
    wasActive.current = active;
  }, [active, refresh]);

  const held = useMemo(() => {
    const sums = new Map<string, number>();
    for (const h of (data?.portfolios ?? []).flatMap((p) => p.holdings)) sums.set(h.symbol, (sums.get(h.symbol) ?? 0) + h.valueNaira);
    return sums;
  }, [data]);

  const rows = useMemo(() => {
    const q = query.trim().toLowerCase();
    return (assets ?? [])
      .filter((a) => filter === "ALL" || a.assetClass === filter)
      .filter((a) => q === "" || a.symbol.toLowerCase().includes(q) || a.name.toLowerCase().includes(q));
  }, [assets, filter, query]);

  if (!active) return null;
  if (assets === null) return <Loading />;

  if (assets.length === 0) {
    return (
      <div className="k-card k-empty">
        <p>The server isn&apos;t answering. Start the back end and refresh.</p>
      </div>
    );
  }

  return (
    <section aria-labelledby="choose-title" className="k-products">
      <div className="k-products-head">
        <div>
          <h2 id="choose-title">Choose your investment</h2>
          <p className="k-sub">{priceNote(assets)} Yields are sample figures. Those on stocks and ETFs come from dividends and can change.</p>
        </div>
        <span className="k-label" role="status">
          {rows.length} {rows.length === 1 ? "investment" : "investments"}
        </span>
      </div>

      <div className="k-products-tools">
        <div className="k-seg" role="group" aria-label="Filter by type">
          {FILTERS.map((f) => (
            <button key={f.key} type="button" aria-pressed={filter === f.key} className={filter === f.key ? "on" : ""} onClick={() => setFilter(f.key)}>
              {f.label}
            </button>
          ))}
        </div>
        <div className="k-search">
          <Icon name="search" size={18} />
          <input type="search" placeholder="Search by name or symbol" aria-label="Search investments" value={query} onChange={(e) => setQuery(e.target.value)} />
        </div>
      </div>

      {rows.length === 0 ? (
        <div className="k-card k-empty">
          <p>No investment matches that. Try another name or filter.</p>
        </div>
      ) : (
        <ul className="k-products-list">
          {rows.map((a) => {
            const owned = held.get(a.symbol);
            return (
              <li key={a.id} className="k-card k-product">
                <div className="k-product-name">
                  <h3>{a.name}</h3>
                  <p className="k-sub">
                    {a.symbol} · {CLASS_LABEL[a.assetClass]} · Risk {a.riskRating} of 5
                  </p>
                  {owned !== undefined && <p className="k-product-held">You hold {wholeNaira(owned)}</p>}
                </div>
                <dl>
                  <div>
                    <dt>Min investment</dt>
                    <dd>{naira(MIN_ORDER)}</dd>
                  </div>
                  <div>
                    <dt>Price per unit</dt>
                    <dd>{priceOf(a)}</dd>
                  </div>
                  <div className="yield">
                    <dt>
                      <Term k="yield">{yieldLabel(a)}</Term>
                    </dt>
                    <dd>{yieldOf(a)}</dd>
                  </div>
                </dl>
                <Link href={`/invest?symbol=${encodeURIComponent(a.symbol)}`} className="k-btn dark" aria-label={`${owned === undefined ? "Invest now" : "Invest more"} in ${a.name}`}>
                  {owned === undefined ? "Invest now" : "Invest more"}
                </Link>
              </li>
            );
          })}
        </ul>
      )}
    </section>
  );
}
