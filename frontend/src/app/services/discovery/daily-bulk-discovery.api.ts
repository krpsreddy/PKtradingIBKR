import { HttpClient } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { environment } from '../../../environments/environment';

export type DailyLookbackDays = 30 | 90 | 252;
export type DailyDiscoveryDirection = 'bullish' | 'bearish';

export interface DailyExplainableRegime {
  regime: string;
  direction: string;
  conditions: string[];
  winRate: number;
  avgHoldDays: number;
  sampleCount: number;
  discoveryConfidence: number;
  avgTrendScore: number;
  avgRsVsSpy: number;
  continuationProbability: number;
  expectancyLabel: string;
}

export interface DailyBulkDiscoveryReport {
  meta: {
    lookbackDays: number;
    sampleCount: number;
    generatedAtMs: number;
    disclaimer: string;
    direction?: string;
    focusLabel?: string;
  };
  insights: string[];
  explainableRegimes: DailyExplainableRegime[];
  regimeFamilies: { family: string; sampleCount: number; winRate: number; continuationPct: number; avgHoldDays: number }[];
  failureClusters: { clusterKey: string; frequency: number; failureRate: number; dominantRegime: string }[];
  rsLeaders: { symbol: string; rsVsSpy: number; rsVsQqq: number; trendScore: number; regime: string }[];
  sectorDna: { sector: string; sampleCount: number; avgTrendScore: number; avgWinRate: number; dominantRegime: string }[];
  trendMaturity: { maturity: string; sampleCount: number; winRate: number; note: string }[];
  topDiscoveries: DailyExplainableRegime[];
}

@Injectable({ providedIn: 'root' })
export class DailyBulkDiscoveryApi {
  /** apiUrl already includes /api (e.g. http://host:8180/api). */
  private readonly base = `${environment.apiUrl}/discovery`;

  constructor(private http: HttpClient) {}

  async load(days: DailyLookbackDays, refresh: boolean, direction: DailyDiscoveryDirection): Promise<DailyBulkDiscoveryReport> {
    const path = direction === 'bearish' ? 'daily-bulk/bearish' : 'daily-bulk/bullish';
    const url = refresh ? `${this.base}/daily-bulk/refresh?days=${days}&direction=${direction}` : `${this.base}/${path}?days=${days}`;
    const method = refresh ? 'post' : 'get';
    if (method === 'post') {
      return firstValueFrom(this.http.post<DailyBulkDiscoveryReport>(url, null));
    }
    return firstValueFrom(this.http.get<DailyBulkDiscoveryReport>(url));
  }
}
