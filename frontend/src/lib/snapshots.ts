/**
 * The last data each page showed, kept in memory only. A page you come back to can show this at once while it
 * fetches fresh data. It is gone after a reload, and is cleared on sign-in, sign-out and every change to an account.
 */
const pages = new Map<string, unknown>();
let generation = 0;

/** Goes up each time everything is forgotten, so an answer that was already on its way is not saved afterwards. */
export const currentGeneration = () => generation;

export const recallPage = <T>(key: string) => (pages.get(key) as T | undefined) ?? null;

export function rememberPage(key: string, data: unknown, startedIn: number) {
  if (startedIn === generation) pages.set(key, data);
}

export function forgetPages() {
  pages.clear();
  generation++;
}
