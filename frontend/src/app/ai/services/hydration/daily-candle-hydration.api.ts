import { HttpClient } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { environment } from '../../../../environments/environment';
import {
  DailyBulkCancelResult,
  DailyBulkStartResult,
  DailyDiscoveryReadiness,
  DailyHydrationJob,
  DailyHydrationLoadResult,
  DailyHydrationStatusResponse
} from './daily-candle-hydration.models';

@Injectable({ providedIn: 'root' })
export class DailyCandleHydrationApi {
  /** apiUrl already ends with /api (e.g. http://localhost:8180/api). */
  private readonly base = `${environment.apiUrl}/swing/daily-hydration`;
  private readonly readinessBase = `${environment.apiUrl}/swing/discovery`;

  constructor(private http: HttpClient) {}

  fetchStatus(): Promise<DailyHydrationStatusResponse> {
    return firstValueFrom(this.http.get<DailyHydrationStatusResponse>(`${this.base}/status`));
  }

  fetchJob(): Promise<DailyHydrationJob | null> {
    return firstValueFrom(this.http.get<DailyHydrationJob | null>(`${this.base}/job`));
  }

  fetchReadiness(): Promise<DailyDiscoveryReadiness> {
    return firstValueFrom(this.http.get<DailyDiscoveryReadiness>(`${this.readinessBase}/readiness`));
  }

  loadSymbol(symbol: string): Promise<DailyHydrationLoadResult> {
    const sym = symbol.toUpperCase();
    return firstValueFrom(this.http.post<DailyHydrationLoadResult>(`${this.base}/${sym}/load`, null));
  }

  loadSelected(symbols: string[]): Promise<DailyBulkStartResult> {
    return firstValueFrom(this.http.post<DailyBulkStartResult>(`${this.base}/load-selected`, symbols));
  }

  loadAll(): Promise<DailyBulkStartResult> {
    return firstValueFrom(this.http.post<DailyBulkStartResult>(`${this.base}/load-all`, null));
  }

  cancelBulk(): Promise<DailyBulkCancelResult> {
    return firstValueFrom(this.http.post<DailyBulkCancelResult>(`${this.base}/cancel`, null));
  }
}
