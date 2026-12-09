"use client";

import { useRouter, useSearchParams } from "next/navigation";
import { Suspense, useEffect, useState } from "react";
import { Mascot } from "@/components/app/Mascot";
import { useSession } from "@/components/Session";
import { login, register } from "@/lib/api";

export default function SignInPage() {
  return (
    <Suspense fallback={<div className="k-app k-auth" aria-busy="true" />}>
      <SignIn />
    </Suspense>
  );
}

function SignIn() {
  const router = useRouter();
  const params = useSearchParams();
  const { account, setAccount } = useSession();
  // The landing page's "Get started" link opens the create-account tab.
  const [mode, setMode] = useState<"sign-in" | "register">(params.get("mode") === "register" ? "register" : "sign-in");
  const [name, setName] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  // Someone who is already signed in has no need for this page.
  useEffect(() => {
    if (account) router.replace("/dashboard");
  }, [account, router]);

  async function onSubmit(e: React.FormEvent) {
    e.preventDefault();
    setError(null);
    setBusy(true);
    try {
      const signedIn = mode === "register" ? await register(name, email, password) : await login(email, password);
      setAccount(signedIn);
      router.push("/dashboard");
    } catch (err) {
      setError(err instanceof Error ? err.message : "Couldn't sign you in.");
    } finally {
      setBusy(false);
    }
  }

  const registering = mode === "register";

  function switchTo(next: "sign-in" | "register") {
    setMode(next);
    setError(null);
  }

  return (
    <div className="k-app k-auth">
      <header className="k-auth-bar">
        <span className="k-brand">
          Kernel<span aria-hidden="true" />
        </span>
        <span className="k-badge">Simulated investing</span>
      </header>

      <main className="k-auth-main">
        <section aria-label="About Kernel" className="k-card dark k-auth-brand">
          <div className="k-auth-top">
            <span className="k-chip lime">Practice naira</span>
            <div className="k-mascot-box">
              <Mascot variant="smile" />
            </div>
          </div>
          <div className="k-auth-copy">
            <h1>Learn investing, risk-free.</h1>
            <p>Practice building a balanced portfolio across NGX stocks, US ETFs and FGN savings bonds with simulated naira.</p>
          </div>
          <div className="k-auth-sample k-desk">
            <span className="k-label">Sample practice portfolio</span>
            <div className="k-row">
              <p className="k-big">₦125,400.00</p>
              <span className="k-chip lime">+7.18%</span>
            </div>
          </div>
        </section>

        <section aria-label="Account access" className="k-card k-auth-form">
          <div className="k-auth-tabs" role="tablist" aria-label="Account access">
            <button type="button" role="tab" aria-selected={!registering} className={!registering ? "on" : ""} onClick={() => switchTo("sign-in")}>
              Sign in
            </button>
            <button type="button" role="tab" aria-selected={registering} className={registering ? "on" : ""} onClick={() => switchTo("register")}>
              Create account
            </button>
          </div>

          <form onSubmit={onSubmit} aria-label={registering ? "Create account" : "Sign in"}>
            {registering && (
              <label>
                <span className="k-label">Name</span>
                <input autoComplete="name" required value={name} onChange={(e) => setName(e.target.value)} />
              </label>
            )}
            <label>
              <span className="k-label">Email address</span>
              <input type="email" autoComplete="email" required value={email} onChange={(e) => setEmail(e.target.value)} />
            </label>
            <label>
              <span className="k-label">Password</span>
              <input
                type="password"
                autoComplete={registering ? "new-password" : "current-password"}
                minLength={registering ? 12 : undefined}
                required
                value={password}
                onChange={(e) => setPassword(e.target.value)}
              />
              {registering && <span className="k-sub">At least 12 characters.</span>}
            </label>

            {error && (
              <p role="alert" className="k-error banner">
                {error}
              </p>
            )}

            <button type="submit" className="k-btn dark wide" disabled={busy}>
              {busy ? "Please wait" : registering ? "Create your Kernel account" : "Sign in to Kernel"}
            </button>
          </form>
        </section>
      </main>

      <footer className="k-auth-foot">Simulated trading only. Nothing here is investment advice.</footer>
    </div>
  );
}
