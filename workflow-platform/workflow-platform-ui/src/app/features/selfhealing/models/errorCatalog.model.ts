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

export interface CatalogSuggestion {
  readonly id: string;
  readonly fingerprint: string;
  readonly proposedCode: string;
  readonly proposedConditions: readonly MatchCondition[];
  readonly proposedMeaning: string;
  readonly proposedBy: 'LLM' | 'RULE';
  readonly confidence: number;
  readonly status: 'PENDING' | 'APPROVED' | 'REJECTED';
  readonly createdAt: string;
}

export interface CatalogMatchResult {
  readonly matched: boolean;
  readonly reason: string;
  readonly matchedConditions: readonly MatchCondition[];
}
