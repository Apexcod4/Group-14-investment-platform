/** Kern, the seed mascot. The portfolio variant holds a small pie chart the wallet variant a wallet the clock variant a clock and the pot variant a seedling. */
export function Mascot({ variant = "smile" }: { variant?: "smile" | "pie" | "wallet" | "clock" | "pot" }) {
  return (
    <svg className="k-mascot" viewBox="0 0 64 64" fill="none" aria-hidden="true">
      <path d="M32 14 C32 9, 34 7, 36 6" stroke="#94c291" strokeWidth="2.5" strokeLinecap="round" />
      <path d="M35 7 C40 4, 46 6, 45 11 C41 13, 36 11, 35 7 Z" fill="#94c291" stroke="#111312" strokeWidth="2" strokeLinejoin="round" />
      <path d="M32 14 C22 14, 17 26, 17 37 C17 48, 23 53, 32 53 C41 53, 47 48, 47 37 C47 26, 42 14, 32 14 Z" fill="#f5c52b" stroke="#111312" strokeWidth="2.5" />
      <path d="M23 24 C21 28, 21 33, 21 36" stroke="#ffffff" strokeOpacity="0.55" strokeWidth="2" strokeLinecap="round" />
      {variant === "pot" ? (
        <>
          <path d="M24 28 L29 30" stroke="#111312" strokeWidth="2" strokeLinecap="round" />
          <path d="M40 28 L35 30" stroke="#111312" strokeWidth="2" strokeLinecap="round" />
          <circle cx="27" cy="33" r="1.8" fill="#111312" />
          <circle cx="37" cy="33" r="1.8" fill="#111312" />
          <path d="M29 38 C30.5 40, 33.5 40, 35 38" stroke="#111312" strokeWidth="2" strokeLinecap="round" />
          <path d="M17 36 C13 38, 12 42, 14 45" stroke="#f5c52b" strokeWidth="3.5" strokeLinecap="round" />
          <path d="M17 36 C13 38, 12 42, 14 45" stroke="#111312" strokeWidth="2" strokeLinecap="round" />
          <path d="M47 36 C51 38, 52 42, 50 45" stroke="#f5c52b" strokeWidth="3.5" strokeLinecap="round" />
          <path d="M47 36 C51 38, 52 42, 50 45" stroke="#111312" strokeWidth="2" strokeLinecap="round" />
          <path d="M46 38 H56 L54 48 H48 Z" fill="#d98a5f" stroke="#111312" strokeWidth="2" strokeLinejoin="round" />
          <path d="M51 38 V31" stroke="#0a7a4b" strokeWidth="2" strokeLinecap="round" />
          <path d="M51 33 C48 30, 46 31, 48 34 Z" fill="#94c291" stroke="#111312" strokeWidth="1.5" />
          <path d="M51 32 C54 29, 57 30, 54 33 Z" fill="#94c291" stroke="#111312" strokeWidth="1.5" />
        </>
      ) : variant === "clock" ? (
        <>
          <circle cx="27" cy="32" r="2" fill="#111312" />
          <circle cx="37" cy="32" r="2" fill="#111312" />
          <path d="M29 37 C30.5 39, 33.5 39, 35 37" stroke="#111312" strokeWidth="2" strokeLinecap="round" />
          <path d="M17 36 C13 38, 12 42, 14 45" stroke="#f5c52b" strokeWidth="3.5" strokeLinecap="round" />
          <path d="M17 36 C13 38, 12 42, 14 45" stroke="#111312" strokeWidth="2" strokeLinecap="round" />
          <path d="M47 36 C51 38, 52 42, 50 45" stroke="#f5c52b" strokeWidth="3.5" strokeLinecap="round" />
          <path d="M47 36 C51 38, 52 42, 50 45" stroke="#111312" strokeWidth="2" strokeLinecap="round" />
          <circle cx="51" cy="25" r="7" fill="#ffffff" stroke="#111312" strokeWidth="2" />
          <path d="M51 21 V25 L54 27" stroke="#111312" strokeWidth="1.8" strokeLinecap="round" />
          <circle cx="54" cy="35" r="2.5" fill="#f5c52b" stroke="#111312" strokeWidth="1.5" />
        </>
      ) : variant === "wallet" ? (
        <>
          <path d="M25 32 C26 30, 28 30, 29 32" stroke="#111312" strokeWidth="2.2" strokeLinecap="round" />
          <path d="M35 32 C36 30, 38 30, 39 32" stroke="#111312" strokeWidth="2.2" strokeLinecap="round" />
          <path d="M29 37 C30.5 39, 33.5 39, 35 37" stroke="#111312" strokeWidth="2" strokeLinecap="round" />
          <circle cx="24" cy="36" r="2" fill="#e57373" fillOpacity="0.65" />
          <circle cx="40" cy="36" r="2" fill="#e57373" fillOpacity="0.65" />
          <path d="M17 36 C13 38, 12 42, 14 45" stroke="#f5c52b" strokeWidth="3.5" strokeLinecap="round" />
          <path d="M17 36 C13 38, 12 42, 14 45" stroke="#111312" strokeWidth="2" strokeLinecap="round" />
          <path d="M47 36 C51 38, 52 42, 50 45" stroke="#f5c52b" strokeWidth="3.5" strokeLinecap="round" />
          <path d="M47 36 C51 38, 52 42, 50 45" stroke="#111312" strokeWidth="2" strokeLinecap="round" />
          <rect x="22" y="40" width="20" height="12" rx="3" fill="#3b82f6" stroke="#111312" strokeWidth="2" />
          <path d="M25 40 V37 H39 V40" fill="#94c291" stroke="#111312" strokeWidth="1.8" />
          <circle cx="38" cy="46" r="1.5" fill="#ffffff" />
        </>
      ) : variant === "pie" ? (
        <>
          <circle cx="27" cy="32" r="2" fill="#111312" />
          <circle cx="37" cy="32" r="2" fill="#111312" />
          <path d="M29 37 C30.5 39, 33.5 39, 35 37" stroke="#111312" strokeWidth="2" strokeLinecap="round" />
          <path d="M17 36 C13 38, 12 42, 14 45" stroke="#f5c52b" strokeWidth="3.5" strokeLinecap="round" />
          <path d="M17 36 C13 38, 12 42, 14 45" stroke="#111312" strokeWidth="2" strokeLinecap="round" />
          <path d="M47 36 C51 38, 52 42, 50 45" stroke="#f5c52b" strokeWidth="3.5" strokeLinecap="round" />
          <path d="M47 36 C51 38, 52 42, 50 45" stroke="#111312" strokeWidth="2" strokeLinecap="round" />
          <circle cx="32" cy="45" r="7" fill="#94c291" stroke="#111312" strokeWidth="2" />
          <path d="M32 45 L32 38 A7 7 0 0 1 39 45 Z" fill="#0a7a4b" stroke="#111312" strokeWidth="1.5" />
        </>
      ) : (
        <>
          <path d="M25 32 C26 30, 28 30, 29 32" stroke="#111312" strokeWidth="2.2" strokeLinecap="round" />
          <path d="M35 32 C36 30, 38 30, 39 32" stroke="#111312" strokeWidth="2.2" strokeLinecap="round" />
          <path d="M29 37 C30.5 39, 33.5 39, 35 37" stroke="#111312" strokeWidth="2" strokeLinecap="round" />
          <circle cx="24" cy="36" r="2" fill="#e57373" fillOpacity="0.65" />
          <circle cx="40" cy="36" r="2" fill="#e57373" fillOpacity="0.65" />
          <path d="M17 34 C12 31, 10 27, 12 24" stroke="#f5c52b" strokeWidth="3.5" strokeLinecap="round" />
          <path d="M17 34 C12 31, 10 27, 12 24" stroke="#111312" strokeWidth="2" strokeLinecap="round" />
          <path d="M47 34 C52 31, 54 27, 52 24" stroke="#f5c52b" strokeWidth="3.5" strokeLinecap="round" />
          <path d="M47 34 C52 31, 54 27, 52 24" stroke="#111312" strokeWidth="2" strokeLinecap="round" />
          <path d="M11 18 V24 M8 21 H14" stroke="#94c291" strokeWidth="2" strokeLinecap="round" />
          <path d="M53 15 V21 M50 18 H56" stroke="#94c291" strokeWidth="2" strokeLinecap="round" />
        </>
      )}
    </svg>
  );
}
