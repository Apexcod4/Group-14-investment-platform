"use client";

import { useEffect, useRef } from "react";

/**
 * A modal question with two answers, built on the browser's <dialog>, so focus stays inside it
 * and Escape counts as "no".
 */
export function ConfirmDialog({
  open,
  title,
  children,
  confirmLabel,
  cancelLabel = "Not now",
  onConfirm,
  onCancel,
}: {
  open: boolean;
  title: string;
  children: React.ReactNode;
  confirmLabel: string;
  cancelLabel?: string;
  onConfirm: () => void;
  onCancel: () => void;
}) {
  const ref = useRef<HTMLDialogElement>(null);

  useEffect(() => {
    const d = ref.current;
    if (!d) return;
    if (open && !d.open) d.showModal();
    if (!open && d.open) d.close();
  }, [open]);

  return (
    <dialog
      ref={ref}
      className="k-dialog"
      aria-labelledby="k-dialog-title"
      onCancel={(e) => {
        e.preventDefault();
        onCancel();
      }}
      onClick={(e) => {
        // A click on the dimmed backdrop lands on the dialog element itself.
        if (e.target === e.currentTarget) onCancel();
      }}
    >
      <div className="k-dialog-body">
        <h2 id="k-dialog-title">{title}</h2>
        <div className="k-dialog-text">{children}</div>
        <div className="k-dialog-actions">
          <button type="button" className="k-btn soft" onClick={onCancel}>
            {cancelLabel}
          </button>
          <button type="button" className="k-btn dark" onClick={onConfirm} autoFocus>
            {confirmLabel}
          </button>
        </div>
      </div>
    </dialog>
  );
}
