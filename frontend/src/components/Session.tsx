"use client";

import { createContext, useCallback, useContext, useEffect, useState } from "react";
import { getMe, logout as apiLogout, resetCsrf, type Account } from "@/lib/api";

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
    setAccountState(a);
  }, []);

  const signOut = useCallback(async () => {
    try {
      await apiLogout();
    } finally {
      setAccountState(null);
    }
  }, []);

  return <SessionContext.Provider value={{ account, setAccount, signOut }}>{children}</SessionContext.Provider>;
}
