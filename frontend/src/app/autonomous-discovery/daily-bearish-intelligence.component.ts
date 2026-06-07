import { ChangeDetectionStrategy, ChangeDetectorRef, Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { DailyLookbackDays } from '../services/discovery/daily-bulk-discovery.api';
import {
  DailyEngineeringGate,
  DailyRegimeIntelligenceCard,
  DailySwingIntelligenceApi
} from '../services/discovery/daily-swing-intelligence.api';

/** Phase 225C — daily bearish regime intelligence (expanded families). */
@Component({
  selector: 'app-daily-bearish-intelligence',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './daily-intelligence-panel.component.html',
  styleUrl: './daily-intelligence-panel.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class DailyBearishIntelligenceComponent implements OnInit {
  readonly title = 'Daily Bearish Intelligence';
  readonly subtitle = 'FAILED_TREND · ROLL_OVER · DISTRIBUTION · EXHAUSTION · CLIMAX_TOP · LATE_STAGE_FAILURE';
  lookbackDays: DailyLookbackDays = 252;
  readonly lookbackOptions: DailyLookbackDays[] = [30, 90, 252];
  regimes: DailyRegimeIntelligenceCard[] = [];
  sampleCount = 0;
  loading = false;
  error: string | null = null;

  constructor(
    private api: DailySwingIntelligenceApi,
    private cdr: ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    void this.load();
  }

  setLookback(d: DailyLookbackDays): void {
    this.lookbackDays = d;
    void this.load();
  }

  formatGate(g: DailyEngineeringGate): string {
    const mark = g.passed ? '✓' : '✗';
    return `${g.label}: ${g.actual} ${g.operator} ${g.threshold} ${mark}`;
  }

  formatPct(v: number): string {
    return `${v.toFixed(0)}%`;
  }

  private async load(): Promise<void> {
    this.loading = true;
    this.error = null;
    this.cdr.markForCheck();
    try {
      const r = await this.api.bearishIntelligence(this.lookbackDays);
      this.regimes = r.regimes;
      this.sampleCount = r.sampleCount;
    } catch (e) {
      this.error = e instanceof Error ? e.message : 'Failed to load daily bearish intelligence';
    } finally {
      this.loading = false;
      this.cdr.markForCheck();
    }
  }
}
