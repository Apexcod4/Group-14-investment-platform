import Link from "next/link";
import { LandingActions } from "@/components/LandingActions";
import { Mascot } from "@/components/app/Mascot";
import type { Asset, AssetChange } from "@/lib/api";
import { CLASS_LABEL, priceOf, signed } from "@/lib/markets";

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

/** An example split, shown for illustration. Prices beside it come from the real asset list when the server is up. */
const SAMPLE_MIX: { symbol: string; fallback: Asset["assetClass"]; share: number; colour: string }[] = [
  { symbol: "MTNN", fallback: "NG_STOCK", share: 45, colour: "#111312" },
  { symbol: "VOO", fallback: "ETF", share: 35, colour: "#94c291" },
  { symbol: "FGN28", fallback: "FIXED_INCOME", share: 20, colour: "#f5c52b" },
];

export default async function Landing() {
  const [assets, changes] = await Promise.all([get<Asset[]>("/api/assets"), get<AssetChange[]>("/api/assets/changes")]);
  const changeOf = new Map((changes ?? []).map((c) => [c.symbol, c]));
  const rows = SAMPLE_MIX.map((m) => {
    const asset = assets?.find((a) => a.symbol === m.symbol) ?? assets?.find((a) => a.assetClass === m.fallback) ?? null;
    return { ...m, asset, change: asset ? changeOf.get(asset.symbol) : undefined };
  });

  return (
    <div className="k-land-page">
      <svg className="k-land-bg" viewBox="0 0 1280 900" preserveAspectRatio="xMidYMid slice" fill="none" aria-hidden="true">
        <defs>
          <radialGradient id="landSage" cx="78%" cy="22%" r="48%">
            <stop offset="0%" stopColor="#94c291" stopOpacity="0.22" />
            <stop offset="100%" stopColor="#94c291" stopOpacity="0" />
          </radialGradient>
          <radialGradient id="landGold" cx="18%" cy="78%" r="40%">
            <stop offset="0%" stopColor="#f5c52b" stopOpacity="0.14" />
            <stop offset="100%" stopColor="#f5c52b" stopOpacity="0" />
          </radialGradient>
        </defs>
        <rect width="1280" height="900" fill="url(#landSage)" />
        <rect width="1280" height="900" fill="url(#landGold)" />
        <path d="M-80 680 C 220 540, 440 760, 740 580 C 980 440, 1120 520, 1340 340" stroke="#94c291" strokeOpacity="0.35" strokeWidth="1.5" />
        <path d="M160 -40 C 320 180, 620 120, 880 280 C 1080 395, 1180 220, 1340 120" stroke="#94c291" strokeOpacity="0.28" strokeWidth="1.5" />
        <circle cx="1080" cy="760" r="240" stroke="#94c291" strokeOpacity="0.22" strokeWidth="1" />
      </svg>

      <header className="k-land-head">
        <Link href="/" className="k-land-brand">
          Kernel<span aria-hidden="true" />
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
              <div className="k-mascot-box">
                <Mascot variant="smile" />
              </div>
            </div>
            <div className="k-land-copy">
              <h1>Practice investing before you risk a kobo.</h1>
              <p>Learn NGX stocks, US ETFs, and FGN Savings Bonds with simulated cash, plain-language guides, and a custom starter portfolio.</p>
            </div>
            <div className="k-land-cta">
              <Link href="/sign-in?mode=register" className="k-land-btn sage big">
                Start practicing free
              </Link>
              <a href="#markets" className="k-land-btn ghost big">
                Explore markets
              </a>
            </div>
          </div>

          <div id="markets" className="k-land-markets">
          <div className="k-land-card k-land-mix">
            <div className="k-land-row">
              <h2>Sample starter mix</h2>
              <span className="k-land-tag">Moderate</span>
            </div>
            <div className="k-land-sample">
              <div className="k-land-row">
                <span className="k-land-muted">Example split of ₦100,000</span>
              </div>
              <div className="k-land-bar" aria-hidden="true">
                {rows.map((r) => (
                  <div key={r.symbol} style={{ width: `${r.share}%`, background: r.colour }} />
                ))}
              </div>
            </div>
            <ul>
              {rows.map((r) => (
                <li key={r.symbol}>
                  <div>
                    <p className="k-land-sym">{r.asset?.symbol ?? r.symbol}</p>
                    <p className="k-land-muted">
                      {r.asset ? CLASS_LABEL[r.asset.assetClass] : CLASS_LABEL[r.fallback]} · {r.share}%
                    </p>
                  </div>
                  {r.asset &&
                    (r.change ? (
                      <span className={`k-land-chip ${r.change.changePercent >= 0 ? "gain" : "loss"}`}>
                        {priceOf(r.asset)} ({signed(r.change.changePercent)})
                      </span>
                    ) : r.asset.assetClass === "FIXED_INCOME" ? (
                      <span className="k-land-chip">{(r.asset.dividendYield * 100).toFixed(1)}% / yr</span>
                    ) : (
                      <span className="k-land-chip">{priceOf(r.asset)}</span>
                    ))}
                </li>
              ))}
            </ul>
            <p className="k-land-muted">{assets ? "Prices are end-of-day and not live. Bond values are samples." : "Prices show here when the server is running."}</p>
          </div>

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
            <p>Practice buying NGX stocks, US stocks, ETFs and FGN bonds with simulated cash. Prices are end-of-day, not live.</p>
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
