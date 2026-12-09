export const naira = (n: number) =>
  new Intl.NumberFormat("en-NG", { style: "currency", currency: "NGN", maximumFractionDigits: 2 }).format(n);

/** Naira with no kobo, for summary figures. */
export const wholeNaira = (n: number) =>
  new Intl.NumberFormat("en-NG", { style: "currency", currency: "NGN", maximumFractionDigits: 0 }).format(n);

export const when = (iso: string) =>
  new Intl.DateTimeFormat("en-NG", { dateStyle: "medium", timeStyle: "short" }).format(new Date(iso));

/** Formats a plain date such as "2026-11-27" without shifting it by the viewer's time zone. */
export const day = (isoDate: string) =>
  new Intl.DateTimeFormat("en-NG", { dateStyle: "medium" }).format(new Date(`${isoDate}T00:00:00`));
