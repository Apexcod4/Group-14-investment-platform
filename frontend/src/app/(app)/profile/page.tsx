"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { Icon } from "@/components/app/Icon";
import { labelCase } from "@/components/app/AppShell";
import { Mascot } from "@/components/app/Mascot";
import { useSession } from "@/components/Session";
import { listPortfolios, updateGoals, updateProfile, type Account } from "@/lib/api";
import { naira, wholeNaira } from "@/lib/format";

/** Highest asset risk (of 10) used for each quiz result, as on the Invest screen. */
const RISK_LIMIT: Record<string, number> = { CONSERVATIVE: 4, MODERATE: 7, GROWTH: 10 };
const EXPERIENCE: { value: Account["experience"]; label: string }[] = [
  { value: "BEGINNER", label: "Beginner" },
  { value: "INTERMEDIATE", label: "Some experience" },
  { value: "EXPERIENCED", label: "Experienced" },
];

const initials = (name: string) =>
  name
    .split(/\s+/)
    .filter(Boolean)
    .slice(0, 2)
    .map((w) => w[0]!.toUpperCase())
    .join("");

const months = (n: number) => (n % 12 === 0 && n >= 12 ? `${n / 12} ${n === 12 ? "year" : "years"}` : `${n} ${n === 1 ? "month" : "months"}`);

export default function ProfilePage() {
  const { account, setAccount, signOut } = useSession();
  const [invested, setInvested] = useState<number | null>(null);
  const [editing, setEditing] = useState(false);
  const [goal, setGoal] = useState("");
  const [target, setTarget] = useState("");
  const [budget, setBudget] = useState("");
  const [horizon, setHorizon] = useState("");
  const [name, setName] = useState("");
  const [experience, setExperience] = useState<Account["experience"]>("BEGINNER");
  const [busy, setBusy] = useState<"goal" | "profile" | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [saved, setSaved] = useState<string | null>(null);

  useEffect(() => {
    listPortfolios()
      .then((ps) => setInvested(ps.reduce((s, p) => s + p.value, 0)))
      .catch(() => setInvested(0));
  }, []);

  useEffect(() => {
    if (!account) return;
    setName(account.name);
    setExperience(account.experience);
  }, [account]);

  if (!account || invested === null) return <div className="k-dash" aria-busy="true" />;

  const hasGoal = account.targetAmount > 0;
  const percent = hasGoal ? Math.min(100, Math.round((invested / account.targetAmount) * 100)) : 0;
  const risk = account.riskProfile;

  function startEdit() {
    setGoal(account!.goal);
    setTarget(hasGoal ? String(account!.targetAmount) : "");
    setBudget(account!.budget > 0 ? String(account!.budget) : "");
    setHorizon(String(account!.horizonMonths));
    setError(null);
    setSaved(null);
    setEditing(true);
  }

  async function saveGoal(e: React.FormEvent) {
    e.preventDefault();
    setError(null);
    const t = Number(target);
    const b = Number(budget);
    const h = Number(horizon);
    if (!goal.trim()) return setError("Give your goal a name.");
    if (!(t > 0)) return setError("Enter a target amount above zero.");
    if (!(b > 0)) return setError("Enter how much you plan to invest, above zero.");
    if (!Number.isInteger(h) || h < 1 || h > 600) return setError("Enter the number of months, from 1 to 600.");
    setBusy("goal");
    try {
      setAccount(await updateGoals({ goal: goal.trim(), targetAmount: t, budget: b, horizonMonths: h }));
      setEditing(false);
      setSaved("Goal saved.");
    } catch (err) {
      setError(err instanceof Error ? err.message : "Could not save your goal.");
    } finally {
      setBusy(null);
    }
  }

  async function saveProfile(e: React.FormEvent) {
    e.preventDefault();
    setError(null);
    if (!name.trim()) return setError("Enter your name.");
    setBusy("profile");
    try {
      setAccount(await updateProfile(name.trim(), experience, account!.currency));
      setSaved("Profile saved.");
    } catch (err) {
      setError(err instanceof Error ? err.message : "Could not save your profile.");
    } finally {
      setBusy(null);
    }
  }

  return (
    <div className="k-dash k-profile">
      <section aria-label="Account identity" className="k-card dark k-identity">
        <div className="k-row">
          <div className="k-row left">
            <span className="k-avatar big" aria-hidden="true">
              {initials(account.name)}
            </span>
            <div>
              <h2>{account.name}</h2>
              <p className="k-label">{account.email}</p>
            </div>
          </div>
          <div className="k-mascot-box">
            <Mascot variant="smile" />
          </div>
        </div>
        <div className="k-identity-risk k-phone k-riskrow">
          <div>
            <span className="k-label">Risk profile</span>
            <p className="k-title">{risk ? labelCase(risk) : "Not set"}</p>
          </div>
          <Link href="/invest?tab=build&retake=1" className="k-btn light small">
            {risk ? "Retake quiz" : "Take quiz"}
          </Link>
        </div>
        <div className="k-identity-risk k-desk">
          <div className="k-row">
            <span className="k-label">Risk profile</span>
            <span className="k-chip lime">{risk ? labelCase(risk) : "Not set"}</span>
          </div>
          <p className="k-label">{risk ? `Suggestions use assets up to risk ${RISK_LIMIT[risk] ?? 10} of 10.` : "Take the quiz to tune your asset mix."}</p>
          <Link href="/invest?tab=build&retake=1" className="k-btn light wide">
            {risk ? "Retake risk quiz" : "Take risk quiz"}
          </Link>
        </div>
        <button type="button" className="k-signout k-desk" onClick={signOut}>
          <span>Sign out of Kernel</span>
          <Icon name="logout" size={18} />
        </button>
      </section>

      <div className="k-profile-side">
        <section aria-label="Investment goal" className={`k-card k-goal${editing ? "" : " k-flat"}`}>
          <div className="k-row">
            <div className="k-row left">
              <h2>Your goal</h2>
              {hasGoal && invested > 0 && <span className="k-chip sage">Kern is cheering you on</span>}
            </div>
            {!editing && (
              <button type="button" className="k-btn dark small" onClick={startEdit}>
                {hasGoal ? "Edit goal" : "Set a goal"}
              </button>
            )}
          </div>

          {editing ? (
            <form onSubmit={saveGoal} className="k-goalform">
              <label>
                <span className="k-label">What are you saving for?</span>
                <input maxLength={200} value={goal} onChange={(e) => setGoal(e.target.value)} />
              </label>
              <div className="k-two">
                <label>
                  <span className="k-label">Target amount (₦)</span>
                  <input type="number" min="1" step="1" inputMode="decimal" value={target} onChange={(e) => setTarget(e.target.value)} />
                </label>
                <label>
                  <span className="k-label">Amount you plan to invest (₦)</span>
                  <input type="number" min="1" step="1" inputMode="decimal" value={budget} onChange={(e) => setBudget(e.target.value)} />
                </label>
              </div>
              <label>
                <span className="k-label">Time you have, in months</span>
                <input type="number" min="1" max="600" step="1" value={horizon} onChange={(e) => setHorizon(e.target.value)} />
              </label>
              {error && busy !== "profile" && (
                <p role="alert" className="k-error banner">
                  {error}
                </p>
              )}
              <div className="k-row left">
                <button type="submit" className="k-btn dark" disabled={busy === "goal"}>
                  {busy === "goal" ? "Saving" : "Save goal"}
                </button>
                <button type="button" className="k-quiet" onClick={() => setEditing(false)}>
                  Cancel
                </button>
              </div>
            </form>
          ) : hasGoal ? (
            <div className="k-goalbox">
              <div className="k-row">
                <p className="k-title">{account.goal}</p>
                <span className="k-chip sage">{percent}%</span>
              </div>
              <div className="k-meter light big" role="progressbar" aria-valuemin={0} aria-valuemax={100} aria-valuenow={percent} aria-label="Progress towards your goal">
                <div style={{ width: `${percent}%` }} />
              </div>
              <p className="k-label">
                {wholeNaira(invested)} of {wholeNaira(account.targetAmount)} target
              </p>
              <p className="k-sub">
                Planning to invest {naira(account.budget).replace(".00", "")} over {months(account.horizonMonths)}. Progress counts the current value of all your portfolios.
              </p>
            </div>
          ) : (
            <p className="k-sub body">You have not set a goal yet. Say what you are saving for and how much, and Kernel shows your progress here.</p>
          )}
          {saved && !editing && (
            <p role="status" className="k-success">
              {saved}
            </p>
          )}
        </section>

        <section aria-label="About you" className="k-card k-goal">
          <h2>About you</h2>
          <form onSubmit={saveProfile} className="k-goalform">
            <label>
              <span className="k-label">Name</span>
              <input maxLength={100} value={name} onChange={(e) => setName(e.target.value)} />
            </label>
            <label>
              <span className="k-label">Investing experience</span>
              <select value={experience} onChange={(e) => setExperience(e.target.value as Account["experience"])}>
                {EXPERIENCE.map((x) => (
                  <option key={x.value} value={x.value}>
                    {x.label}
                  </option>
                ))}
              </select>
            </label>
            {error && busy !== "goal" && !editing && (
              <p role="alert" className="k-error banner">
                {error}
              </p>
            )}
            <div className="k-row left">
              <button type="submit" className="k-btn dark" disabled={busy === "profile"}>
                {busy === "profile" ? "Saving" : "Save profile"}
              </button>
            </div>
          </form>
        </section>
      </div>

      <button type="button" className="k-card k-signcard k-phone" onClick={signOut}>
        <span>Sign out</span>
        <Icon name="logout" size={18} />
      </button>
    </div>
  );
}
