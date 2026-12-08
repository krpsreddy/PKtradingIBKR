import { Component, OnDestroy, OnInit } from '@angular/core';
import { RouterLink } from '@angular/router';
import { DecimalPipe, NgClass } from '@angular/common';
import { interval, startWith, Subject, switchMap, takeUntil } from 'rxjs';
import { StrategyApiService, StrategyCatalog } from '../services/strategy-api.service';

/** Strategy selector plus the PKJ-025 daily panel (signals, orders, positions, exits, P&L, exposure). */
@Component({
  selector: 'app-strategy-console',
  standalone: true,
  imports: [RouterLink, DecimalPipe, NgClass],
  templateUrl: './strategy-console.component.html',
  styleUrl: './strategy-console.component.scss',
})
export class StrategyConsoleComponent implements OnInit, OnDestroy {
  catalog: StrategyCatalog | null = null;
  viewing: string | null = null;
  dash: any = null;
  error: string | null = null;
  busy = false;
  private readonly destroy$ = new Subject<void>();

  constructor(private api: StrategyApiService) {}

  ngOnInit(): void {
    interval(30000)
      .pipe(startWith(0), switchMap(() => this.api.catalog()), takeUntil(this.destroy$))
      .subscribe({
        next: (c) => {
          this.catalog = c;
          this.load(this.viewing ?? c.activeStrategyId);
        },
        error: (e) => (this.error = `Could not load strategies: ${e?.message ?? e}`),
      });
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }

  get active() {
    return this.catalog?.strategies.find((s) => s.id === this.catalog?.activeStrategyId) ?? null;
  }

  load(id: string): void {
    this.viewing = id;
    this.api.dashboard(id).subscribe({
      next: (d) => {
        this.dash = d;
        this.error = null;
      },
      error: (e) => (this.error = `Could not load ${id}: ${e?.message ?? e}`),
    });
  }

  activate(id: string): void {
    this.busy = true;
    this.api.select(id).subscribe({
      next: () => {
        this.busy = false;
        this.api.catalog().subscribe((c) => {
          this.catalog = c;
          this.load(id);
        });
      },
      error: (e) => {
        this.busy = false;
        this.error = `Could not switch strategy: ${e?.error?.error ?? e?.message ?? e}`;
      },
    });
  }

  tone(v: number | null | undefined): string {
    return v == null || v === 0 ? 'muted' : v > 0 ? 'pos' : 'neg';
  }
}