import type { RemediationActionType } from './remediation.model';

export interface LlmBudget {
  readonly maxTokens: number;
  readonly maxCallsPerMinute: number;
  readonly maxCallsPerDay: number;
}

/** Config runtime cho panel LLM (không phải shape BE — được aggregate từ provider active + env budget). */
export interface LlmConfig {
  readonly enabled: boolean;
  readonly provider: string;
  readonly baseUrl: string;
  readonly model: string;
  readonly apiKeyPrefix: string | null;
  readonly timeoutMs: number;
  readonly cacheEnabled: boolean;
  readonly budget: LlmBudget;
}

/** (1.5) Match shape `LlmProviderConfigResponse` của BE. */
export interface LlmProvider {
  readonly id: string;
  readonly name: string;
  readonly provider: string;
  readonly baseUrl: string | null;
  readonly model: string;
  readonly apiKeyPrefix: string | null;
  readonly timeoutMs: number;
  readonly temperature: number;
  readonly maxTokens: number | null;
  readonly cacheEnabled: boolean;
  readonly enabled: boolean;
  readonly active: boolean;
  readonly createdAt: string;
  readonly updatedAt: string;
}

/** Payload tạo provider (BE `CreateLlmProviderConfigRequest`). */
export interface CreateLlmProviderPayload {
  readonly name: string;
  readonly provider: string;
  readonly baseUrl?: string;
  readonly model: string;
  readonly apiKey?: string;
  readonly timeoutMs?: number;
  readonly temperature?: number;
  readonly maxTokens?: number | null;
  readonly cacheEnabled?: boolean;
  readonly enabled?: boolean;
}

/** Payload update provider (BE `UpdateLlmProviderConfigRequest`, partial). */
export type UpdateLlmProviderPayload = Partial<CreateLlmProviderPayload>;

/** (1.6) BE trả unwrapped, map về model này. */
export interface LlmTestConnectionResult {
  readonly success: boolean;
  readonly latencyMs: number;
  readonly errorMessage: string | null;
}

export interface PolicyConfig {
  readonly autoApproveMinConfidence: number;
  readonly autoApproveMaxBlastRadius: number;
  readonly maxAttemptsPerFailure: number;
  readonly verificationWindowSeconds: number;
  readonly allowedActions: readonly RemediationActionType[];
}

export interface RedactionRule {
  readonly id: string;
  readonly variablePattern: string;
  readonly scope: string;
}

export interface RedactionConfig {
  readonly enabled: boolean;
  readonly rules: readonly RedactionRule[];
}

export interface SelfhealingFeatureFlag {
  readonly selfhealingEnabled: boolean;
  readonly aiEnabled: boolean;
}

/**
 * (1.3) Aggregate cho tab Config.
 * Map 1-1 từ BE `SelfHealingConfigDetailResponse` + env budget.
 */
export interface SelfhealingConfig {
  readonly llm: LlmConfig;
  readonly llmProviders: readonly LlmProvider[];
  readonly policy: PolicyConfig;
  readonly redaction: RedactionConfig;
  readonly featureFlag: SelfhealingFeatureFlag;
  readonly budget: LlmBudget;
}
export interface AutonomyLevelInfo {
  readonly level: number;
  readonly label: string;
  readonly description: string;
  readonly sessionsAtLevel: number;
  readonly successRate: number;
}

export interface AutonomyProgression {
  readonly current: AutonomyLevelInfo;
  readonly next: AutonomyLevelInfo | null;
  readonly canUpgrade: boolean;
  readonly upgradeCriteria: string;
  readonly sessionsAtCurrentLevel: number;
  readonly currentSuccessRate: number;
}

export interface AuditExportRow {
  readonly sessionId: string;
  readonly failureId: string;
  readonly actionType: string | null;
  readonly policyDecision: string | null;
  readonly approvedBy: string | null;
  readonly approvedAt: string | null;
  readonly resultStatus: string | null;
  readonly outcome: string | null;
  readonly occurredAt: string | null;
}
