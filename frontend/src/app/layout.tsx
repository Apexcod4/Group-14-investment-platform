import type { Metadata, Viewport } from "next";
import "@fontsource-variable/bricolage-grotesque";
import "@fontsource-variable/instrument-sans";
import "@fontsource-variable/space-grotesk";
import "@fontsource-variable/plus-jakarta-sans";
import "./globals.css";
import { SessionProvider } from "@/components/Session";

export const metadata: Metadata = {
  title: "Kernel",
  description: "Tell Kernel what you can invest. It builds the portfolio and keeps it going.",
};

export const viewport: Viewport = {
  themeColor: "#111312",
};

export default function RootLayout({ children }: { children: React.ReactNode }) {
  return (
    <html lang="en">
      <body>
        <SessionProvider>{children}</SessionProvider>
      </body>
    </html>
  );
}
