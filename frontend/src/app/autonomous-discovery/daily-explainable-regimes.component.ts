import {
  ChangeDetectionStrategy,
  ChangeDetectorRef,
  Component,
  OnInit
} from '@angular/core';
import { CommonModule } from '@angular/common';
import {
  DailyDiscoveryDirection,
  DailyLookbackDays
} from '../services/discovery/daily-bulk-discovery.api';
import {
  DailyEngineeringGate,
  DailyExplainableRegimeCard,
  DailySymbolIntelligence,
  DailySwingIntelligenceApi
} from '../services/discovery/daily-swing-intelligence.api';

/** Phase 225A — daily explainable regimes with exact engineering gates. */
@Component({
  selector: 'app-daily-explainable-regimes',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './daily-explainable-regimes.component.html',
  styleUrl: './daily-explainable-regimes.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class DailyExplainableRegimesComponent implements OnInit {
  direction: DailyDiscoveryDirection = 'bullish';

  lookbackDays: DailyLookbackDays = 252;
  readonly lookbackOptions: DailyLookbackDays[] = [30, 90, 252];
  regimes: DailyExplainableRegimeCard[] = [];
  sampleCount = 0;
  loading = false;
  error: string | null = null;
  symbolQuery = '';
  symbolIntel: DailySymbolIntelligence | null = null;
  symbolLoading = false;
  symbolError: string | null = null;

  constructor(
    private api: DailySwingIntelligenceApi,
    private cdr: ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    void this.load(false);
  }

  setLookback(d: DailyLookbackDays): void {
    this.lookbackDays = d;
    void this.load(false);
  }

  refresh(): void {
    void this.load(true);
  }

  setDirection(d: DailyDiscoveryDirection): void {
    this.direction = d;
    void this.load(false);
  }

  formatGate(g: DailyEngineeringGate): string {
    const mark = g.passed ? '✓' : '✗';
    return `${g.label}: ${g.actual} ${g.operator} ${g.threshold} ${mark}`;
  }

  formatPct(v: number): string {
    return `${v.toFixed(0)}%`;
  }

  onSymbolInput(ev: Event): void {
    this.symbolQuery = (ev.target as HTMLInputElement).value.toUpperCase();
  }

  lookupSymbol(): void {
    const sym = this.symbolQuery.trim();
    if (!sym) return;
    void this.loadSymbol(sym);
  }

  private async loadSymbol(sym: string): Promise<void> {
    this.symbolLoading = true;
    this.symbolError = null;
    this.symbolIntel = null;
    this.cdr.markForCheck();
    try {
      this.symbolIntel = await this.api.symbol(sym);
    } catch (e) {
      this.symbolError = e instanceof Error ? e.message : 'Symbol lookup failed';
    } finally {
      this.symbolLoading = false;
      this.cdr.markForCheck();
    }
  }

  private async load(refresh: boolean): Promise<void> {
    this.loading = true;
    this.error = null;
    this.cdr.markForCheck();
    try {
      const r = await this.api.explainable(this.lookbackDays, this.direction, refresh);
      this.regimes = r.regimes;
      this.sampleCount = r.sampleCount;
      if (r.sampleCount < 10) {
        this.error = 'Low sample — hydrate daily candles and restart backend.';
      }
    } catch (e) {
      this.error = e instanceof Error ? e.message : 'Failed to load daily explainable regimes';
    } finally {
      this.loading = false;
      this.cdr.markForCheck();
    }
  }
}
