import { forgetPages } from "./snapshots";

export type Frequency = "WEEKLY" | "MONTHLY";
export type PlanStatus = "ACTIVE" | "PAUSED" | "SUSPENDED" | "COMPLETED" | "CANCELLED";

export interface Asset {
  id: number;
  symbol: string;
  name: string;
  assetClass: "NG_STOCK" | "US_STOCK" | "ETF" | "FIXED_INCOME";
  sector: string;
  exchange: string;
  currency: string;
  lastPrice: number;
  /** Date (yyyy-MM-dd) of lastPrice when it is a real end-of-day close; null for sample values. */
  priceAsOf: string | null;
  dividendYield: number;
  riskRating: number;
}

export interface Plan {
  id: number;
  portfolioId: number;
  amount: number;
  frequency: Frequency;
  nextRun: string;
  status: PlanStatus;
  failedRuns: number;
}

export interface NewPlan {
  portfolioId: number;
  amount: number;
  frequency: Frequency;
  firstRun: string;
}

export interface Account {
  id: number;
  name: string;
  email: string;
  role: "INVESTOR" | "ADMIN";
  currency: string;
  riskProfile: string | null;
  riskScore: number | null;
  experience: "BEGINNER" | "INTERMEDIATE" | "EXPERIENCED";
  /** What the member plans to invest, the goal they are saving towards, and how long they have. */
  budget: number;
  targetAmount: number;
  horizonMonths: number;
  goal: string;
}

/** Thrown for a 401, so pages can ask the member to sign in instead of showing a raw error. */
export class SignInRequired extends Error {}

let csrf: { token: string; headerName: string } | null = null;

async function csrfHeader(): Promise<Record<string, string>> {
  if (!csrf) {
    const res = await fetch("/api/auth/csrf");
    csrf = await res.json();
  }
  return { [csrf!.headerName]: csrf!.token };
}

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  const write = init?.method !== undefined && init.method !== "GET";
  const res = await fetch(path, {
    ...init,
    headers: { "Content-Type": "application/json", ...(write ? await csrfHeader() : {}), ...init?.headers },
  });
  if (res.status === 401 && !path.startsWith("/api/auth/")) throw new SignInRequired("Please sign in to continue.");
  if (!res.ok) {
    let message = `Request failed (${res.status})`;
    try {
      const body = await res.json();
      message = body.message ?? body.error ?? message;
    } catch {
      /* body was not JSON; keep the status message */
    }
    throw new Error(message);
  }
  // A change (a purchase, a top-up) makes remembered pages out of date. Suggestions are sent as a POST but change nothing.
  if (write && !path.startsWith("/api/recommendations")) forgetPages();
  if (res.status === 204) return undefined as T;
  return res.json() as Promise<T>;
}

export const getMe = () => request<Account>("/api/me");

export const register = (name: string, email: string, password: string) =>
  request<Account>("/api/auth/register", { method: "POST", body: JSON.stringify({ name, email, password }) });

export const login = (email: string, password: string) =>
  request<Account>("/api/auth/login", { method: "POST", body: JSON.stringify({ email, password }) });


export async function logout() {
  await request<void>("/api/auth/logout", { method: "POST" });
  csrf = null; // the session id changed, so fetch a fresh token next time
}

/** Clears the cached CSRF token after sign-in or register, since the server issues a new one per session. */
export const resetCsrf = () => {
  csrf = null;
};

export const createPlan = (p: NewPlan) =>
  request<Plan>("/api/plans", { method: "POST", body: JSON.stringify(p) });

export const getPlan = (id: number) => request<Plan>(`/api/plans/${id}`);

export const changePlan = (id: number, action: "pause" | "resume" | "cancel") =>
  request<Plan>(`/api/plans/${id}/${action}`, { method: "POST" });

export interface QuizQuestion {
  text: string;
  options: string[];
}

export interface RecItem {
  symbol: string;
  name: string;
  amount: number;
  units: number;
  risk: number;
}

export interface RecOption {
  name: string;
  total: number;
  riskScore: number;
  riskLevel: string;
  reason: string;
  items: RecItem[];
}

export interface Recommendation {
  amount: number;
  options: RecOption[];
  notice: string;
}

export interface Holding {
  symbol: string;
  name: string;
  currency: string;
  units: number;
  currentPrice: number;
  averageCostNaira: number;
  valueNaira: number;
}

export interface Portfolio {
  id: number;
  name: string;
  invested: number;
  value: number;
  holdings: Holding[];
}

export interface Wallet {
  id: number;
  balance: number;
  currency: string;
}

export const getQuestions = () => request<QuizQuestion[]>("/api/risk/questions");

export const submitRisk = (answers: number[]) =>
  request<Account>("/api/me/risk", { method: "POST", body: JSON.stringify({ answers }) });

export const recommend = (amount: number, riskLimit?: number) =>
  request<Recommendation>("/api/recommendations", { method: "POST", body: JSON.stringify({ amount, riskLimit }) });

/** The landing-page taste of the engine for visitors: one option, its largest holdings, and what was held back. */
export interface GuestPreview {
  amount: number;
  option: string;
  riskLevel: string;
  reason: string;
  items: { symbol: string; name: string; amount: number; sharePercent: number; risk: number }[];
  cashKept: number;
  moreHoldings: number;
  moreOptions: number;
  notice: string;
}

export const GUEST_MIN = 5000;
export const GUEST_MAX = 1000000;

export const previewRecommendation = (amount: number) =>
  request<GuestPreview>("/api/recommendations/preview", { method: "POST", body: JSON.stringify({ amount }) });

export const getWallet = () => request<Wallet>("/api/wallet");

export const createWallet = () => request<Wallet>("/api/wallet/create", { method: "POST" });

export const fundWallet = (amount: number) => request<unknown>(`/api/wallet/fund?amount=${amount}`, { method: "POST" });

/** `ownPick` is true when the member chose the asset, so wallet activity doesn't say Kernel built it. */
export const buyPortfolio = (name: string, items: { symbol: string; amount: number }[], ownPick = false) =>
  request<Portfolio>("/api/portfolios", { method: "POST", body: JSON.stringify({ name, items, ownPick }) });

export const listPortfolios = () => request<Portfolio[]>("/api/portfolios");

export interface AssetChange {
  symbol: string;
  asOf: string;
  previousClose: number;
  close: number;
  changePercent: number;
}

export const listPlans = () => request<Plan[]>("/api/plans");

export const listAssets = () => request<Asset[]>("/api/assets");

export const listAssetChanges = () => request<AssetChange[]>("/api/assets/changes");

export interface Performance {
  invested: number;
  value: number;
  gain: number;
  returnPercent: number;
  status: "PROFIT" | "LOSS" | "NO_GAIN_OR_LOSS";
  largestHolding: string | null;
  concentrationPercent: number;
  concentration: "HIGH" | "MODERATE" | "GOOD";
}

export const getPerformance = (portfolioId: number) => request<Performance>(`/api/portfolios/${portfolioId}/performance`);

export interface WalletTransaction {
  id: number;
  type: "CREDIT" | "DEBIT";
  amount: number;
  reference: string;
  status: string;
  createdAt: string;
}

export const listTransactions = () => request<WalletTransaction[]>("/api/wallet/transactions");

export const getFx = () => request<{ usdNgn: number }>("/api/fx");

export interface PricePoint {
  date: string;
  close: number;
}

export const getHistory = (symbol: string, limit: number) =>
  request<PricePoint[]>(`/api/assets/${encodeURIComponent(symbol)}/history?limit=${limit}`);

export interface Lesson {
  id: number;
  title: string;
  category: string;
  summary: string;
  content: string;
  minutes: number;
}

export const listLessons = () => request<Lesson[]>("/api/lessons");

/** The ids of the lessons this member has finished. */
export const listCompletedLessons = () => request<number[]>("/api/lessons/completed");

export const completeLesson = (id: number) => request<number[]>(`/api/lessons/${id}/complete`, { method: "POST" });

export interface GoalsUpdate {
  budget: number;
  targetAmount: number;
  horizonMonths: number;
  goal: string;
}

export const updateGoals = (g: GoalsUpdate) => request<Account>("/api/me/goals", { method: "PUT", body: JSON.stringify(g) });

export const updateProfile = (name: string, experience: Account["experience"], currency: string) =>
  request<Account>("/api/me/profile", { method: "PUT", body: JSON.stringify({ name, experience, currency }) });
