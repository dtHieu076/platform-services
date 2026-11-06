import { inject, Injectable } from '@angular/core';

import { EnvContextService } from '../../../core/context/env-context.service';
import { TypedHttpClient } from '../../../core/http/typed-http-client.service';
import { ApiResponse } from '../../../share/contracts/http';
import { DryRunResult, RemediationActionType, RemediationRun } from '../models';

export interface ExecuteRemediationRequest {
  readonly actionType: RemediationActionType;
  readonly parameters: Record<string, unknown>;
}

export interface DryRunRequest {
  readonly failureId: string;
  readonly actionType: RemediationActionType;
  readonly parameters: Record<string, unknown>;
}

@Injectable({ providedIn: 'root' })
export class RemediationService {
  private readonly http = inject(TypedHttpClient);
  private readonly env = inject(EnvContextService);
  private readonly root = '/api/v1/selfhealing/remediations';

  private opts() {
    return { environment: this.env.current() };
  }

  // ASSUMED-CONTRACT: GET /api/v1/selfhealing/remediations?failureId={id}
  listByFailure(failureId: string) {
    return this.http.getJson<ApiResponse<RemediationRun[]>>(
      `${this.root}?failureId=${encodeURIComponent(failureId)}`,
      this.opts(),
    );
  }

  execute(failureId: string, body: ExecuteRemediationRequest) {
    return this.http.postJson<ApiResponse<RemediationRun>, ExecuteRemediationRequest>(
      `${this.root}/execute/${encodeURIComponent(failureId)}`,
      body,
      this.opts(),
    );
  }

  dryRun(failureId: string) {
    return this.http.postJson<ApiResponse<DryRunResult>>(
      `${this.root}/dry-run/${encodeURIComponent(failureId)}`,
      {},
      this.opts(),
    );
  }

  verifyNow(failureId: string) {
    return this.http.postJson<ApiResponse<RemediationRun>>(
      `${this.root}/${encodeURIComponent(failureId)}/verify`,
      {},
      this.opts(),
    );
  }
}
