"use client";

import { Suspense, useState } from "react";
import { useSearchParams } from "next/navigation";
import { BuildForMe } from "@/components/app/BuildForMe";
import { QuickOrder } from "@/components/app/QuickOrder";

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
      <div className="k-seg" role="group" aria-label="How to invest">
        <button type="button" aria-pressed={tab === "order"} className={tab === "order" ? "on" : ""} onClick={() => setTab("order")}>
          Buy one asset
        </button>
        <button type="button" aria-pressed={tab === "build"} className={tab === "build" ? "on" : ""} onClick={() => setTab("build")}>
          Let Kernel build it
        </button>
      </div>
      {tab === "order" ? <QuickOrder initialSymbol={params.get("symbol")?.toUpperCase() ?? null} /> : <BuildForMe startRetaking={params.get("retake") === "1"} />}
    </div>
  );
}
