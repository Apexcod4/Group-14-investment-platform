import "../(app)/app.css";

/** Sign-in has no sidebar or top bar, but uses the same look as the signed-in screens. */
export default function AuthLayout({ children }: { children: React.ReactNode }) {
  return <>{children}</>;
}
