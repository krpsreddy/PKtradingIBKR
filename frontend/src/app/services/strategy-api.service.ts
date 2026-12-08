import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';

export interface StrategyDescriptor {
  id: string;
  name: string;
  category: string;
  timeframe: string;
  executionSemantics: string;
  description: string;
}

export interface StrategyCatalog {
  activeStrategyId: string;
  strategies: StrategyDescriptor[];
}

/** Strategy selector and per-strategy dashboards (backend /api/strategies). */
@Injectable({ providedIn: 'root' })
export class StrategyApiService {
  private readonly base = `${environment.apiUrl}/strategies`;

  constructor(private http: HttpClient) {}

  catalog(): Observable<StrategyCatalog> {
    return this.http.get<StrategyCatalog>(this.base);
  }

  select(strategyId: string): Observable<unknown> {
    return this.http.post(`${this.base}/active`, { strategyId, changedBy: 'angular' });
  }

  dashboard(strategyId: string): Observable<any> {
    return this.http.get<any>(`${this.base}/${encodeURIComponent(strategyId)}/dashboard`);
  }
}