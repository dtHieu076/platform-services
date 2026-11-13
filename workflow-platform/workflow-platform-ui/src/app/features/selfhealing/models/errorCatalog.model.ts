import type { FailureSeverity } from './failure.model';
import type { RemediationActionType } from './remediation.model';

export type CatalogScope = 'PROCESS' | 'JOB_TYPE';
export type CatalogSource = 'MANUAL' | 'AI_SUGGESTED';
export type MatchField = 'ERROR_CODE' | 'MESSAGE_PATTERN' | 'VARIABLE';
export type MatchOperator = 'EQUALS' | 'CONTAINS' | 'REGEX' | 'EXISTS';

export interface MatchCondition {
  readonly field: MatchField;
  readonly operator: MatchOperator;
  readonly value: string;
}

export interface AutoPolicy {
  readonly enabled: boolean;
  readonly minConfidence: number;
  readonly maxBlastRadius: number;
  readonly allowedActions: readonly RemediationActionType[];
  readonly maxAttempts: number;
}

export interface ErrorCatalogEntry {
  readonly id: string;
  readonly code: string;
  readonly scope: CatalogScope;
  readonly scopeRef: string | null;
  readonly matchConditions: readonly MatchCondition[];
  readonly businessMeaning: string;
  readonly ownerId: string | null;
  readonly ownerName: string | null;
  readonly severity: FailureSeverity;
  readonly slaHours: number | null;
  readonly handlingPlan: string | null;
  readonly autoPolicy: AutoPolicy | null;
  readonly source: CatalogSource;
  readonly approvedBy: string | null;
  readonly approvedAt: string | null;
  readonly createdAt: string;
  readonly updatedAt: string;
}

export interface PlaybookStep {
  readonly order: number;
  readonly tool: string;
  readonly actionType: string;
  readonly params: Readonly<Record<string, unknown>>;
  readonly policyDecision: string | null;
  readonly approvalOutcome: string | null;
  readonly result: string;
  readonly evidenceRef: string | null;
}

export interface PlaybookVerification {
  readonly type: string;
  readonly args: Readonly<Record<string, unknown>>;
  readonly outcome: string;
}

export interface CatalogPlaybook {
  readonly version: string;
  readonly steps: readonly PlaybookStep[];
  readonly verification: readonly PlaybookVerification[];
  readonly rootCauseSummary: string;
  readonly confidence: number;
  readonly confidenceReasons: readonly string[];
  readonly matchConditions: Readonly<Record<string, unknown>>;
  readonly sourceFailureId: string | null;
}

export interface CatalogSuggestion {
  readonly id: string;
  readonly environmentId: string;
  readonly code: string;
  readonly scopeJobType: string | null;
  readonly scopeProcessDefinitionId: string | null;
  readonly businessMeaning: string | null;
  readonly severity: FailureSeverity | null;
  readonly matchConditions: Readonly<Record<string, unknown>>;
  readonly handlingPlan: string | null;
  readonly playbook: CatalogPlaybook | null;
  readonly confidence: number | null;
  readonly estimatedMttrSeconds: number | null;
  readonly sourceSessionId: string | null;
  readonly rootCauseSummary: string | null;
  readonly stepCount: number;
  readonly createdAt: string;
}

export interface CatalogMatchResult {
  readonly matched: boolean;
  readonly reason: string;
  readonly matchedConditions: readonly MatchCondition[];
}
