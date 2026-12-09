import "./app.css";
import { AppShell } from "@/components/app/AppShell";

/** Everything a signed-in member uses: sidebar, top bar and the page. */
export default function AppLayout({ children }: { children: React.ReactNode }) {
  return <AppShell>{children}</AppShell>;
}
