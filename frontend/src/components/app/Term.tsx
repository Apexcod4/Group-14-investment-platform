"use client";

import { useEffect, useId, useRef, useState } from "react";
import { GLOSSARY, type TermKey } from "@/lib/glossary";

const TIP_WIDTH = 272;

/**
 * A word with a plain-language meaning attached. The word gets a dotted underline and a small ⓘ;
 * hovering, focusing or tapping it shows the meaning from the glossary. Escape or a tap elsewhere closes it.
 */
export function Term({ k, children }: { k: TermKey; children?: React.ReactNode }) {
  const id = useId();
  const root = useRef<HTMLSpanElement>(null);
  const [pinned, setPinned] = useState(false);
  const [place, setPlace] = useState<{ dx: number; up: boolean }>({ dx: 0, up: false });
  const entry = GLOSSARY[k];

  // Keep the tip on screen: shift it sideways near the edges, and open it upwards near the bottom.
  function measure() {
    const r = root.current?.getBoundingClientRect();
    if (!r) return;
    const width = Math.min(TIP_WIDTH, window.innerWidth - 16);
    const left = Math.min(Math.max(8, r.left), window.innerWidth - width - 8);
    setPlace({ dx: left - r.left, up: r.bottom + 150 > window.innerHeight && r.top > 160 });
  }

  useEffect(() => {
    if (!pinned) return;
    const away = (e: PointerEvent) => {
      if (!root.current?.contains(e.target as Node)) setPinned(false);
    };
    document.addEventListener("pointerdown", away);
    return () => document.removeEventListener("pointerdown", away);
  }, [pinned]);

  return (
    <span
      ref={root}
      className={`k-term ${pinned ? "open" : ""} ${place.up ? "up" : ""}`}
      style={{ "--dx": `${place.dx}px` } as React.CSSProperties}
      onPointerEnter={measure}
    >
      <button
        type="button"
        className="k-term-btn"
        aria-describedby={id}
        aria-expanded={pinned}
        onFocus={measure}
        onClick={() => {
          measure();
          setPinned((p) => !p);
        }}
        onKeyDown={(e) => {
          if (e.key === "Escape") {
            setPinned(false);
            e.currentTarget.blur();
          }
        }}
      >
        {children ?? entry.title}
        <svg className="k-term-i" width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" aria-hidden="true">
          <circle cx="12" cy="12" r="9.5" />
          <path d="M12 11v6M12 7.5v.01" />
        </svg>
      </button>
      <span role="tooltip" id={id} className="k-term-tip">
        <strong>{entry.title}</strong>
        {entry.text}
      </span>
    </span>
  );
}
