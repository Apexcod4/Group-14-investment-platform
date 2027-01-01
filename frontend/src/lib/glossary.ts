/**
 * Plain-language meanings for the investing and wallet words used across the app.
 * Shown by <Term> when someone hovers, focuses or taps a word. Keep each one to a sentence or two.
 */
export const GLOSSARY = {
  "portfolio-value": {
    title: "Total portfolio value",
    text: "What everything you own is worth at today's prices. It rises and falls with the market.",
  },
  "available-cash": {
    title: "Wallet cash",
    text: "Practice naira in your wallet that isn't invested yet. Use it to buy assets, or let auto-invest use it.",
  },
  "due-auto-invest": {
    title: "Due for auto-invest",
    text: "What your auto-invest plans will take from your wallet over the next 30 days.",
  },
  "free-to-invest": {
    title: "Free to invest",
    text: "Your cash minus what auto-invest needs soon. You can spend this now without leaving a plan short.",
  },
  shortfall: {
    title: "Short by",
    text: "How much more cash your plans need in the next 30 days. A run the wallet can't cover fails, and a plan is paused after repeated failures.",
  },
  units: {
    title: "Units",
    text: "How many shares of the asset your money buys. You can own part of a share, such as 0.25.",
  },
  fee: {
    title: "Fee",
    text: "What a broker would charge to place the order. Kernel's practice orders are free.",
  },
  "sample-value": {
    title: "Sample value",
    text: "A practice price Kernel uses when there's no real end-of-day close for an asset yet. It doesn't move with the market.",
  },
  close: {
    title: "Last close",
    text: "The price an asset ended at when its market last closed for the day. Kernel uses these when it has them, and never live prices.",
  },
  "since-close": {
    title: "Since last close",
    text: "How much the price moved between the last two daily closes. It needs two days of prices to show.",
  },
  NG_STOCK: {
    title: "NGX stock",
    text: "A share in a Nigerian company traded on the Nigerian Exchange (NGX), such as MTN or Dangote Cement. Priced in naira.",
  },
  US_STOCK: {
    title: "US stock",
    text: "A share in an American company, priced in dollars. Kernel converts your naira at the current exchange rate when you buy.",
  },
  ETF: {
    title: "ETF (exchange-traded fund)",
    text: "One asset that holds many companies at once, so a single buy spreads your money widely.",
  },
  FIXED_INCOME: {
    title: "Bond (fixed income)",
    text: "You lend money to a government or company and earn a fixed yearly rate. Usually steadier than stocks.",
  },
  risk: {
    title: "Risk rating",
    text: "How much the price tends to swing, from 1 (steady) to 5 (bumpy). Higher risk can mean bigger gains and bigger losses.",
  },
  yield: {
    title: "Yield",
    text: "Cash the asset pays out each year, as a share of its price. A 2% yield on ₦10,000 is about ₦200 a year.",
  },
  return: {
    title: "Return",
    text: "How much your investment has gained or lost compared with what you put in, shown as a percentage.",
  },
  invested: {
    title: "Invested",
    text: "The total naira you've put in, before any gains or losses.",
  },
  allocation: {
    title: "Asset allocation",
    text: "How your money is split across kinds of assets. Spreading it out means one bad asset hurts you less.",
  },
  "auto-invest": {
    title: "Auto-invest",
    text: "A plan that buys more of a portfolio on a schedule, weekly or monthly, using cash from your wallet.",
  },
  "risk-profile": {
    title: "Risk profile",
    text: "How much ups and downs suit you, worked out from the risk quiz. Kernel uses it to suggest a mix.",
  },
  fx: {
    title: "Exchange rate",
    text: "How many naira one US dollar costs. It's used to price US assets in naira.",
  },
  "practice-naira": {
    title: "Practice naira",
    text: "Simulated money for learning. Nothing real is spent or earned.",
  },
} as const;

export type TermKey = keyof typeof GLOSSARY;
