import { inject, Injectable } from '@angular/core';
import { map, Observable } from 'rxjs';
import { EnvContextService } from '../../../core/context/env-context.service';
import { TypedHttpClient } from '../../../core/http/typed-http-client.service';
import { ApiResponse, PageResponse } from '../../../share/contracts/http';
import {
  EvaluationReport,
  PerformanceFeedback,
  PerformanceInsightDetail,
  PerformanceInsightListItem,
} from '../models/performance-insight.model';
import {
  adaptA2EvaluationReport,
  adaptPerformanceInsightDetail,
  adaptPerformanceInsightListItem,
  BeA2EvaluationReport,
  BePerformanceInsightResponse,
} from '../mappers/performance-insight.mapper';
import { PerformanceAlertConfig, SystemHealth, WatchlistResponse } from '../models';

export interface PerformanceInsightFilterParams {
  readonly status?: string;
  readonly elementId?: string;
  readonly processKey?: string;
  readonly diagnosisType?: string;
  readonly from?: string;
  readonly to?: string;
  readonly page?: number;
  readonly pageSize?: number;
}

@Injectable({ providedIn: 'root' })
export class PerformanceInsightService {
  private readonly http = inject(TypedHttpClient);
  private readonly env = inject(EnvContextService);
  private readonly root = '/api/v1/selfhealing/performance';

  private opts(params?: Record<string, string | number | undefined>) {
    return { environment: this.env.current(), params };
  }

  list(filter: PerformanceInsightFilterParams): Observable<{
    items: PerformanceInsightListItem[];
    pagination: PageResponse<BePerformanceInsightResponse>['pagination'];
  }> {
    return this.http
      .getJson<PageResponse<BePerformanceInsightResponse>>(
        `${this.root}/insights`,
        this.opts({
          status: filter.status,
          elementId: filter.elementId,
          processKey: filter.processKey,
          diagnosisType: filter.diagnosisType,
          from: filter.from,
          to: filter.to,
          page: filter.page ?? 1,
          pageSize: filter.pageSize ?? 20,
        }),
      )
      .pipe(
        map((res) => ({
          items: (res.data ?? []).map(adaptPerformanceInsightListItem),
          pagination: res.pagination,
        })),
      );
  }

  get(id: string): Observable<PerformanceInsightDetail> {
    return this.http
      .getJson<ApiResponse<BePerformanceInsightResponse>>(
        `${this.root}/insights/${encodeURIComponent(id)}`,
        this.opts(),
      )
      .pipe(
        map((res) => {
          if (!res.data) throw new Error('EMPTY_RESPONSE');
          return adaptPerformanceInsightDetail(res.data);
        }),
      );
  }

  getWatchlist(): Observable<WatchlistResponse> {
    return this.http
      .getJson<ApiResponse<WatchlistResponse>>(`${this.root}/watchlist`, this.opts())
      .pipe(map((res) => res.data ?? { elements: [] }));
  }

  getHealth(): Observable<SystemHealth> {
    return this.http.getJson<ApiResponse<SystemHealth>>(`${this.root}/health`, this.opts()).pipe(
      map((res) => {
        if (!res.data) throw new Error('EMPTY_HEALTH');
        return res.data;
      }),
    );
  }

  getAlertConfig(): Observable<PerformanceAlertConfig> {
    return this.http
      .getJson<ApiResponse<PerformanceAlertConfig>>(`/api/v1/selfhealing/config/performance-alert`, this.opts())
      .pipe(
        map(
          (res) =>
            res.data ?? {
              enabled: true,
              channels: [],
              webhookIds: [],
              minSeverity: 'NEW',
            },
        ),
      );
  }

  updateAlertConfig(cfg: PerformanceAlertConfig): Observable<PerformanceAlertConfig> {
    return this.http
      .putJson<ApiResponse<PerformanceAlertConfig>, PerformanceAlertConfig>(
        `/api/v1/selfhealing/config/performance-alert`,
        cfg,
        this.opts(),
      )
      .pipe(map((res) => res.data ?? cfg));
  }

  submitFeedback(id: string, feedback: PerformanceFeedback): Observable<void> {
    return this.http.postJson<void>(
      `${this.root}/insights/${encodeURIComponent(id)}/feedback`,
      {},
      this.opts({ feedback }),
    );
  }

  getEvaluation(): Observable<EvaluationReport> {
    return this.http.getJson<ApiResponse<BeA2EvaluationReport>>(`${this.root}/evaluation`, this.opts()).pipe(
      map((res) => {
        if (!res.data) throw new Error('EMPTY_RESPONSE');
        return adaptA2EvaluationReport(res.data);
      }),
    );
  }
}
