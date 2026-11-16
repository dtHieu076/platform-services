import { inject, Injectable } from '@angular/core';

import { EnvContextService } from '../../../core/context/env-context.service';
import { TypedHttpClient } from '../../../core/http/typed-http-client.service';
import { ApiResponse, PageResponse } from '../../../share/contracts/http';
import type {
  FailureListFilter,
  FailureListItem,
  FailureStatus,
  FailureSummary,
  FailureTransition,
  Finding,
  Precedent,
} from '../models';
import { BeFailureDetail } from '../mappers/failure-detail.adapter';

export interface FailureTransitionRequest {
  readonly toStatus: FailureStatus;
  readonly reason?: string;
  readonly assignee?: string;
}

@Injectable({ providedIn: 'root' })
export class FailureService {
  private readonly http = inject(TypedHttpClient);
  private readonly env = inject(EnvContextService);
  private readonly root = '/api/v1/selfhealing/failures';

  private opts(params?: Record<string, string | number | boolean | readonly string[] | undefined>) {
    return { environment: this.env.current(), params };
  }

  list(filter: Partial<FailureListFilter> = {}) {
    return this.http.getJson<PageResponse<FailureListItem>>(
      this.root,
      this.opts({
        processDefinitionId: filter.processDefinitionId,
        elementId: filter.elementId,
        status: filter.status,
        type: filter.type,
        severity: filter.severity,
        classificationSource: filter.classificationSource,
        hasAiSuggestion: filter.hasAiSuggestion,
        from: filter.from,
        to: filter.to,
        page: filter.page ?? 1,
        pageSize: filter.pageSize ?? 20,
        sortBy: filter.sortBy ?? 'detectedAt',
        sortDir: filter.sortDir ?? 'desc',
      }),
    );
  }
  getRoiSummary(range: { from: string; to: string }) {
    return this.http.getJson<ApiResponse<import('../models').RoiOverview>>(
      '/api/v1/selfhealing/agent/roi',
      this.opts(range),
    );
  }
  getSummary() {
    return this.http.getJson<ApiResponse<FailureSummary>>(`${this.root}/summary`, this.opts());
  }

  // Đổi type: FailureDetail → BeFailureDetail (raw shape từ BE)
  getById(id: string) {
    return this.http.getJson<ApiResponse<BeFailureDetail>>(`${this.root}/${encodeURIComponent(id)}`, this.opts());
  }

  transition(id: string, body: FailureTransitionRequest) {
    return this.http.postJson<ApiResponse<BeFailureDetail>, FailureTransitionRequest>(
      `${this.root}/${encodeURIComponent(id)}/transition`,
      body,
      this.opts(),
    );
  }

  // BE đã có sẵn — dùng cho reject / escalate (thay vì `/transition`)
  escalate(id: string, reason: string) {
    return this.http.postJson<void, { reason: string }>(
      `${this.root}/${encodeURIComponent(id)}/escalate`,
      { reason },
      this.opts(),
    );
  }

  resolve(id: string, note?: string) {
    return this.http.postJson<void>(`${this.root}/${encodeURIComponent(id)}/resolve`, {}, this.opts());
  }

  getTimeline(id: string) {
    return this.http.getJson<ApiResponse<FailureTransition[]>>(
      `${this.root}/${encodeURIComponent(id)}/transitions`,
      this.opts(),
    );
  }

  getFindings(id: string) {
    return this.http.getJson<ApiResponse<Finding[]>>(`${this.root}/${encodeURIComponent(id)}/findings`, this.opts());
  }

  getPrecedents(id: string) {
    return this.http.getJson<ApiResponse<Precedent[]>>(
      `${this.root}/${encodeURIComponent(id)}/precedents`,
      this.opts(),
    );
  }
}
