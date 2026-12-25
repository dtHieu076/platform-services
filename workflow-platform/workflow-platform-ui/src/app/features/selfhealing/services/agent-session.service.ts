import { inject, Injectable } from '@angular/core';

import { EnvContextService } from '../../../core/context/env-context.service';
import { TypedHttpClient } from '../../../core/http/typed-http-client.service';
import { ApiResponse } from '../../../share/contracts/http';
import type { AgentSession } from '../models';

@Injectable({ providedIn: 'root' })
export class AgentSessionService {
  private readonly http = inject(TypedHttpClient);
  private readonly env = inject(EnvContextService);
  private readonly root = '/api/v1/selfhealing/agent';

  private opts(params?: Record<string, string | number | boolean | undefined>) {
    return { environment: this.env.current(), params };
  }

  resume(sessionId: string) {
    return this.http.postJson<ApiResponse<AgentSession>>(
      `${this.root}/sessions/${encodeURIComponent(sessionId)}/resume`,
      {},
      this.opts(),
    );
  }

  list(failureId: string) {
    return this.http.getJson<ApiResponse<AgentSession[]>>(`${this.root}/sessions`, this.opts({ failureId }));
  }

  listPending() {
    return this.http.getJson<ApiResponse<AgentSession[]>>(`${this.root}/sessions/pending`, this.opts());
  }
  getReport(sessionId: string) {
    return this.http.getJson<
      ApiResponse<{
        sessionId: string;
        markdown: string;
        generatedAt: string | null;
      }>
    >(`${this.root}/sessions/${encodeURIComponent(sessionId)}/report`, this.opts());
  }

  auditExport(params: { from?: string; to?: string }) {
    return this.http.getJson<ApiResponse<Array<import('../models').AuditExportRow>>>(
      `${this.root}/audit-export`,
      this.opts({ from: params.from, to: params.to }),
    );
  }

  getRoi(params: { from?: string; to?: string }) {
    return this.http.getJson<
      ApiResponse<{
        from: string;
        to: string;
        totalSessions: number;
        completedSuccess: number;
        completedPartial: number;
        failed: number;
        totalEstimatedMinutesSaved: number;
        avgHumanTouchesPerIncident: number;
        trend: Array<{ periodStart: string; savedMinutes: number; sessionCount: number }>;
      }>
    >(`${this.root}/roi`, this.opts({ from: params.from, to: params.to }));
  }
  detail(sessionId: string) {
    return this.http.getJson<ApiResponse<AgentSession>>(
      `${this.root}/sessions/${encodeURIComponent(sessionId)}`,
      this.opts(),
    );
  }

  investigate(failureId: string) {
    return this.http.postJson<ApiResponse<AgentSession>>(
      `${this.root}/failures/${encodeURIComponent(failureId)}/investigate`,
      {},
      this.opts(),
    );
  }

  cancel(sessionId: string, reason?: string) {
    return this.http.postJson<void>(
      `${this.root}/sessions/${encodeURIComponent(sessionId)}/cancel`,
      {},
      this.opts(reason ? { reason } : undefined),
    );
  }

  answer(sessionId: string, answer: string) {
    return this.http.postJson<ApiResponse<AgentSession>, { answer: string }>(
      `${this.root}/sessions/${encodeURIComponent(sessionId)}/answer`,
      { answer },
      this.opts(),
    );
  }
}
