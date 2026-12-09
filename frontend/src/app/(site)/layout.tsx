import "./landing.css";

/** The public pages. The landing page draws its own header and footer. */
export default function SiteLayout({ children }: { children: React.ReactNode }) {
  return <div className="k-land">{children}</div>;
}
