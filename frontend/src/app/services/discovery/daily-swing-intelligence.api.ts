import { HttpClient } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { environment } from '../../../environments/environment';
import { DailyDiscoveryDirection, DailyLookbackDays } from './daily-bulk-discovery.api';

export interface DailyEngineeringGate {
  label: string;
  actual: string;
  operator: string;
  threshold: string;
  passed: boolean;
  engineeringKey?: string;
}

export interface DailyExplainableRegimeCard {
  cluster: string;
  regime: string;
  sampleCount: number;
  winRate: number;
  avgHoldDays: number;
  avgReturnPct: number;
  gates: DailyEngineeringGate[];
  trendMaturity: string;
  discoveryConfidence: number;
  continuationProbability: number;
  structuralSummary?: string;
  confidenceContributors?: string[];
  failureConditions?: string[];
  lifecyclePath?: string[];
  historicalOutcome?: string;
  parabolicWarning?: string | null;
}

export interface DailyExplainableReport {
  lookbackDays: number;
  sampleCount: number;
  direction: string;
  generatedAtMs: number;
  regimes: DailyExplainableRegimeCard[];
}

export interface DailyRegimeIntelligenceCard {
  regime: string;
  structuralSummary: string;
  exactTriggers: DailyEngineeringGate[];
  confidenceContributors: string[];
  lifecyclePath: string[];
  failureConditions: string[];
  continuationProbability: number;
  historicalWinRate: number;
  avgHoldDays: number;
  avgReturnPct?: number;
  sampleCount: number;
}

export interface DailyIntelligenceReport {
  lookbackDays: number;
  sampleCount: number;
  direction: string;
  generatedAtMs: number;
  regimes: DailyRegimeIntelligenceCard[];
}

export interface DailySymbolIntelligence {
  symbol: string;
  regime: string;
  grade: string;
  gradeLabel: string;
  score: number;
  winRate: number;
  avgHoldDays: number;
  avgReturn: number;
  persistence: number;
  relativeStrength: number;
  ema50Slope: number;
  ema200Slope: number;
  volumeExpansion: number;
  bearishConflict: string;
  regimeSummary: string;
  whyThisGrade: DailyEngineeringGate[];
  gradeReasons: string[];
  avoidFlags: string[];
  parabolicNote?: string | null;
}

export interface SwingTopCandidate {
  symbol: string;
  regime: string;
  grade: string;
  gradeLabel: string;
  score: number;
  rsVsSpyPct: number;
  trendScore: number;
  winRate: number;
  avgReturn: number;
}

@Injectable({ providedIn: 'root' })
export class DailySwingIntelligenceApi {
  private readonly discoveryBase = `${environment.apiUrl}/discovery/daily-intelligence`;
  private readonly swingBase = `${environment.apiUrl}/swing/intelligence`;

  constructor(private http: HttpClient) {}

  async explainable(days: DailyLookbackDays, direction: DailyDiscoveryDirection, refresh = false): Promise<DailyExplainableReport> {
    const url = refresh
      ? `${this.discoveryBase}/refresh?days=${days}&direction=${direction}`
      : `${this.discoveryBase}/explainable?days=${days}&direction=${direction}`;
    if (refresh) {
      return firstValueFrom(this.http.post<DailyExplainableReport>(url, null));
    }
    return firstValueFrom(this.http.get<DailyExplainableReport>(url));
  }

  async bullishIntelligence(days: DailyLookbackDays): Promise<DailyIntelligenceReport> {
    return firstValueFrom(this.http.get<DailyIntelligenceReport>(`${this.discoveryBase}/bullish?days=${days}`));
  }

  async bearishIntelligence(days: DailyLookbackDays): Promise<DailyIntelligenceReport> {
    return firstValueFrom(this.http.get<DailyIntelligenceReport>(`${this.discoveryBase}/bearish?days=${days}`));
  }

  async symbol(symbol: string): Promise<DailySymbolIntelligence> {
    return firstValueFrom(this.http.get<DailySymbolIntelligence>(`${this.swingBase}/symbol/${encodeURIComponent(symbol)}`));
  }

  async topBullish(limit = 25): Promise<{ direction: string; count: number; candidates: SwingTopCandidate[] }> {
    return firstValueFrom(this.http.get<{ direction: string; count: number; candidates: SwingTopCandidate[] }>(
      `${this.swingBase}/top-bullish?limit=${limit}`
    ));
  }

  async topBearish(limit = 25): Promise<{ direction: string; count: number; candidates: SwingTopCandidate[] }> {
    return firstValueFrom(this.http.get<{ direction: string; count: number; candidates: SwingTopCandidate[] }>(
      `${this.swingBase}/top-bearish?limit=${limit}`
    ));
  }
}
