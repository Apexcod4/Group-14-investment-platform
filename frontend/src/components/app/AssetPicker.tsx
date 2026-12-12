"use client";

import { useEffect, useId, useMemo, useRef, useState } from "react";
import type { Asset } from "@/lib/api";
import { CLASS_LABEL, priceOf } from "@/lib/markets";
import { Icon } from "./Icon";

const GROUPS: { key: Asset["assetClass"]; label: string; short: string }[] = [
  { key: "NG_STOCK", label: "Nigerian stocks", short: "NGX" },
  { key: "US_STOCK", label: "US stocks", short: "US" },
  { key: "ETF", label: "ETFs", short: "ETF" },
  { key: "FIXED_INCOME", label: "Fixed income", short: "Bonds" },
];

/**
 * A searchable asset chooser: a field showing the chosen asset, which opens a panel with a search box,
 * market filters and a grouped list. Arrow keys move through the list, Enter picks, Escape closes.
 */
export function AssetPicker({
  assets,
  value,
  onChange,
  label = "Asset",
}: {
  assets: Asset[];
  value: string;
  onChange: (symbol: string) => void;
  label?: React.ReactNode;
}) {
  const id = useId();
  const [open, setOpen] = useState(false);
  const [query, setQuery] = useState("");
  const [market, setMarket] = useState<Asset["assetClass"] | "ALL">("ALL");
  const [active, setActive] = useState(0);
  const root = useRef<HTMLDivElement>(null);
  const field = useRef<HTMLButtonElement>(null);
  const list = useRef<HTMLUListElement>(null);

  const chosen = assets.find((a) => a.symbol === value);

  const groups = useMemo(() => {
    const q = query.trim().toLowerCase();
    return GROUPS.filter((g) => market === "ALL" || g.key === market)
      .map((g) => ({
        ...g,
        rows: assets.filter(
          (a) => a.assetClass === g.key && (q === "" || a.symbol.toLowerCase().includes(q) || a.name.toLowerCase().includes(q)),
        ),
      }))
      .filter((g) => g.rows.length > 0);
  }, [assets, query, market]);
  const flat = useMemo(() => groups.flatMap((g) => g.rows), [groups]);

  // Opening starts on the current asset; changing the search or filter starts at the top.
  useEffect(() => {
    if (open) setActive(Math.max(0, flat.findIndex((a) => a.symbol === value)));
  }, [open]);
  useEffect(() => setActive(0), [query, market]);

  useEffect(() => {
    list.current?.querySelector<HTMLElement>(`[data-index="${active}"]`)?.scrollIntoView({ block: "nearest" });
  }, [active, open]);

  useEffect(() => {
    if (!open) return;
    const away = (e: MouseEvent) => {
      if (!root.current?.contains(e.target as Node)) close(false);
    };
    document.addEventListener("mousedown", away);
    return () => document.removeEventListener("mousedown", away);
  }, [open]);

  function close(refocus: boolean) {
    setOpen(false);
    setQuery("");
    setMarket("ALL");
    if (refocus) field.current?.focus();
  }

  function pick(a: Asset) {
    onChange(a.symbol);
    close(true);
  }

  function onKey(e: React.KeyboardEvent) {
    if (e.key === "ArrowDown") {
      e.preventDefault();
      setActive((i) => Math.min(flat.length - 1, i + 1));
    } else if (e.key === "ArrowUp") {
      e.preventDefault();
      setActive((i) => Math.max(0, i - 1));
    } else if (e.key === "Enter") {
      e.preventDefault();
      if (flat[active]) pick(flat[active]);
    } else if (e.key === "Escape") {
      e.preventDefault();
      close(true);
    } else if (e.key === "Tab") {
      close(false);
    }
  }

  const optionId = (i: number) => `${id}-opt-${i}`;
  let index = -1;

  return (
    <div className="k-picker" ref={root}>
      <span className="k-label" id={`${id}-label`}>
        {label}
      </span>
      <button
        ref={field}
        type="button"
        className="k-picker-field"
        aria-haspopup="listbox"
        aria-expanded={open}
        aria-labelledby={`${id}-label ${id}-value`}
        onClick={() => (open ? close(false) : setOpen(true))}
      >
        <span className="k-picker-tile" aria-hidden="true">
          {chosen?.symbol.slice(0, 2) ?? "?"}
        </span>
        <span className="k-picker-text" id={`${id}-value`}>
          <strong>{chosen?.symbol ?? "Choose an asset"}</strong>
          {chosen && (
            <small>
              {chosen.name} · {CLASS_LABEL[chosen.assetClass]}
            </small>
          )}
        </span>
        {chosen && <span className="k-picker-price">{priceOf(chosen)}</span>}
        <svg className="k-picker-chev" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
          <path d="m6 9 6 6 6-6" />
        </svg>
      </button>

      {open && (
        <div className="k-picker-pop">
          <div className="k-search">
            <Icon name="search" size={18} />
            <input
              type="search"
              role="combobox"
              aria-label="Search assets"
              aria-expanded="true"
              aria-controls={`${id}-list`}
              aria-activedescendant={flat[active] ? optionId(active) : undefined}
              aria-autocomplete="list"
              placeholder="Search by name or symbol"
              autoFocus
              value={query}
              onChange={(e) => setQuery(e.target.value)}
              onKeyDown={onKey}
            />
          </div>
          <div className="k-picker-tabs" role="group" aria-label="Filter by market">
            {[{ key: "ALL" as const, short: "All" }, ...GROUPS].map((g) => (
              <button key={g.key} type="button" aria-pressed={market === g.key} className={market === g.key ? "on" : ""} onClick={() => setMarket(g.key)}>
                {g.short}
              </button>
            ))}
          </div>
          <ul className="k-picker-list" role="listbox" id={`${id}-list`} aria-label="Assets" ref={list}>
            {groups.map((g) => (
              <li key={g.key} role="presentation">
                <span className="k-picker-group" aria-hidden="true">
                  {g.label}
                </span>
                <ul role="group" aria-label={g.label}>
                  {g.rows.map((a) => {
                    index += 1;
                    const i = index;
                    return (
                      <li
                        key={a.id}
                        id={optionId(i)}
                        data-index={i}
                        role="option"
                        aria-selected={a.symbol === value}
                        className={`${i === active ? "active" : ""} ${a.symbol === value ? "chosen" : ""}`}
                        onMouseEnter={() => setActive(i)}
                        onMouseDown={(e) => e.preventDefault()}
                        onClick={() => pick(a)}
                      >
                        <span className="k-picker-tile" aria-hidden="true">
                          {a.symbol.slice(0, 2)}
                        </span>
                        <span className="k-picker-text">
                          <strong>{a.symbol}</strong>
                          <small>
                            {a.name} · <span className={`k-risk-pill r${a.riskRating}`}>Risk {a.riskRating}/5</span>
                          </small>
                        </span>
                        <span className="k-picker-price">{priceOf(a)}</span>
                      </li>
                    );
                  })}
                </ul>
              </li>
            ))}
          </ul>
          {flat.length === 0 && <p className="k-picker-none">No asset matches &ldquo;{query}&rdquo;.</p>}
        </div>
      )}
    </div>
  );
}
