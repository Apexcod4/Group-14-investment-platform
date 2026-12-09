import Link from "next/link";
import { AccountNav } from "@/components/AccountNav";

/** The public pages: a plain top bar, for visitors who have not signed in. */
export default function SiteLayout({ children }: { children: React.ReactNode }) {
  return (
    <>
      <header className="bar">
        <Link href="/" className="wordmark">
          Kernel
        </Link>
        <nav aria-label="Main">
          <Link href="/">Assets</Link>
          <AccountNav />
        </nav>
      </header>
      <main>{children}</main>
      <footer>Simulated trading only. Nothing here is investment advice.</footer>
    </>
  );
}
