/** Shown where a price change can't be worked out yet: a quiet dash, with the reason for screen readers and on hover. */
export function NoHistory() {
  return (
    <span className="k-nohist" title="Needs two days of closing prices">
      <span aria-hidden="true">—</span>
      <span className="k-sr">Not enough price history yet</span>
    </span>
  );
}
