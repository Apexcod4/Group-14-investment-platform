"use client";

import Link from "next/link";
import { useSession } from "./Session";

export function AccountNav() {
  const { account, signOut } = useSession();
  if (account === undefined) return null;
  if (account === null) return <Link href="/sign-in">Sign in</Link>;
  return (
    <>
      <span className="muted">{account.name}</span>
      <button type="button" className="ghost" onClick={signOut}>
        Sign out
      </button>
    </>
  );
}
