import { useId } from "react";

/**
 * The Kernel logo: a white K with the gold full stop on a rounded black tile (the same drawing as app/icon.svg).
 * Its accessible name is "Kernel", so a link wrapping it reads as "Kernel".
 */
export function Logo({ size = 40 }: { size?: number }) {
  const clip = useId();
  return (
    <svg className="k-mark" width={size} height={size} viewBox="0 0 64 64" role="img" aria-label="Kernel">
      <defs>
        <clipPath id={clip}>
          <rect x="14" y="17" width="39" height="30" />
        </clipPath>
      </defs>
      <rect width="64" height="64" rx="15" fill="#111312" />
      <g transform="translate(-1.5 0)">
        <g clipPath={`url(#${clip})`} fill="none" stroke="#ffffff">
          <path d="M16.75 17V47" strokeWidth="7.5" />
          <path d="M14 41.3 44 9" strokeWidth="8.5" />
          <path d="M26 29 46 55" strokeWidth="8.5" />
        </g>
        <circle cx="50.5" cy="43" r="4" fill="#f5c52b" />
      </g>
    </svg>
  );
}
