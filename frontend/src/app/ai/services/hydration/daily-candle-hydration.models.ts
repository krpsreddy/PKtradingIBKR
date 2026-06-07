export type DailyHydrationStatus = 'NOT_STARTED' | 'LOADING' | 'PARTIAL' | 'READY' | 'FAILED';

export type DailyHydrationJobStatus = 'PENDING' | 'RUNNING' | 'COMPLETED' | 'CANCELLED' | 'FAILED';

export interface DailyHydrationRow {
  symbol: string;
  candleCount: number;
  targetDays: number;
  historyLabel: string;
  historyComplete: boolean;
  dailyHistoryReady: boolean;
  status: DailyHydrationStatus;
  statusDetail: string | null;
  source: string | null;
  lastError: string | null;
}

export interface DailyHydrationJob {
  jobId: string;
  status: DailyHydrationJobStatus;
  totalSymbols: number;
  completedSymbols: number;
  failedSymbols: number;
  startedAt: string | null;
  completedAt: string | null;
  currentSymbol: string | null;
  currentSymbolCandleCount: number;
  targetTradingDays: number;
  progressPct: number;
  remainingSymbols: number;
  cancelRequested: boolean;
  lastError: string | null;
}

export interface DailyHydrationStatusResponse {
  enabled: boolean;
  targetTradingDays: number;
  discoveryReadyMinCandles: number;
  watchlistSize: number;
  symbolsReady: number;
  loadingSymbol: string | null;
  hydrationInProgress: boolean;
  lastRefreshAt: string | null;
  activeJob: DailyHydrationJob | null;
  rows: DailyHydrationRow[];
}

export interface DailyHydrationLoadResult {
  symbol: string;
  accepted: boolean;
  message: string;
  candleCount: number;
  status: DailyHydrationStatus;
}

export interface DailyBulkStartResult {
  started: boolean;
  message: string;
  jobId: string | null;
}

export interface DailyBulkCancelResult {
  cancelled: boolean;
  message: string;
}

export interface DailyDiscoveryReadiness {
  symbolsReady: number;
  symbolsPending: number;
  totalSymbols: number;
  readyPct: number;
  minCandlesRequired: number;
}
