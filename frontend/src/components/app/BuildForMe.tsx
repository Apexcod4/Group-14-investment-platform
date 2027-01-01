"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { useSession } from "@/components/Session";
import {
  buyPortfolio, createWallet, getQuestions, getWallet, listAssets, recommend, submitRisk,
  type Asset, type Portfolio, type QuizQuestion, type Recommendation, type Wallet,
} from "@/lib/api";
import { naira } from "@/lib/format";
import { CLASS_LABEL, priceNote, RISK_LIMIT, riskOf5, shownLimit } from "@/lib/markets";
import { Loading } from "./Loading";

const PROFILE_LABEL: Record<string, string> = { CONSERVATIVE: "Conservative", MODERATE: "Moderate", GROWTH: "Growth" };

const message = (e: unknown, fallback: string) => (e instanceof Error ? e.message : fallback);

export function BuildForMe({ startRetaking = false }: { startRetaking?: boolean }) {
  const { account, setAccount } = useSession();
  const profile = account?.riskProfile ?? null;
  const [retaking, setRetaking] = useState(startRetaking);

  return (
    <>
      {profile === null || retaking ? (
        <Quiz
          onDone={(a) => {
            setAccount(a);
            setRetaking(false);
          }}
        />
      ) : (
        <>
          <div className="k-row left k-profilebar">
            <span className="k-chip sage">
              {PROFILE_LABEL[profile] ?? profile} profile · assets up to risk {shownLimit(RISK_LIMIT[profile])} of 5
            </span>
            <button type="button" className="k-quiet" onClick={() => setRetaking(true)}>
              Retake quiz
            </button>
          </div>
          <Builder riskLimit={RISK_LIMIT[profile]} />
        </>
      )}
    </>
  );
}

/** The same cut-offs the server uses on a score out of 15, applied to a score scaled up from the answers so far. */
function leaning(answers: (number | undefined)[]): string | null {
  const given = answers.filter((a): a is number => a !== undefined);
  if (given.length === 0) return null;
  const scaled = (given.reduce((s, a) => s + a, 0) / given.length) * 5;
  return scaled <= 5 ? "CONSERVATIVE" : scaled <= 10 ? "MODERATE" : "GROWTH";
}

const PROFILES = ["CONSERVATIVE", "MODERATE", "GROWTH"] as const;

function Quiz({ onDone }: { onDone: (a: Awaited<ReturnType<typeof submitRisk>>) => void }) {
  const [questions, setQuestions] = useState<QuizQuestion[]>([]);
  const [answers, setAnswers] = useState<(number | undefined)[]>([]);
  const [step, setStep] = useState(0);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    getQuestions().then(setQuestions, (e) => setError(message(e, "Couldn't load the questions.")));
  }, []);

  const total = questions.length;
  const q = questions[step];
  const last = step === total - 1;
  const chosen = answers[step];
  const lean = leaning(answers);

  async function submit() {
    setBusy(true);
    setError(null);
    try {
      onDone(await submitRisk(answers as number[]));
    } catch (err) {
      setError(message(err, "Couldn't save your answers."));
      setBusy(false);
    }
  }

  function onNext(e: React.FormEvent) {
    e.preventDefault();
    if (chosen === undefined || busy) return;
    if (last) void submit();
    else setStep(step + 1);
  }

  if (!q) {
    return error ? (
      <p role="alert" className="k-error banner">
        {error}
      </p>
    ) : (
      <Loading />
    );
  }

  const percent = Math.round(((step + 1) / total) * 100);

  return (
    <div className="k-invest">
      <form onSubmit={onNext} className="k-card k-order k-quiz" aria-label="Risk quiz">
        <div className="k-field">
          <div className="k-row k-desk">
            <span className="k-chip sage">
              Question {step + 1} of {total}
            </span>
            <span className="k-label">{percent}% complete</span>
          </div>
          <div className="k-meter light" role="progressbar" aria-valuemin={0} aria-valuemax={100} aria-valuenow={percent} aria-label="Quiz progress">
            <div style={{ width: `${percent}%` }} />
          </div>
        </div>

        <h2 className="k-question k-desk">{q.text}</h2>
        <div className="k-card dark k-qcard k-phone" aria-hidden="true">
          <div>
            <span className="k-chip sage">
              Question {step + 1} of {total}
            </span>
            <p>{q.text}</p>
          </div>
        </div>

        <fieldset className="k-methods stack">
          <legend className="k-sr">{q.text}</legend>
          <div role="radiogroup" aria-label={q.text}>
            {q.options.map((o, v) => (
              <button
                key={o}
                type="button"
                role="radio"
                aria-checked={chosen === v}
                className={chosen === v ? "on" : ""}
                onClick={() => setAnswers((prev) => { const next = [...prev]; next[step] = v; return next; })}
              >
                <strong>{o}</strong>
                <i aria-hidden="true">{chosen === v ? "✓" : ""}</i>
              </button>
            ))}
          </div>
        </fieldset>

        <p className="k-sub">This quiz is a rough, educational starting point. It is not financial advice.</p>
        {error && (
          <p role="alert" className="k-error banner">
            {error}
          </p>
        )}

        <div className="k-row k-quizbar">
          <button type="button" className="k-btn quiet-fill" disabled={step === 0 || busy} onClick={() => setStep(step - 1)}>
            Back
          </button>
          <button type="submit" className="k-btn dark grow" disabled={chosen === undefined || busy}>
            {busy ? "Saving" : last ? "See my risk profile" : "Next question"}
          </button>
        </div>
      </form>

      <aside className="k-card dark k-preview k-desk" aria-label="Your risk profile so far">
        <div className="k-row">
          <div>
            <span className="k-chip lime">{lean ? PROFILE_LABEL[lean] : "Not started"}</span>
            <h2 className="k-preview-title">Your risk profile so far</h2>
          </div>
        </div>
        <p className="k-label">
          {lean
            ? "This leans on the answers you have given. The final result is worked out after the last question."
            : "Answer the first question to see where you are leaning."}
        </p>
        <div className="k-bands" aria-hidden="true">
          {PROFILES.map((k) => (
            <div key={k} className={lean === k ? "on" : ""} />
          ))}
        </div>
        <dl className="k-lines">
          {PROFILES.map((k) => (
            <div key={k} className={lean === k ? "k-here" : ""}>
              <dt className="k-label">{PROFILE_LABEL[k]}</dt>
              <dd>Assets up to risk {shownLimit(RISK_LIMIT[k])} of 5</dd>
            </div>
          ))}
        </dl>
      </aside>
    </div>
  );
}

const SWATCH = ["#111312", "#94c291", "#f5c52b", "#5c635e", "#dce8d9"];
const PRESETS = [10000, 25000, 50000, 100000];
const MIN_BUDGET = 1000;

const parseMoney = (v: string) => Number(v.replace(/[,\s₦]/g, ""));
const grouped = (n: number) => n.toLocaleString("en-NG");

function Builder({ riskLimit }: { riskLimit: number }) {
  const [wallet, setWallet] = useState<Wallet | null>(null);
  const [assets, setAssets] = useState<Asset[]>([]);
  const [budget, setBudget] = useState("50,000");
  const [result, setResult] = useState<Recommendation | null>(null);
  const [pick, setPick] = useState(0);
  const [name, setName] = useState("");
  const [bought, setBought] = useState<Portfolio | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);
  const [busy, setBusy] = useState(false);

  async function loadWallet() {
    try {
      setWallet(await getWallet());
    } catch {
      setWallet(await createWallet()); // first visit: no wallet yet
    }
  }

  useEffect(() => {
    loadWallet().catch((e) => setError(message(e, "Couldn't load your wallet.")));
    listAssets().then(setAssets, () => setAssets([]));
  }, []);

  const amount = parseMoney(budget);
  const valid = Number.isFinite(amount) && amount >= MIN_BUDGET;

  // Suggestions follow the budget as it is typed, once it has settled for a moment.
  useEffect(() => {
    if (!valid) {
      setResult(null);
      return;
    }
    let stale = false;
    setLoading(true);
    const t = setTimeout(() => {
      recommend(amount, riskLimit).then(
        (r) => {
          if (stale) return;
          setResult(r);
          setPick(0);
          setError(null);
          setLoading(false);
        },
        (e) => {
          if (stale) return;
          setResult(null);
          setError(message(e, "Couldn't build suggestions."));
          setLoading(false);
        },
      );
    }, 400);
    return () => {
      stale = true;
      clearTimeout(t);
    };
  }, [amount, valid, riskLimit]);

  const option = result?.options[pick];
  useEffect(() => setName(option?.name ?? ""), [option?.name]);

  const bySymbol = new Map(assets.map((a) => [a.symbol, a]));
  const balance = wallet?.balance ?? 0;
  // Shares are of the whole budget, as on the landing page, so what stays in the wallet gets a share too.
  const whole = result?.amount ?? 0;
  const kept = option ? Math.max(0, whole - option.total) : 0;
  // Shown with one decimal: whole numbers could add up to 98% on screen.
  const share = (n: number) => (whole > 0 ? (n / whole) * 100 : 0);
  const short = option ? Math.max(0, option.total - balance) : 0;
  // Only what the data supports: dividends and interest, weighted by how much goes into each asset.
  const yieldPct = option
    ? (option.items.reduce((s, i) => s + i.amount * (bySymbol.get(i.symbol)?.dividendYield ?? 0), 0) / option.total) * 100
    : 0;

  async function onBuy() {
    if (!option) return;
    setError(null);
    setBusy(true);
    try {
      const p = await buyPortfolio(name, option.items.map((i) => ({ symbol: i.symbol, amount: i.amount })));
      setBought(p);
      setResult(null);
      await loadWallet();
    } catch (err) {
      setError(message(err, "Couldn't buy this portfolio."));
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="k-build">
      <div className="k-build-left">
        <section className="k-card dark k-budget" aria-label="Budget">
          <div className="k-row">
            <div>
              <span className="k-label">Step 2 of 2</span>
              <h2>
                <label htmlFor="budget">Enter your simulated budget</label>
              </h2>
            </div>
          </div>
          <div className="k-money">
            <span aria-hidden="true">₦</span>
            <input
              id="budget"
              inputMode="decimal"
              autoComplete="off"
              value={budget}
              onChange={(e) => setBudget(e.target.value)}
              aria-describedby="budget-hint"
            />
            <small>NGN</small>
          </div>
          <div className="k-chips">
            {PRESETS.map((n) => (
              <button key={n} type="button" className={amount === n ? "on" : ""} onClick={() => setBudget(grouped(n))}>
                ₦{n / 1000}k
              </button>
            ))}
          </div>
          <p id="budget-hint" className={valid ? "k-label" : "k-label k-warn"}>
            {valid ? `Assets up to risk ${shownLimit(riskLimit)} of 5 are used, based on your quiz.` : `Enter at least ${naira(MIN_BUDGET).replace(".00", "")}.`}
          </p>
          <div className="k-row k-walletline">
            <span className="k-label">Wallet cash</span>
            <strong>{wallet ? naira(wallet.balance) : "…"}</strong>
          </div>
        </section>

        <section className="k-card k-confirm" aria-label="Confirm">
          {bought ? (
            <p role="status" className="k-success">
              Bought <strong>{bought.name}</strong> for {naira(bought.invested)}.{" "}
              <Link href="/plans">Set up auto-invest for it</Link> or <Link href="/portfolio">see your portfolios</Link>.
            </p>
          ) : (
            <>
              <div className="k-row k-desk">
                <span className="k-label">Estimated yearly income</span>
                <span className="k-yield">{option ? `~${yieldPct.toFixed(1)}% / yr` : "..."}</span>
              </div>
              <p className="k-sub body k-desk">
                {option
                  ? `Puts ${naira(option.total).replace(".00", "")} ${option.items.length === 1 ? "into 1 simulated asset" : `across ${option.items.length} simulated assets`} in one click${kept > 0 ? ` and leaves ${naira(kept).replace(".00", "")} of your budget in your wallet` : ""}. The yearly income is on the invested part. Dividends and interest only, so it ignores price moves.`
                  : "Pick a budget to see how Kernel would split it."}
              </p>
              <label className="k-namefield">
                <span className="k-label">Portfolio name</span>
                <input value={name} maxLength={120} onChange={(e) => setName(e.target.value)} disabled={!option} />
              </label>
              {short > 0 && (
                <p className="k-sub body">
                  Your wallet needs {naira(short)} more. <Link href="/wallet/add">Add money</Link>
                </p>
              )}
              {error && (
                <p role="alert" className="k-error banner">
                  {error}
                </p>
              )}
              <button type="button" className="k-btn dark wide" disabled={!option || busy || short > 0 || name.trim() === ""} onClick={onBuy}>
                {busy ? "Buying" : "Confirm & build portfolio"}
              </button>
            </>
          )}
        </section>
      </div>

      <section className="k-card k-suggest" aria-label="Suggested portfolio" aria-busy={loading}>
        {option && result ? (
          <>
            <div className="k-row">
              <div>
                <h2>Suggested portfolio</h2>
                <p className="k-sub body">{option.reason}</p>
              </div>
              <span className="k-chip gain">{option.items.length} {option.items.length === 1 ? "asset" : "assets"}</span>
            </div>

            {result.options.length > 1 && (
              <div className="k-seg" role="group" aria-label="Portfolio options">
                {result.options.map((o, i) => (
                  <button key={o.name} type="button" aria-pressed={pick === i} className={pick === i ? "on" : ""} onClick={() => setPick(i)}>
                    {o.name}
                  </button>
                ))}
              </div>
            )}

            <div className="k-allocbar" aria-hidden="true">
              {option.items.map((i, n) => (
                <div key={i.symbol} style={{ width: `${share(i.amount)}%`, background: SWATCH[n % SWATCH.length] }} />
              ))}
              {kept > 0 && <div className="k-kept" style={{ width: `${share(kept)}%` }} />}
            </div>

            <ul className="k-holdlist">
              {option.items.map((i, n) => {
                const a = bySymbol.get(i.symbol);
                return (
                  <li key={i.symbol}>
                    <div className="k-row">
                      <div className="k-row left">
                        <i style={{ background: SWATCH[n % SWATCH.length] }} aria-hidden="true" />
                        <span className="k-title">
                          <span className="k-desk">{i.name} (</span>
                          {i.symbol}
                          <span className="k-desk">)</span>
                        </span>
                        {a && <span className="k-chip outline">{CLASS_LABEL[a.assetClass]}</span>}
                      </div>
                      <span className="k-title k-figures">
                        {share(i.amount).toFixed(1)}% · {naira(i.amount)}
                      </span>
                    </div>
                    <div className="k-why">
                      <span>Why this?</span>
                      <p>
                        {a ? `${a.sector}. ` : ""}Risk {riskOf5(i.risk)} of 5
                        {a && a.dividendYield > 0 ? `, pays about ${(a.dividendYield * 100).toFixed(1)}% a year` : ""}. About {i.units} units at the price used here.
                      </p>
                    </div>
                  </li>
                );
              })}
              {kept > 0 && (
                <li>
                  <div className="k-row">
                    <div className="k-row left">
                      <i className="k-kept" aria-hidden="true" />
                      <span className="k-title">Cash kept back</span>
                    </div>
                    <span className="k-title k-figures">
                      {share(kept).toFixed(1)}% · {naira(kept)}
                    </span>
                  </div>
                  <p className="k-sub">Not spent. It stays in your wallet as a safety buffer.</p>
                </li>
              )}
            </ul>
            <p className="k-sub">
              {result.notice} {assets.length > 0 ? `${priceNote(assets)} ` : ""}US assets are converted to naira at a fixed rate, so units are approximate.
            </p>
          </>
        ) : (
          <div className="k-empty">
            <h2>Suggested portfolio</h2>
            <p>
              {bought
                ? "Your portfolio is built. Change the budget to see more suggestions."
                : loading
                  ? "Working out suggestions."
                  : valid && result
                    ? "Nothing fits that amount and risk level. Try a larger amount."
                    : "Enter a budget of at least ₦1,000 to see the suggested split."}
            </p>
          </div>
        )}
      </section>
    </div>
  );
}
