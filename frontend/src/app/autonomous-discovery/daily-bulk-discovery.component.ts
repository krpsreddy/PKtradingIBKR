import {
  ChangeDetectionStrategy,
  ChangeDetectorRef,
  Component,
  Input,
  OnChanges,
  OnInit,
  SimpleChanges
} from '@angular/core';
import { CommonModule } from '@angular/common';
import {
  DailyBulkDiscoveryApi,
  DailyBulkDiscoveryReport,
  DailyDiscoveryDirection,
  DailyLookbackDays
} from '../services/discovery/daily-bulk-discovery.api';

/** Phase 224 — daily candle autonomous discovery (separate from 5m). */
@Component({
  selector: 'app-daily-bulk-discovery',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './daily-bulk-discovery.component.html',
  styleUrl: './daily-bulk-discovery.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class DailyBulkDiscoveryComponent implements OnInit, OnChanges {
  @Input() direction: DailyDiscoveryDirection = 'bullish';

  report: DailyBulkDiscoveryReport | null = null;
  loading = false;
  error: string | null = null;
  lookbackDays: DailyLookbackDays = 252;
  readonly lookbackOptions: DailyLookbackDays[] = [30, 90, 252];
  get isBearish(): boolean {
    return this.direction === 'bearish';
  }

  get panelTitle(): string {
    return this.isBearish ? 'Daily bearish discovery (1Y)' : 'Daily bullish discovery (1Y)';
  }

  constructor(
    private api: DailyBulkDiscoveryApi,
    private cdr: ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    void this.load(false);
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['direction'] && !changes['direction'].firstChange) {
      void this.load(false);
    }
  }

  setLookback(d: DailyLookbackDays): void {
    this.lookbackDays = d;
    void this.load(false);
  }

  refresh(): void {
    void this.load(true);
  }

  formatPct(v: number): string {
    return `${v.toFixed(0)}%`;
  }

  confidenceClass(score: number): string {
    if (score >= 75) return 'elite';
    if (score >= 55) return 'solid';
    return 'weak';
  }

  private async load(refresh: boolean): Promise<void> {
    this.loading = true;
    this.error = null;
    this.cdr.markForCheck();
    try {
      this.report = await this.api.load(this.lookbackDays, refresh, this.direction);
      if (this.report.meta.sampleCount < 10) {
        this.error =
          `Low sample (${this.report.meta.sampleCount} regime-days). ` +
          'Need ~210+ daily bars per symbol in daily_candle. ' +
          'Restart backend after deploy, then click Refresh daily discovery. ' +
          'Load SPY (and QQQ) via daily hydration if RS leaders look empty.';
      }
    } catch (e: unknown) {
      const http = e as { status?: number; message?: string };
      if (http.status === 404) {
        this.error = 'Daily discovery API not found (404). Rebuild backend JAR and restart port 8180.';
      } else if (http.status === 0) {
        this.error = 'Cannot reach API — check backend on port 8180 and LAN apiUrl.';
      } else {
        this.error = e instanceof Error ? e.message : 'Failed to load daily discovery';
      }
    } finally {
      this.loading = false;
      this.cdr.markForCheck();
    }
  }
}
