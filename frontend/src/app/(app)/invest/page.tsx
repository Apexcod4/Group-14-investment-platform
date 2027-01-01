"use client";

import Link from "next/link";
import { Suspense } from "react";
import { useSearchParams } from "next/navigation";
import { BuildForMe } from "@/components/app/BuildForMe";
import { InvestmentList } from "@/components/app/InvestmentList";
import { QuickOrder } from "@/components/app/QuickOrder";
import { Term } from "@/components/app/Term";

export default function InvestPage() {
  return (
    <Suspense fallback={<div className="k-dash" aria-busy="true" />}>
      <Invest />
    </Suspense>
  );
}

/**
 * Three views, all read from the address so the browser's Back button moves between them:
 * /invest is the list, /invest?symbol=MTNN is an order for one asset, /invest?tab=build is Kernel's suggested mix.
 */
function Invest() {
  const params = useSearchParams();
  const symbol = params.get("symbol")?.toUpperCase() ?? null;
  const build = params.get("tab") === "build";
  const ordering = symbol !== null && !build;

  return (
    <div className="k-dash">
      {ordering ? (
        <Link href="/invest" className="k-link">
          Back to all investments
        </Link>
      ) : (
        <div className="k-tabbar">
          <nav className="k-seg" aria-label="How to invest" aria-describedby="invest-which">
            <Link href="/invest" aria-current={!build ? "page" : undefined} className={!build ? "on" : ""}>
              Pick an investment
            </Link>
            <Link href="/invest?tab=build" aria-current={build ? "page" : undefined} className={build ? "on" : ""}>
              Let Kernel build it
            </Link>
          </nav>
          {/* Which tab is for me: one line, so a first-timer doesn't have to guess. */}
          <p id="invest-which" className="k-tabhint">
            <span className={!build ? "on" : ""}>
              <strong>Pick an investment</strong> if you already know what you want.
            </span>{" "}
            <span className={build ? "on" : ""}>
              <strong>Let Kernel build it</strong> for a ready-made mix that matches your <Term k="risk-profile">risk profile</Term>.
            </span>
          </p>
        </div>
      )}
      <InvestmentList active={!build && !ordering} />
      {ordering && <QuickOrder key={symbol} initialSymbol={symbol} />}
      {build && <BuildForMe startRetaking={params.get("retake") === "1"} />}
    </div>
  );
}
