"use client";

import { Suspense, useState } from "react";
import { useSearchParams } from "next/navigation";
import { BuildForMe } from "@/components/app/BuildForMe";
import { QuickOrder } from "@/components/app/QuickOrder";
import { Term } from "@/components/app/Term";

type Tab = "order" | "build";

export default function InvestPage() {
  return (
    <Suspense fallback={<div className="k-dash" aria-busy="true" />}>
      <Invest />
    </Suspense>
  );
}

function Invest() {
  const params = useSearchParams();
  const [tab, setTab] = useState<Tab>(params.get("tab") === "build" ? "build" : "order");

  return (
    <div className="k-dash">
      <div className="k-tabbar">
        <div className="k-seg" role="group" aria-label="How to invest" aria-describedby="invest-which">
          <button type="button" aria-pressed={tab === "order"} className={tab === "order" ? "on" : ""} onClick={() => setTab("order")}>
            Buy one asset
          </button>
          <button type="button" aria-pressed={tab === "build"} className={tab === "build" ? "on" : ""} onClick={() => setTab("build")}>
            Let Kernel build it
          </button>
        </div>
        {/* Which tab is for me: one line, so a first-timer doesn't have to guess. */}
        <p id="invest-which" className="k-tabhint">
          <span className={tab === "order" ? "on" : ""}>
            <strong>Buy one asset</strong> if you already know what you want.
          </span>{" "}
          <span className={tab === "build" ? "on" : ""}>
            <strong>Let Kernel build it</strong> for a ready-made mix that matches your <Term k="risk-profile">risk profile</Term>.
          </span>
        </p>
      </div>
      {tab === "order" ? <QuickOrder initialSymbol={params.get("symbol")?.toUpperCase() ?? null} /> : <BuildForMe startRetaking={params.get("retake") === "1"} />}
    </div>
  );
}
