"use client";

import { useEffect, useState } from "react";
import { Icon } from "./Icon";

const STORE = "kernel.amounts-visible";

/**
 * Whether the member's own naira amounts are showing. Hidden until they turn it on; the choice is remembered in
 * this browser. Call it once per page and pass the answer down, so one button controls every card.
 */
export function useAmountsVisible() {
  const [visible, setVisible] = useState(false);

  // Read after the first render: the server has no localStorage, so both must start out hidden.
  useEffect(() => {
    try {
      setVisible(localStorage.getItem(STORE) === "1");
    } catch {
      /* storage is blocked: stay hidden */
    }
  }, []);

  function toggle() {
    const next = !visible;
    setVisible(next);
    try {
      localStorage.setItem(STORE, next ? "1" : "0");
    } catch {
      /* storage is blocked: the choice lasts until the page is closed */
    }
  }

  return [visible, toggle] as const;
}

export function EyeButton({ visible, onToggle }: { visible: boolean; onToggle: () => void }) {
  return (
    <button type="button" className="k-eye" aria-label={visible ? "Hide my amounts" : "Show my amounts"} onClick={onToggle}>
      <Icon name={visible ? "eye" : "eyeOff"} size={18} />
    </button>
  );
}

/** An amount, or dots in its place. The real figure is left out of the page while hidden, so screen readers don't read it either. */
export function Masked({ visible, children }: { visible: boolean; children: React.ReactNode }) {
  if (visible) return <>{children}</>;
  return (
    <>
      <span aria-hidden="true">₦••••••</span>
      <span className="k-sr">Hidden</span>
    </>
  );
}
