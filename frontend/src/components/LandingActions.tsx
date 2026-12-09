"use client";

import Link from "next/link";
import { useSession } from "./Session";

/** The header buttons: sign in and get started for visitors, one way back in for members. */
export function LandingActions() {
  const { account } = useSession();
  if (account === undefined) return <div className="k-land-actions" aria-hidden="true" />;
  if (account) {
    return (
      <div className="k-land-actions">
        <Link href="/dashboard" className="k-land-btn dark">
          Open dashboard
        </Link>
      </div>
    );
  }
  return (
    <div className="k-land-actions">
      <Link href="/sign-in" className="k-land-btn light">
        Sign in
      </Link>
      <Link href="/sign-in?mode=register" className="k-land-btn dark">
        Get started
      </Link>
    </div>
  );
}
