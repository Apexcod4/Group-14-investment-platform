import Link from "next/link";
import { Suspense } from "react";
import { Logo } from "@/components/Logo";
import { LandingActions } from "@/components/LandingActions";
import { GuestPreview } from "@/components/GuestPreview";
import type { Asset, AssetChange } from "@/lib/api";
import { priceNote, priceOf, signed } from "@/lib/markets";

export const dynamic = "force-dynamic";

const BACKEND = process.env.BACKEND_URL ?? "http://localhost:8080";

async function get<T>(path: string): Promise<T | null> {
  try {
    const res = await fetch(`${BACKEND}${path}`, { cache: "no-store" });
    return res.ok ? ((await res.json()) as T) : null;
  } catch {
    return null;
  }
}

/** Three sample assets for the phone ticker strip. Prices come from the real asset list when the server is up. */
const SAMPLE_MIX: { symbol: string; fallback: Asset["assetClass"]; share: number; colour: string }[] = [
  { symbol: "MTNN", fallback: "NG_STOCK", share: 45, colour: "#111312" },
  { symbol: "VOO", fallback: "ETF", share: 35, colour: "#94c291" },
  { symbol: "FGNBOND", fallback: "FIXED_INCOME", share: 20, colour: "#f5c52b" },
];

type Market = Promise<[Asset[] | null, AssetChange[] | null]>;

/**
 * The three asset tiles. This part waits for the server on its own: <Suspense> below sends the rest of the page
 * straight away, shows the tiles without prices, and swaps these in when the answer arrives.
 */
async function Ticker({ market }: { market: Market }) {
  const [assets, changes] = await market;
  const changeOf = new Map((changes ?? []).map((c) => [c.symbol, c]));
  const rows = SAMPLE_MIX.map((m) => {
    const asset = assets?.find((a) => a.symbol === m.symbol) ?? assets?.find((a) => a.assetClass === m.fallback) ?? null;
    return { ...m, asset, change: asset ? changeOf.get(asset.symbol) : undefined };
  });
  return <Tiles rows={rows} />;
}

type TileRow = { symbol: string; asset: Asset | null; change?: AssetChange };

function Tiles({ rows }: { rows: TileRow[] }) {
  return (
    <div className="k-land-ticker" aria-label="Sample assets">
      {rows.map((r) => (
        <div key={r.symbol} className="k-land-tile">
          <span className="k-land-sym">{r.asset?.symbol ?? r.symbol}</span>
          {r.asset && <span className="k-land-muted">{priceOf(r.asset)}</span>}
          {r.asset &&
            (r.change ? (
              <span className={`k-land-move ${r.change.changePercent >= 0 ? "gain" : "loss"}`}>{signed(r.change.changePercent)}</span>
            ) : r.asset.assetClass === "FIXED_INCOME" ? (
              <span className="k-land-move gain">{(r.asset.dividendYield * 100).toFixed(1)}% yr</span>
            ) : null)}
        </div>
      ))}
    </div>
  );
}

const NOT_LIVE = "Prices are for practice, not live.";

async function PriceNote({ market }: { market: Market }) {
  const [assets] = await market;
  return assets?.length ? priceNote(assets) : NOT_LIVE;
}

export default function Landing() {
  // Started here but not awaited, so nothing on the page has to wait for it.
  const market: Market = Promise.all([get<Asset[]>("/api/assets"), get<AssetChange[]>("/api/assets/changes")]);

  return (
    <div className="k-land-page">
      <svg className="k-land-bg" viewBox="0 0 1280 900" preserveAspectRatio="xMidYMid slice" fill="none" aria-hidden="true">
        <path d="M-80 680 C 220 540, 440 760, 740 580 C 980 440, 1120 520, 1340 340" stroke="#94c291" strokeOpacity="0.35" strokeWidth="1.5" />
        <path d="M160 -40 C 320 180, 620 120, 880 280 C 1080 395, 1180 220, 1340 120" stroke="#94c291" strokeOpacity="0.28" strokeWidth="1.5" />
        <circle cx="1080" cy="760" r="240" stroke="#94c291" strokeOpacity="0.22" strokeWidth="1" />
      </svg>

      <header className="k-land-head">
        <Link href="/" className="k-logo k-land-brand">
          <Logo size={44} />
        </Link>
        <nav aria-label="On this page">
          <a href="#how">How it works</a>
          <a href="#markets">Markets</a>
          <a href="#learn">Learn</a>
        </nav>
        <LandingActions />
      </header>

      <main className="k-land-main">
        <section aria-label="Introduction" className="k-land-hero">
          <div className="k-land-pitch">
            <div className="k-land-pitchtop">
              <span className="k-land-pill">Simulated cash only</span>
            </div>
            <div className="k-land-copy">
              <h1>Practice investing before you risk a kobo.</h1>
              <p>Learn NGX stocks, US ETFs, and FGN Savings Bonds with simulated cash, plain-language guides, and a custom starter portfolio.</p>
            </div>
            <div className="k-land-cta">
              <Link href="/sign-in?mode=register" className="k-land-btn sage big">
                Start practicing free
              </Link>
              <a href="#try" className="k-land-btn ghost big">
                Try a budget
              </a>
            </div>
          </div>

          <GuestPreview />

          <div id="markets" className="k-land-markets">
            <Suspense fallback={<Tiles rows={SAMPLE_MIX.map((m) => ({ symbol: m.symbol, asset: null }))} />}>
              <Ticker market={market} />
            </Suspense>
          </div>
        </section>

        <section id="how" aria-label="What you can do" className="k-land-features">
          <div className="k-land-card k-land-skip">
            <span className="k-land-icon">
              <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
                <path d="M7 3v3m0 8v4M17 6v3m0 8v3" />
                <rect x="5" y="6" width="4" height="8" rx="1" />
                <rect x="15" y="9" width="4" height="8" rx="1" />
              </svg>
            </span>
            <h2>Real tickers, zero risk</h2>
            <p>Practice buying NGX stocks, US stocks, ETFs and FGN bonds with simulated cash.{" "}
              <Suspense fallback={NOT_LIVE}>
                <PriceNote market={market} />
              </Suspense>
            </p>
          </div>
          <div className="k-land-card soft">
            <span className="k-land-icon dark">
              <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
                <path d="M13 3 5 13.5h6L10 21l8-10.5h-6L13 3Z" />
              </svg>
            </span>
            <h2>Let Kernel build it</h2>
            <p>Take a 5-question risk check, enter any simulated budget, and see why each asset fits your goal.</p>
          </div>
          <div id="learn" className="k-land-card">
            <span className="k-land-icon quiet">
              <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
                <path d="M4 5.5A1.5 1.5 0 0 1 5.5 4H11v15H5.5A1.5 1.5 0 0 0 4 20.5v-15ZM20 5.5A1.5 1.5 0 0 0 18.5 4H13v15h5.5a1.5 1.5 0 0 1 1.5 1.5v-15Z" />
              </svg>
            </span>
            <h2>Short guides</h2>
            <p>Clear, jargon-free lessons on risk, diversification and how to read a stock forecast.</p>
          </div>
        </section>
      </main>

      <footer className="k-land-foot">
        <p>Simulated trading only. Nothing here is investment advice.</p>
        <p>Kernel Practice Simulator</p>
      </footer>
    </div>
  );
}
