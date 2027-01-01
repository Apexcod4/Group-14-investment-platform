"use client";

import Link from "next/link";
import { useMemo } from "react";
import type { Plan, WalletTransaction } from "@/lib/api";
import { day, naira, wholeNaira } from "@/lib/format";
import { runsWithin } from "@/lib/plans";
import { describeEntry, newestFirst } from "@/lib/wallet";
import { Masked } from "./Amounts";
import { Term } from "./Term";

export const WALLET_PANEL_ID = "wallet-panel";
const RECENT = 4;

interface Props {
  visible: boolean;
  balance: number;
  plans: Plan[];
  transactions: WalletTransaction[];
}

/** The wallet, opened on the dashboard: what is free to invest, and the latest money in and out. Its amounts follow the page's eye button. */
export function WalletPanel({ visible, balance, plans, transactions }: Props) {
  const due = useMemo(() => {
    const now = Date.now();
    return plans.reduce((s, p) => s + runsWithin(p, 30, now) * p.amount, 0);
  }, [plans]);
  const recent = useMemo(() => newestFirst(transactions).slice(0, RECENT), [transactions]);
  const left = balance - due;

  return (
    <section id={WALLET_PANEL_ID} aria-label="Wallet" className="k-card k-peek">
      <div className="k-row">
        <h2>Your wallet</h2>
        <Link href="/wallet" className="k-link">
          Open full wallet
        </Link>
      </div>

      <dl className="k-peek-sums">
        <div>
          <dt className="k-label">
            <Term k="available-cash" />
          </dt>
          <dd>
            <Masked visible={visible}>{naira(balance)}</Masked>
          </dd>
        </div>
        <div>
          <dt className="k-label">
            <Term k="due-auto-invest">Due for auto-invest</Term>
          </dt>
          <dd>
            <Masked visible={visible}>{naira(due)}</Masked>
          </dd>
        </div>
        <div>
          <dt className="k-label">{left >= 0 ? <Term k="free-to-invest">Free to invest</Term> : <Term k="shortfall">Short by</Term>}</dt>
          <dd className={left >= 0 ? "gain" : "loss"}>
            <Masked visible={visible}>{naira(Math.abs(left))}</Masked>
          </dd>
        </div>
      </dl>

      {recent.length > 0 ? (
        <ul className="k-peek-list" aria-label="Recent wallet activity">
          {recent.map((t) => {
            const d = describeEntry(t);
            const credit = t.type === "CREDIT";
            return (
              <li key={t.id}>
                <span>
                  <strong>{d.title}</strong>
                  <small>
                    {d.method} · {day(t.createdAt.slice(0, 10))}
                  </small>
                </span>
                <strong className={credit ? "gain" : ""}>
                  <Masked visible={visible}>
                    {credit ? "+" : "-"}
                    {wholeNaira(t.amount)}
                  </Masked>
                </strong>
              </li>
            );
          })}
        </ul>
      ) : (
        <p className="k-sub">No activity yet. Top-ups, purchases and auto-invest debits show here.</p>
      )}
    </section>
  );
}
