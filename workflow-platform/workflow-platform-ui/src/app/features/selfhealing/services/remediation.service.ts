import { inject, Injectable } from '@angular/core';

import { EnvContextService } from '../../../core/context/env-context.service';
import { TypedHttpClient } from '../../../core/http/typed-http-client.service';
import { ApiResponse } from '../../../share/contracts/http';
import { DryRunResult, RemediationActionType, RemediationRun } from '../models';

export interface PolicyDryRunResult {
  readonly actionType: string;
  readonly params: Record<string, unknown>;
  readonly decision: 'AUTO' | 'NEED_APPROVAL' | 'DENY';
  readonly reason: string;
  readonly autoExecutable: boolean;
}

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

  listByFailure(failureId: string) {
    return this.http.getJson<ApiResponse<RemediationRun[]>>(
      `${this.root}/by-failure/${encodeURIComponent(failureId)}`,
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

  approveRun(runId: string) {
    return this.http.postJson<ApiResponse<RemediationRun>, Record<string, never>>(
      `${this.root}/${encodeURIComponent(runId)}/approve`,
      {},
      this.opts(),
    );
  }

  rejectRun(runId: string, reason?: string) {
    return this.http.postJson<ApiResponse<RemediationRun>, { reason?: string }>(
      `${this.root}/${encodeURIComponent(runId)}/reject`,
      reason ? { reason } : {},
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

  dryRunRetryPolicy(failureId: string) {
    return this.http.postJson<ApiResponse<PolicyDryRunResult>>(
      `${this.root}/dry-run/${encodeURIComponent(failureId)}?actionType=RETRY`,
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
