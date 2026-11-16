import { inject, Injectable } from '@angular/core';

import { EnvContextService } from '../../../core/context/env-context.service';
import { TypedHttpClient } from '../../../core/http/typed-http-client.service';
import { ApiResponse } from '../../../share/contracts/http';
import {
  AnalyticsOverview,
  AutoFixRatePoint,
  LlmUsagePoint,
  MttrPoint,
  RoiOverview,
  SilentErrorPoint,
  WrongActionItem,
} from '../models';

export type AnalyticsRange = { readonly from: string; readonly to: string };
export type AnalyticsGranularity = 'hour' | 'day' | 'week' | 'month';

@Injectable({ providedIn: 'root' })
export class SelfhealingAnalyticsService {
  private readonly http = inject(TypedHttpClient);
  private readonly env = inject(EnvContextService);
  private readonly root = '/api/v1/selfhealing/analytics';

  private opts(params?: Record<string, string | number | boolean | undefined>) {
    return { environment: this.env.current(), params };
  }

  // ASSUMED-CONTRACT: GET /api/v1/selfhealing/analytics/overview
  getOverview(range?: AnalyticsRange) {
    return this.http.getJson<ApiResponse<AnalyticsOverview>>(`${this.root}/overview`, this.opts(range));
  }

  getRoi(range: AnalyticsRange) {
    return this.http.getJson<ApiResponse<RoiOverview>>('/api/v1/selfhealing/agent/roi', this.opts(range));
  }

  // ASSUMED-CONTRACT: GET /api/v1/selfhealing/analytics/mttr-trend
  getMttrTrend(range: AnalyticsRange, granularity: AnalyticsGranularity) {
    return this.http.getJson<ApiResponse<MttrPoint[]>>(`${this.root}/mttr-trend`, this.opts({ ...range, granularity }));
  }

  // ASSUMED-CONTRACT: GET /api/v1/selfhealing/analytics/auto-fix-rate
  getAutoFixRate(range: AnalyticsRange, granularity: AnalyticsGranularity) {
    return this.http.getJson<ApiResponse<AutoFixRatePoint[]>>(
      `${this.root}/auto-fix-rate`,
      this.opts({ ...range, granularity }),
    );
  }

  // ASSUMED-CONTRACT: GET /api/v1/selfhealing/analytics/llm-usage
  getLlmUsage(range: AnalyticsRange, granularity: AnalyticsGranularity) {
    return this.http.getJson<ApiResponse<LlmUsagePoint[]>>(
      `${this.root}/llm-usage`,
      this.opts({ ...range, granularity }),
    );
  }

  // ASSUMED-CONTRACT: GET /api/v1/selfhealing/analytics/wrong-actions
  getWrongActions(range: AnalyticsRange) {
    return this.http.getJson<ApiResponse<WrongActionItem[]>>(`${this.root}/wrong-actions`, this.opts(range));
  }

  // ASSUMED-CONTRACT: GET /api/v1/selfhealing/analytics/silent-errors
  getSilentErrors(range: AnalyticsRange) {
    return this.http.getJson<ApiResponse<SilentErrorPoint[]>>(`${this.root}/silent-errors`, this.opts(range));
  }
}
