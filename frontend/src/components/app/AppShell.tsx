"use client";

import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { useEffect, useState } from "react";
import { Logo } from "@/components/Logo";
import { useSession } from "@/components/Session";
import { Icon } from "./Icon";
import { PageTitleContext } from "./PageTitle";

const NAV = [
  { href: "/dashboard", label: "Dashboard", icon: "home" },
  { href: "/markets", label: "Markets", icon: "markets" },
  { href: "/invest", label: "Invest", icon: "bolt" },
  { href: "/portfolio", label: "Portfolio", icon: "pie" },
  { href: "/wallet", label: "Wallet", icon: "wallet" },
  { href: "/plans", label: "Auto-invest", icon: "repeat" },
  { href: "/learn", label: "Learn", icon: "book" },
] as const;

// The phone dock shows four places directly and tucks the rest behind "More".
const DOCK = [
  { href: "/dashboard", label: "Home", icon: "home" },
  { href: "/markets", label: "Markets", icon: "markets" },
  { href: "/invest", label: "Invest", icon: "plus" },
  { href: "/portfolio", label: "Portfolio", icon: "pie" },
] as const;
const MORE = [
  { href: "/wallet", label: "Wallet", icon: "wallet" },
  { href: "/plans", label: "Auto-invest", icon: "repeat" },
  { href: "/learn", label: "Learn", icon: "book" },
  { href: "/profile", label: "Profile & goals", icon: "user" },
] as const;

const initials = (name: string) =>
  name
    .split(/\s+/)
    .filter(Boolean)
    .slice(0, 2)
    .map((w) => w[0]!.toUpperCase())
    .join("");

export function AppShell({ children }: { children: React.ReactNode }) {
  const { account, signOut } = useSession();
  const pathname = usePathname();
  const router = useRouter();
  const [more, setMore] = useState(false);
  const [pageTitle, setPageTitle] = useState<string | null>(null);

  useEffect(() => setMore(false), [pathname]);

  useEffect(() => {
    if (account === null) router.replace("/sign-in");
  }, [account, router]);

  if (!account) return <div className="k-app" aria-busy="true" />;

  const detail = pathname.match(/^\/markets\/([^/]+)/);
  // Pages one level down get a back arrow to where they came from.
  const back = pathname === "/wallet/add"
    ? { href: "/wallet", label: "Wallet" }
    : detail
      ? { href: "/markets", label: "Markets" }
      : /^\/learn\/[^/]+/.test(pathname)
        ? { href: "/learn", label: "Learn" }
        : null;
  const title =
    pageTitle ??
    (pathname === "/profile"
      ? "Profile & goals"
      : pathname === "/wallet/add"
      ? "Add money"
      : detail
        ? decodeURIComponent(detail[1]).toUpperCase()
        : NAV.find((n) => pathname.startsWith(n.href))?.label ?? "Kernel");

  return (
    <PageTitleContext.Provider value={setPageTitle}>
    <div className="k-app">
      <aside className="k-side">
        <Link href="/dashboard" className="k-logo k-brand">
          <Logo size={40} />
        </Link>
        <nav aria-label="Primary">
          {NAV.map((n) => {
            const current = pathname.startsWith(n.href);
            return (
              <Link key={n.href} href={n.href} aria-current={current ? "page" : undefined} className={current ? "on" : ""}>
                <Icon name={n.icon} />
                {n.label}
              </Link>
            );
          })}
        </nav>
        {account.riskProfile === null && (
          <div className="k-promo">
            <span className="k-tag">Risk check</span>
            <p className="k-promo-title">Tune your asset mix</p>
            <p>A few quick questions to match your timeline.</p>
            <Link href="/invest?tab=build">Take the risk quiz</Link>
          </div>
        )}
      </aside>

      <div className="k-body">
        <header className="k-top">
          <div className="k-top-title">
            {back && (
              <Link href={back.href} className="k-back" aria-label={`Back to ${back.label}`}>
                <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
                  <path d="M19 12H5M12 19l-7-7 7-7" />
                </svg>
              </Link>
            )}
            {pathname === "/dashboard" && (
              <span className="k-welcome">
                <small>Welcome back</small>
                <strong>{account.name}</strong>
              </span>
            )}
            <h1 className={pathname === "/dashboard" ? "k-desk" : /^\/learn\/[^/]+/.test(pathname) ? "k-lessonh" : ""}>{title}</h1>
            <span className="k-badge" role="status">
              Simulated
            </span>
          </div>
          <div className="k-me">
            <Link href="/profile" className="k-me-link" aria-label="Your profile and goals">
              <span className="k-avatar" aria-hidden="true">
                {initials(account.name)}
              </span>
              <span className="k-me-text">
                <strong>{account.name}</strong>
                <small>{account.riskProfile ? labelCase(account.riskProfile) : "No risk profile yet"}</small>
              </span>
            </Link>
            <button type="button" className="k-quiet" onClick={signOut}>
              Sign out
            </button>
          </div>
        </header>
        <main className="k-content">{children}</main>
        <footer className="k-foot">Simulated trading only. Nothing here is investment advice.</footer>
      </div>

      <nav aria-label="Primary" className="k-dock">
        {more && (
          <div className="k-more" role="menu">
            {MORE.map((n) => (
              <Link key={n.href} href={n.href} role="menuitem" className={pathname.startsWith(n.href) ? "on" : ""}>
                <Icon name={n.icon} size={18} />
                {n.label}
              </Link>
            ))}
            <button type="button" role="menuitem" onClick={signOut}>
              <Icon name="logout" size={18} />
              Sign out
            </button>
          </div>
        )}
        <div className="k-dock-bar">
          {DOCK.map((n) => {
            const current = pathname.startsWith(n.href);
            return (
              <Link key={n.href} href={n.href} aria-label={n.label} aria-current={current ? "page" : undefined} className={current ? "on" : ""}>
                <Icon name={n.icon} size={22} />
              </Link>
            );
          })}
          <button
            type="button"
            aria-label="More"
            aria-expanded={more}
            className={more || MORE.some((n) => pathname.startsWith(n.href)) ? "on" : ""}
            onClick={() => setMore((v) => !v)}
          >
            <Icon name="more" size={22} />
          </button>
        </div>
      </nav>
    </div>
    </PageTitleContext.Provider>
  );
}

export const labelCase = (s: string) => s.charAt(0) + s.slice(1).toLowerCase();
