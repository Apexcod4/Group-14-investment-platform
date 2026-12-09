"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { Mascot } from "@/components/app/Mascot";
import { useSession } from "@/components/Session";
import {
  buyPortfolio, createWallet, fundWallet, getQuestions, getWallet, recommend, submitRisk,
  type Portfolio, type QuizQuestion, type RecOption, type Recommendation, type Wallet,
} from "@/lib/api";
import { naira } from "@/lib/format";

/** Highest asset risk (of 10) shown for each quiz result. */
const RISK_LIMIT: Record<string, number> = { CONSERVATIVE: 4, MODERATE: 7, GROWTH: 10 };
const PROFILE_LABEL: Record<string, string> = { CONSERVATIVE: "Conservative", MODERATE: "Moderate", GROWTH: "Growth" };

const message = (e: unknown, fallback: string) => (e instanceof Error ? e.message : fallback);

export function BuildForMe({ startRetaking = false }: { startRetaking?: boolean }) {
  const { account, setAccount } = useSession();
  const profile = account?.riskProfile ?? null;
  const [retaking, setRetaking] = useState(startRetaking);

  return (
    <>
      {profile !== null && !retaking && (
        <p className="lede">Say what you can invest, and Kernel suggests portfolios with the reasons behind them.</p>
      )}

      {profile === null || retaking ? (
        <Quiz
          onDone={(a) => {
            setAccount(a);
            setRetaking(false);
          }}
        />
      ) : (
        <>
          <p>
            Your risk profile: <strong>{PROFILE_LABEL[profile] ?? profile}</strong>{" "}
            <button type="button" className="ghost" onClick={() => setRetaking(true)}>
              Retake the quiz
            </button>
          </p>
          <Builder riskLimit={RISK_LIMIT[profile]} />
        </>
      )}
    </>
  );
}

/** The same cut-offs the server uses on a score out of 15, applied to a score scaled up from the answers so far. */
function leaning(answers: (number | undefined)[]): keyof typeof RISK_LIMIT | null {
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
      <div className="k-invest" aria-busy="true" />
    );
  }

  const percent = Math.round(((step + 1) / total) * 100);

  return (
    <div className="k-invest">
      <form onSubmit={onNext} className="k-card k-order" aria-label="Risk quiz">
        <div className="k-field">
          <div className="k-row">
            <span className="k-chip sage">
              Question {step + 1} of {total}
            </span>
            <span className="k-label">{percent}% complete</span>
          </div>
          <div className="k-meter light" role="progressbar" aria-valuemin={0} aria-valuemax={100} aria-valuenow={percent} aria-label="Quiz progress">
            <div style={{ width: `${percent}%` }} />
          </div>
        </div>

        <h2 className="k-question">{q.text}</h2>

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

      <aside className="k-card dark k-preview" aria-label="Your risk profile so far">
        <div className="k-row">
          <div>
            <span className="k-chip lime">{lean ? PROFILE_LABEL[lean] : "Not started"}</span>
            <h2 className="k-preview-title">Your risk profile so far</h2>
          </div>
          <div className="k-mascot-box">
            <Mascot variant="smile" />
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
              <dd>Assets up to risk {RISK_LIMIT[k]} of 10</dd>
            </div>
          ))}
        </dl>
      </aside>
    </div>
  );
}

function Builder({ riskLimit }: { riskLimit: number }) {
  const [wallet, setWallet] = useState<Wallet | null>(null);
  const [budget, setBudget] = useState("");
  const [result, setResult] = useState<Recommendation | null>(null);
  const [bought, setBought] = useState<Portfolio | null>(null);
  const [error, setError] = useState<string | null>(null);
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
  }, []);

  async function onSuggest(e: React.FormEvent) {
    e.preventDefault();
    setError(null);
    setBought(null);
    setBusy(true);
    try {
      setResult(await recommend(Number(budget), riskLimit));
    } catch (err) {
      setError(message(err, "Couldn't build suggestions."));
    } finally {
      setBusy(false);
    }
  }

  return (
    <>
      <WalletCard wallet={wallet} onChange={loadWallet} />

      <form onSubmit={onSuggest} className="form narrow" aria-label="Budget">
        <h2>How much do you want to invest?</h2>
        <label>
          Amount (₦)
          <input type="number" inputMode="decimal" min="1000" step="0.01" required value={budget} onChange={(e) => setBudget(e.target.value)} />
          <span className="hint">At least ₦1,000. Assets up to risk {riskLimit} of 10 are used, based on your quiz.</span>
        </label>
        <button type="submit" disabled={busy}>{busy ? "Working…" : "Suggest portfolios"}</button>
      </form>

      {error && <p className="notice" role="alert">{error}</p>}

      {bought && (
        <p className="success" role="status">
          Bought <strong>{bought.name}</strong> for {naira(bought.invested)}.{" "}
          <Link href="/plans">Set up auto-invest for it</Link>.
        </p>
      )}

      {result && (
        <section aria-label="Suggested portfolios">
          <h2>Suggestions for {naira(result.amount)}</h2>
          <p className="muted">
            {result.notice} Prices are end-of-day, and US assets are converted to naira at a fixed rate, so units are approximate.
          </p>
          {result.options.length === 0 && <p className="muted">Nothing fits that amount and risk level. Try a larger amount.</p>}
          <div className="options">
            {result.options.map((o) => (
              <Option
                key={o.name}
                option={o}
                balance={wallet?.balance ?? 0}
                onBought={async (p) => {
                  setBought(p);
                  setResult(null);
                  await loadWallet();
                }}
              />
            ))}
          </div>
        </section>
      )}
    </>
  );
}

function WalletCard({ wallet, onChange }: { wallet: Wallet | null; onChange: () => Promise<void> }) {
  const [amount, setAmount] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  async function onAdd(e: React.FormEvent) {
    e.preventDefault();
    setError(null);
    setBusy(true);
    try {
      await fundWallet(Number(amount));
      setAmount("");
      await onChange();
    } catch (err) {
      setError(message(err, "Couldn't add the money."));
    } finally {
      setBusy(false);
    }
  }

  return (
    <section className="walletcard" aria-label="Wallet">
      <p>
        Wallet balance: <strong>{wallet ? naira(wallet.balance) : "…"}</strong>
      </p>
      <form onSubmit={onAdd} className="inline">
        <label>
          Add money (₦, simulated)
          <input type="number" min="100" step="0.01" required value={amount} onChange={(e) => setAmount(e.target.value)} />
        </label>
        <button type="submit" className="ghost" disabled={busy}>{busy ? "Adding…" : "Add"}</button>
      </form>
      {error && <p className="notice" role="alert">{error}</p>}
    </section>
  );
}

function Option({ option, balance, onBought }: { option: RecOption; balance: number; onBought: (p: Portfolio) => Promise<void> }) {
  const [name, setName] = useState(option.name);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const short = balance < option.total;

  async function onBuy() {
    setError(null);
    setBusy(true);
    try {
      const p = await buyPortfolio(name, option.items.map((i) => ({ symbol: i.symbol, amount: i.amount })));
      await onBought(p);
    } catch (err) {
      setError(message(err, "Couldn't buy this portfolio."));
      setBusy(false);
    }
  }

  return (
    <article className="option">
      <h3>{option.name}</h3>
      <p className="muted">
        {option.riskLevel} risk · {naira(option.total)}
      </p>
      <p>{option.reason}</p>
      <div className="scroll">
        <table>
          <thead>
            <tr><th>Asset</th><th className="num">Amount</th><th className="num">Units</th></tr>
          </thead>
          <tbody>
            {option.items.map((i) => (
              <tr key={i.symbol}>
                <td><strong>{i.symbol}</strong> <span className="muted">{i.name}</span></td>
                <td className="num">{naira(i.amount)}</td>
                <td className="num">{i.units}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      <label>
        Portfolio name
        <input value={name} maxLength={120} onChange={(e) => setName(e.target.value)} />
      </label>
      {short && <p className="hint">Your wallet needs {naira(option.total - balance)} more. Add money above.</p>}
      {error && <p className="notice" role="alert">{error}</p>}
      <button type="button" disabled={busy || short || name.trim() === ""} onClick={onBuy}>
        {busy ? "Buying…" : `Buy for ${naira(option.total)}`}
      </button>
    </article>
  );
}
