import { Injectable } from '@angular/core';
import { BehaviorSubject } from 'rxjs';
import { DailyCandleHydrationApi } from './daily-candle-hydration.api';
import {
  DailyBulkStartResult,
  DailyDiscoveryReadiness,
  DailyHydrationJob,
  DailyHydrationRow,
  DailyHydrationStatusResponse
} from './daily-candle-hydration.models';

export function dailyHydrationStatusLabel(status: string): string {
  switch (status) {
    case 'READY': return 'Ready';
    case 'LOADING': return 'Loading';
    case 'PARTIAL': return 'Partial';
    case 'FAILED': return 'Failed';
    default: return 'Not started';
  }
}

@Injectable({ providedIn: 'root' })
export class DailyCandleHydrationService {
  private readonly statusSubject = new BehaviorSubject<DailyHydrationStatusResponse | null>(null);
  private readonly jobSubject = new BehaviorSubject<DailyHydrationJob | null>(null);
  private readonly readinessSubject = new BehaviorSubject<DailyDiscoveryReadiness | null>(null);

  readonly status$ = this.statusSubject.asObservable();
  readonly job$ = this.jobSubject.asObservable();
  readonly readiness$ = this.readinessSubject.asObservable();

  private pollTimer: ReturnType<typeof setInterval> | null = null;

  constructor(private api: DailyCandleHydrationApi) {}

  snapshot(): DailyHydrationStatusResponse | null {
    return this.statusSubject.value;
  }

  jobSnapshot(): DailyHydrationJob | null {
    return this.jobSubject.value;
  }

  readinessSnapshot(): DailyDiscoveryReadiness | null {
    return this.readinessSubject.value;
  }

  async refreshAll(): Promise<void> {
    const status = await this.api.fetchStatus();
    this.statusSubject.next(status);
    let job: DailyHydrationJob | null = null;
    let readiness: DailyDiscoveryReadiness | null = null;
    try {
      [job, readiness] = await Promise.all([this.api.fetchJob(), this.api.fetchReadiness()]);
    } catch {
      // Job/readiness endpoints require Phase 222B backend; status still usable.
    }
    this.jobSubject.next(job);
    this.readinessSubject.next(readiness);
    if (status.hydrationInProgress || this.isJobRunning(job)) {
      this.ensurePolling();
    } else {
      this.stopPolling();
    }
  }

  async refreshStatus(): Promise<DailyHydrationStatusResponse> {
    await this.refreshAll();
    return this.statusSubject.value!;
  }

  async loadSymbol(symbol: string): Promise<void> {
    await this.api.loadSymbol(symbol);
    await this.refreshAll();
    this.ensurePolling();
  }

  async loadSelected(symbols: string[]): Promise<DailyBulkStartResult> {
    const result = await this.api.loadSelected(symbols);
    await this.refreshAll();
    if (result.started) {
      this.ensurePolling();
    }
    return result;
  }

  async loadAll(): Promise<DailyBulkStartResult> {
    const result = await this.api.loadAll();
    await this.refreshAll();
    if (result.started) {
      this.ensurePolling();
    }
    return result;
  }

  async cancelBulk(): Promise<void> {
    await this.api.cancelBulk();
    await this.refreshAll();
  }

  buildLabRows(symbols: string[]): DailyHydrationRow[] {
    const status = this.statusSubject.value;
    if (!status?.rows?.length) {
      return symbols.map(s => ({
        symbol: s.toUpperCase(),
        candleCount: 0,
        targetDays: status?.targetTradingDays ?? 252,
        historyLabel: `0/${status?.targetTradingDays ?? 252} days`,
        historyComplete: false,
        dailyHistoryReady: false,
        status: 'NOT_STARTED' as const,
        statusDetail: null,
        source: null,
        lastError: null
      }));
    }
    const bySym = new Map(status.rows.map(r => [r.symbol, r]));
    return symbols.map(s => {
      const sym = s.toUpperCase();
      return bySym.get(sym) ?? {
        symbol: sym,
        candleCount: 0,
        targetDays: status.targetTradingDays,
        historyLabel: `0/${status.targetTradingDays} days`,
        historyComplete: false,
        dailyHistoryReady: false,
        status: 'NOT_STARTED' as const,
        statusDetail: null,
        source: null,
        lastError: null
      };
    });
  }

  private isJobRunning(job: DailyHydrationJob | null): boolean {
    return job?.status === 'RUNNING' || job?.status === 'PENDING';
  }

  private ensurePolling(): void {
    if (this.pollTimer) return;
    this.pollTimer = setInterval(() => {
      void this.refreshAll();
    }, 2000);
  }

  private stopPolling(): void {
    if (this.pollTimer) {
      clearInterval(this.pollTimer);
      this.pollTimer = null;
    }
  }
}
