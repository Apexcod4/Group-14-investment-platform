"use client";

import { createContext, useContext, useEffect } from "react";

/** Lets a page put its own title (for example a lesson's name) in the shell's header. */
export const PageTitleContext = createContext<(title: string | null) => void>(() => {});

export function usePageTitle(title: string | null) {
  const set = useContext(PageTitleContext);
  useEffect(() => {
    set(title);
    return () => set(null);
  }, [set, title]);
}
