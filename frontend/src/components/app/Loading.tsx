/** Grey shapes shown the first time a page opens, so it never looks empty or broken while its data arrives. */
export function Loading() {
  return (
    <div className="k-dash k-loading" aria-busy="true">
      <span className="k-sr" role="status">
        Loading
      </span>
      <div className="k-loading-top" aria-hidden="true">
        <div className="dark" />
        <div />
      </div>
      <div className="k-loading-list" aria-hidden="true">
        <div />
        <div />
        <div />
        <div />
      </div>
    </div>
  );
}
