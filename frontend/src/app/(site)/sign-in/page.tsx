"use client";

import { useRouter } from "next/navigation";
import { useState } from "react";
import { useSession } from "@/components/Session";
import { login, register } from "@/lib/api";

export default function SignInPage() {
  const router = useRouter();
  const { setAccount } = useSession();
  const [mode, setMode] = useState<"sign-in" | "register">("sign-in");
  const [name, setName] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  async function onSubmit(e: React.FormEvent) {
    e.preventDefault();
    setError(null);
    setBusy(true);
    try {
      const account = mode === "register" ? await register(name, email, password) : await login(email, password);
      setAccount(account);
      router.push("/dashboard");
    } catch (err) {
      setError(err instanceof Error ? err.message : "Couldn't sign you in.");
    } finally {
      setBusy(false);
    }
  }

  const registering = mode === "register";

  return (
    <>
      <h1>{registering ? "Create your account" : "Sign in"}</h1>
      <p className="lede">
        {registering ? "Your wallet and auto-invest plans are tied to this account." : "Sign in to see your wallet and plans."}
      </p>

      <form onSubmit={onSubmit} className="form narrow" aria-label={registering ? "Create account" : "Sign in"}>
        {registering && (
          <label>
            Name
            <input autoComplete="name" required value={name} onChange={(e) => setName(e.target.value)} />
          </label>
        )}
        <label>
          Email
          <input type="email" autoComplete="email" required value={email} onChange={(e) => setEmail(e.target.value)} />
        </label>
        <label>
          Password
          <input
            type="password"
            autoComplete={registering ? "new-password" : "current-password"}
            minLength={registering ? 12 : undefined}
            required
            value={password}
            onChange={(e) => setPassword(e.target.value)}
          />
          {registering && <span className="hint">At least 12 characters.</span>}
        </label>

        {error && (
          <p className="notice" role="alert">
            {error}
          </p>
        )}

        <button type="submit" disabled={busy}>
          {busy ? "Please wait…" : registering ? "Create account" : "Sign in"}
        </button>
        <button type="button" className="ghost" onClick={() => { setMode(registering ? "sign-in" : "register"); setError(null); }}>
          {registering ? "I already have an account" : "Create an account"}
        </button>
      </form>
    </>
  );
}
