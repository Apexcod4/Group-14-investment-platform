"use client";

import { createContext, useCallback, useContext, useEffect, useState } from "react";
import { getMe, logout as apiLogout, resetCsrf, type Account } from "@/lib/api";
import { forgetPages } from "@/lib/snapshots";

interface SessionValue {
  /** undefined while checking, null when signed out */
  account: Account | null | undefined;
  setAccount: (a: Account | null) => void;
  signOut: () => Promise<void>;
}

const SessionContext = createContext<SessionValue>({ account: undefined, setAccount: () => {}, signOut: async () => {} });

export const useSession = () => useContext(SessionContext);

export function SessionProvider({ children }: { children: React.ReactNode }) {
  const [account, setAccountState] = useState<Account | null | undefined>(undefined);

  useEffect(() => {
    getMe().then(setAccountState, () => setAccountState(null));
  }, []);

  const setAccount = useCallback((a: Account | null) => {
    resetCsrf();
    forgetPages(); // the next person on this browser must never see the last one's pages
    setAccountState(a);
  }, []);

  const signOut = useCallback(async () => {
    try {
      await apiLogout();
    } finally {
      forgetPages();
      setAccountState(null);
    }
  }, []);

  return <SessionContext.Provider value={{ account, setAccount, signOut }}>{children}</SessionContext.Provider>;
}
