"use client";

import Link from "next/link";
import { useParams } from "next/navigation";
import { useEffect, useMemo, useState } from "react";
import { Loading } from "@/components/app/Loading";
import { NoHistory } from "@/components/app/NoHistory";
import { getHistory, listAssetChanges, listAssets, listPortfolios, type Asset, type AssetChange, type PricePoint, type Portfolio } from "@/lib/api";
import { day, naira, wholeNaira } from "@/lib/format";
import { CLASS_LABEL, MIN_ORDER, priceOf, signed } from "@/lib/markets";
import { Term } from "@/components/app/Term";
import { settled, usePageData } from "@/lib/usePageData";

/** Each range asks for a number of closing prices; the real number of trading days in it varies. */
const RANGES = [
  { key: "1W", label: "1W", closes: 6 },
  { key: "1M", label: "1M", closes: 22 },
  { key: "3M", label: "3M", closes: 66 },
] as const;
type RangeKey = (typeof RANGES)[number]["key"];

const W = 600;
const H = 180;

interface Data {
  assets: Asset[];
  changes: AssetChange[];
  portfolios: Portfolio[];
}

async function load(shown: Data | null): Promise<Data> {
  const [assets, changes, portfolios] = await Promise.allSettled([listAssets(), listAssetChanges(), listPortfolios()]);
  return {
    assets: settled(assets, shown?.assets, []),
    changes: settled(changes, shown?.changes, []),
    portfolios: settled(portfolios, shown?.portfolios, []),
  };
}

/** Turns closes into an SVG line and the area under it, scaled to fill the chart. */
function chartPaths(points: PricePoint[]) {
  const closes = points.map((p) => p.close);
  const lo = Math.min(...closes);
  const hi = Math.max(...closes);
  const span = hi - lo || 1;
  const xy = points.map((p, i) => [(i / (points.length - 1)) * W, 148 - ((p.close - lo) / span) * 120] as const);
  const line = xy.map(([x, y], i) => `${i === 0 ? "M" : "L"}${x.toFixed(1)} ${y.toFixed(1)}`).join(" ");
  return { line, area: `${line} L${W} ${H} L0 ${H} Z`, last: xy[xy.length - 1], lo, hi };
}

export default function AssetDetailPage() {
  const { symbol: raw } = useParams<{ symbol: string }>();
  const symbol = decodeURIComponent(raw).toUpperCase();
  // One memory for every asset page: the lists are the same, so opening a second asset is instant too.
  const { data: lists } = usePageData("asset", load);
  const [range, setRange] = useState<RangeKey>("1W");
  const [history, setHistory] = useState<PricePoint[] | null>(null);

  const data = useMemo(() => {
    if (!lists) return null;
    const held = lists.portfolios.flatMap((p) => p.holdings).filter((h) => h.symbol === symbol);
    return {
      asset: lists.assets.find((a) => a.symbol === symbol) ?? null,
      change: lists.changes.find((c) => c.symbol === symbol),
      position: held.length ? { units: held.reduce((s, h) => s + h.units, 0), value: held.reduce((s, h) => s + h.valueNaira, 0) } : null,
    };
  }, [lists, symbol]);

  useEffect(() => {
    let live = true;
    setHistory(null);
    const closes = RANGES.find((r) => r.key === range)!.closes;
    getHistory(symbol, closes)
      .then((h) => live && setHistory(h))
      .catch(() => live && setHistory([]));
    return () => {
      live = false;
    };
  }, [symbol, range]);

  const chart = useMemo(() => (history && history.length >= 2 ? chartPaths(history) : null), [history]);
  const delta = history && history.length >= 2 ? ((history[history.length - 1].close - history[0].close) / history[0].close) * 100 : null;

  if (!data) return <Loading />;

  const a = data.asset;
  if (!a) {
    return (
      <div className="k-dash">
        <section className="k-card">
          <p className="k-title">We could not find {symbol}.</p>
          <p className="k-sub body">It may not be on Kernel, or the server isn&apos;t answering.</p>
          <Link href="/markets" className="k-btn dark small">
            Back to Markets
          </Link>
        </section>
      </div>
    );
  }

  const isBond = a.assetClass === "FIXED_INCOME";

  return (
    <div className="k-dash k-detail">
      <div className="k-detail-main">
        <section aria-label="Price and chart" className="k-card dark k-pricecard">
          <div className="k-row">
            <div className="k-row left">
              <div>
                <span className="k-label">
                  {a.priceAsOf ? `Close, ${day(a.priceAsOf)}` : "Sample value"} / {a.name}
                </span>
                <p className="k-hero-value">{priceOf(a)}</p>
                {!isBond && delta !== null && (
                  <span className={`k-chip k-phone ${delta >= 0 ? "lime" : "loss"}`}>
                    {signed(delta)} ({range})
                  </span>
                )}
              </div>
            </div>
            {!isBond && (
              <div className="k-row left k-desk">
                {delta !== null && (
                  <span className={`k-chip ${delta >= 0 ? "lime" : "loss"}`}>
                    {signed(delta)} ({range})
                  </span>
                )}
                <div className="k-seg dark" role="tablist" aria-label="Chart range">
                  {RANGES.map((r) => (
                    <button key={r.key} type="button" role="tab" aria-selected={range === r.key} className={range === r.key ? "on" : ""} onClick={() => setRange(r.key)}>
                      {r.label}
                    </button>
                  ))}
                </div>
              </div>
            )}
          </div>

          {chart ? (
            <>
              <svg className="k-line" viewBox={`0 0 ${W} ${H}`} fill="none" role="img" aria-label={`${symbol} closing prices, ${range}`}>
                <path d={chart.area} fill="currentColor" fillOpacity="0.16" />
                <path d={chart.line} stroke="currentColor" strokeWidth="3" strokeLinecap="round" strokeLinejoin="round" />
                <circle cx={chart.last[0]} cy={chart.last[1]} r="5" fill="#94c291" />
              </svg>
              <div className="k-row">
                <span className="k-label">{day(history![0].date)}</span>
                <span className="k-label">
                  Low {a.currency === "NGN" ? naira(chart.lo) : `$${chart.lo.toFixed(2)}`} / High {a.currency === "NGN" ? naira(chart.hi) : `$${chart.hi.toFixed(2)}`}
                </span>
                <span className="k-label">{day(history![history!.length - 1].date)}</span>
              </div>
            </>
          ) : (
            history === null ? (
              <p className="k-label k-nochart">Loading prices</p>
            ) : (
              <div className="k-empty center k-nochart">
                <p className="k-empty-title">{isBond ? "No price chart for this product" : "Not enough prices for a chart yet"}</p>
                <p>
                  {isBond
                    ? "Fixed income pays a steady yield on a sample price, so there is nothing to chart. The yield is shown on the right."
                    : "The chart appears once Kernel has a few days of closing prices. You can still buy at the price shown."}
                </p>
              </div>
            )
          )}

          {!isBond && (
            <div className="k-seg dark k-phone" role="tablist" aria-label="Chart range">
              {RANGES.map((r) => (
                <button key={r.key} type="button" role="tab" aria-selected={range === r.key} className={range === r.key ? "on" : ""} onClick={() => setRange(r.key)}>
                  {r.label}
                </button>
              ))}
            </div>
          )}
        </section>

        <section aria-label="Key figures" className="k-bento">
          <div className="k-card">
            <span className="k-label">Your holding</span>
            <p className="k-title">{data.position ? naira(data.position.value) : "Not held"}</p>
            <span className="k-label">{data.position ? `${Number(data.position.units.toFixed(4))} units` : `You don't hold ${a.symbol} yet`}</span>
          </div>
          <div className="k-card lime">
            <span className="k-label strong">{isBond ? "Yield" : "Dividend yield"}</span>
            <p className="k-title">{(a.dividendYield * 100).toFixed(2)}%</p>
            <span className="k-label">a year</span>
          </div>
        </section>

        <section aria-label={`About ${a.name}`} className="k-card">
          <h2>About {a.name}</h2>
          <p className="k-sub body">
            {a.sector} / {CLASS_LABEL[a.assetClass]} on {a.exchange}. Priced in {a.currency}
            {a.currency !== "NGN" ? ", converted to naira when you buy" : ""}. Risk {a.riskRating} out of 5.
          </p>
        </section>
      </div>

      <aside className="k-card k-position" aria-label="Your position">
        <h2 className="k-desk">Your position</h2>
        {data.position ? (
          <div className="k-row k-desk">
            <span className="k-big">{naira(data.position.value)}</span>
            <span className="k-label">{Number(data.position.units.toFixed(4))} units</span>
          </div>
        ) : (
          <div className="k-empty small k-desk">
            <p className="k-empty-title">You don&apos;t hold {a.symbol} yet</p>
            <p>Buy at least {wholeNaira(MIN_ORDER)} to start a position. It will show here with its value and units.</p>
          </div>
        )}
        <div className="k-tiles two k-desk">
          <div>
            <span className="k-label">
              <Term k="since-close" />
            </span>
            <p className="k-title">{data.change ? signed(data.change.changePercent) : <NoHistory />}</p>
          </div>
          <div>
            <span className="k-label">
              <Term k="yield">{isBond ? "Yield" : "Dividend yield"}</Term>
            </span>
            <p className="k-title">{(a.dividendYield * 100).toFixed(2)}%</p>
          </div>
        </div>
        <Link href={`/invest?symbol=${a.symbol}`} className="k-btn dark wide">
          Buy {a.symbol}
        </Link>
        <Link href="/plans" className="k-btn quiet-fill wide">
          Auto-invest
        </Link>
      </aside>
    </div>
  );
}
