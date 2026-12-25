import { inject, Injectable } from '@angular/core';
import { Observable, forkJoin, map, of, catchError } from 'rxjs';

import { EnvContextService } from '../../../core/context/env-context.service';
import { TypedHttpClient } from '../../../core/http/typed-http-client.service';
import { ApiResponse } from '../../../share/contracts/http'; // ← thêm import
import type {
  AutonomyProgression,
  CreateLlmProviderPayload,
  LlmConfig,
  LlmProvider,
  LlmTestConnectionResult,
  PolicyConfig,
  RedactionConfig,
  RemediationActionType,
  SelfhealingConfig,
  SelfhealingFeatureFlag,
  UpdateLlmProviderPayload,
} from '../models';

// Backend action IDs used by Self-Healing Policy
const UI_TO_API_POLICY_ACTION = {
  RETRY: 'retry_incident',
  RESOLVE_WITH_VARIABLE: 'update_variable',
  CANCEL_INSTANCE: 'terminate_instance',
  MODIFY_TOKEN: 'move_token',
  CUSTOM_WEBHOOK: 'call_webhook',
} as const;

type SupportedPolicyAction = keyof typeof UI_TO_API_POLICY_ACTION;

type ApiPolicyActionId = (typeof UI_TO_API_POLICY_ACTION)[SupportedPolicyAction];

const API_TO_UI_POLICY_ACTION: Record<ApiPolicyActionId, SupportedPolicyAction> = {
  retry_incident: 'RETRY',
  update_variable: 'RESOLVE_WITH_VARIABLE',
  terminate_instance: 'CANCEL_INSTANCE',
  move_token: 'MODIFY_TOKEN',
  call_webhook: 'CUSTOM_WEBHOOK',
};

// Backend returns action IDs as strings, not UI enum values.
type ApiPolicyConfig = Omit<PolicyConfig, 'allowedActions'> & {
  readonly allowedActions: readonly string[];
};

interface DetailResponse {
  readonly activeLlm: LlmProvider | null;
  readonly llmProviders: readonly LlmProvider[];
  readonly policy: ApiPolicyConfig;
  readonly redaction: RedactionConfig;
  readonly featureFlag: SelfhealingFeatureFlag;
}

@Injectable({ providedIn: 'root' })
export class SelfhealingConfigService {
  private readonly http = inject(TypedHttpClient);
  private readonly env = inject(EnvContextService);
  private readonly root = '/api/v1/selfhealing/config';

  private opts() {
    return { environment: this.env.current() };
  }

  // ─── GET /detail ─────────────────────────────────────────
  getConfig(): Observable<{ data: SelfhealingConfig | undefined }> {
    return this.http.getJson<ApiResponse<DetailResponse>>(`${this.root}/detail`, this.opts()).pipe(
      map((res) => ({
        data: res.data ? this.aggregate(res.data) : undefined,
      })),
      catchError(() => of({ data: undefined })),
    );
  }
  updateAutonomyLevel(level: number): Observable<AutonomyProgression> {
    return this.http
      .putJson<ApiResponse<AutonomyProgression>, { level: number }>(
        `${this.root}/autonomy-level`,
        { level },
        this.opts(),
      )
      .pipe(map((res) => res.data!));
  }
  getAutonomyProgression(): Observable<AutonomyProgression | null> {
    return this.http.getJson<ApiResponse<AutonomyProgression>>(`${this.root}/autonomy-progression`, this.opts()).pipe(
      map((res) => res.data ?? null),
      catchError(() => of(null)),
    );
  }

  // ─── Provider CRUD ───────────────────────────────────────
  listProviders(): Observable<readonly LlmProvider[]> {
    return this.http.getJson<ApiResponse<LlmProvider[]>>(`${this.root}/llm/providers`, this.opts()).pipe(
      map((res) => res.data ?? []),
      catchError(() => of([])),
    );
  }

  createProvider(payload: CreateLlmProviderPayload): Observable<LlmProvider> {
    return this.http
      .postJson<ApiResponse<LlmProvider>, CreateLlmProviderPayload>(`${this.root}/llm/providers`, payload, this.opts())
      .pipe(map((res) => res.data!));
  }

  updateProvider(id: string, payload: UpdateLlmProviderPayload): Observable<LlmProvider> {
    return this.http
      .putJson<ApiResponse<LlmProvider>, UpdateLlmProviderPayload>(
        `${this.root}/llm/providers/${encodeURIComponent(id)}`,
        payload,
        this.opts(),
      )
      .pipe(map((res) => res.data!));
  }

  activateProvider(id: string): Observable<LlmProvider> {
    return this.http
      .postJson<ApiResponse<LlmProvider>>(
        `${this.root}/llm/providers/${encodeURIComponent(id)}/activate`,
        {},
        this.opts(),
      )
      .pipe(map((res) => res.data!));
  }

  deleteProvider(id: string): Observable<void> {
    return this.http.deleteJson<void>(`${this.root}/llm/providers/${encodeURIComponent(id)}`, this.opts());
  }

  testConnection(payload?: {
    provider?: string;
    baseUrl?: string;
    model?: string;
    apiKey?: string;
    timeoutMs?: number;
    temperature?: number;
  }): Observable<LlmTestConnectionResult> {
    return this.http
      .postJson<ApiResponse<LlmTestConnectionResult>>(`${this.root}/llm/test-connection`, payload ?? {}, this.opts())
      .pipe(
        map((res) => res.data ?? { success: false, latencyMs: 0, errorMessage: 'EMPTY_RESPONSE' }),
        catchError(() => of({ success: false, latencyMs: 0, errorMessage: 'REQUEST_FAILED' })),
      );
  }

  // ─── Policy / Redaction / Flag ───────────────────────────
  updatePolicy(body: PolicyConfig): Observable<PolicyConfig> {
    const payload = this.toApiPolicy(body);

    return this.http
      .putJson<ApiResponse<ApiPolicyConfig>, ApiPolicyConfig>(`${this.root}/policy`, payload, this.opts())
      .pipe(map((res) => this.toUiPolicy(res.data!)));
  }

  updateRedaction(body: RedactionConfig): Observable<RedactionConfig> {
    return this.http
      .putJson<ApiResponse<RedactionConfig>, RedactionConfig>(`${this.root}/redaction`, body, this.opts())
      .pipe(map((res) => res.data!));
  }

  updateFeatureFlag(body: SelfhealingFeatureFlag): Observable<SelfhealingFeatureFlag> {
    return this.http
      .putJson<ApiResponse<SelfhealingFeatureFlag>, SelfhealingFeatureFlag>(
        `${this.root}/feature-flag`,
        body,
        this.opts(),
      )
      .pipe(map((res) => res.data!));
  }

  // ─── Aggregate ──────────────────────────────────────────────────

  private aggregate(detail: DetailResponse): SelfhealingConfig {
    const providers = detail?.llmProviders ?? [];
    const active = detail?.activeLlm ?? providers.find((p) => p.active) ?? null;

    const llm: LlmConfig = active
      ? {
          enabled: active.enabled,
          provider: active.provider,
          baseUrl: active.baseUrl ?? '',
          model: active.model,
          apiKeyPrefix: active.apiKeyPrefix,
          timeoutMs: active.timeoutMs,
          cacheEnabled: active.cacheEnabled,
          budget: {
            maxTokens: active.maxTokens ?? 8000,
            maxCallsPerMinute: 20,
            maxCallsPerDay: 1000,
          },
        }
      : {
          enabled: false,
          provider: 'openai',
          baseUrl: '',
          model: '',
          apiKeyPrefix: null,
          timeoutMs: 30000,
          cacheEnabled: true,
          budget: { maxTokens: 8000, maxCallsPerMinute: 20, maxCallsPerDay: 1000 },
        };

    return {
      llm,
      llmProviders: providers,
      policy: detail?.policy ? this.toUiPolicy(detail.policy) : this.defaultPolicy(),
      redaction: detail?.redaction ?? { enabled: true, rules: [] },
      featureFlag: detail?.featureFlag ?? { selfhealingEnabled: true, aiEnabled: true },
      budget: llm.budget,
    };
  }

  private toUiPolicy(policy: ApiPolicyConfig): PolicyConfig {
    const allowedActions = (policy.allowedActions ?? [])
      .map((actionId) => (API_TO_UI_POLICY_ACTION as Partial<Record<string, SupportedPolicyAction>>)[actionId])
      .filter((action): action is SupportedPolicyAction => action !== undefined);

    return {
      ...policy,
      allowedActions: [...new Set(allowedActions)],
    };
  }

  private toApiPolicy(policy: PolicyConfig): ApiPolicyConfig {
    const allowedActions = policy.allowedActions
      .map((action) => (UI_TO_API_POLICY_ACTION as Partial<Record<RemediationActionType, ApiPolicyActionId>>)[action])
      .filter((actionId): actionId is ApiPolicyActionId => actionId !== undefined);

    return {
      ...policy,
      allowedActions: [...new Set(allowedActions)],
    };
  }

  private defaultPolicy(): PolicyConfig {
    return {
      autoApproveMinConfidence: 0.8,
      autoApproveMaxBlastRadius: 5,
      maxAttemptsPerFailure: 3,
      verificationWindowSeconds: 120,
      allowedActions: ['RETRY', 'RESOLVE_WITH_VARIABLE', 'CANCEL_INSTANCE', 'MODIFY_TOKEN', 'CUSTOM_WEBHOOK'],
    };
  }
}
