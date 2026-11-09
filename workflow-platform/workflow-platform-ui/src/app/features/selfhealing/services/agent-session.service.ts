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

  list(failureId: string) {
    return this.http.getJson<ApiResponse<AgentSession[]>>(`${this.root}/sessions`, this.opts({ failureId }));
  }

  listPending() {
    return this.http.getJson<ApiResponse<AgentSession[]>>(`${this.root}/sessions/pending`, this.opts());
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
