"use client";

import { useCallback, useEffect, useRef, useState } from "react";
import { SignInRequired } from "./api";
import { currentGeneration, recallPage, rememberPage } from "./snapshots";

/**
 * Loads a page's data and remembers it. The first visit starts with null (show <Loading />); a later visit starts
 * with what the page showed last time and quietly swaps in fresh data.
 *
 * `load` gets the data already on screen, so one failed request can keep its old value (see `settled`).
 */
export function usePageData<T>(key: string, load: (shown: T | null) => Promise<T>) {
  const [data, setData] = useState<T | null>(() => recallPage<T>(key));
  // Refs hold the newest values without causing another render or another fetch.
  const shown = useRef(data);
  const loader = useRef(load);
  loader.current = load;
  const latest = useRef(0);

  const update = useCallback((next: T) => {
    shown.current = next;
    setData(next);
  }, []);

  const refresh = useCallback(async () => {
    const request = ++latest.current;
    const startedIn = currentGeneration();
    const next = await loader.current(shown.current);
    rememberPage(key, next, startedIn);
    // An older, slower answer must not replace a newer one.
    if (request === latest.current) update(next);
  }, [key, update]);

  useEffect(() => {
    void refresh();
  }, [refresh]);

  return { data, refresh, update };
}

/** The new value, or the one already on screen when the request failed. After an expired sign-in, old data is dropped. */
export function settled<T>(result: PromiseSettledResult<T>, shown: T | undefined, empty: T): T {
  if (result.status === "fulfilled") return result.value;
  return result.reason instanceof SignInRequired ? empty : (shown ?? empty);
}
